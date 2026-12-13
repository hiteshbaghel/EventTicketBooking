package com.hitesh.tickets.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hitesh.tickets.AbstractIntegrationTest;
import com.hitesh.tickets.event.Event;
import com.hitesh.tickets.event.EventCategory;
import com.hitesh.tickets.event.EventRepository;
import com.jayway.jsonpath.JsonPath;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
class SeatsAndCancelIntegrationTest extends AbstractIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private EventRepository eventRepository;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private final List<Long> createdEventIds = new ArrayList<>();

	@AfterEach
	void cleanupTestRows() {
		if (!createdEventIds.isEmpty()) {
			for (Long eventId : createdEventIds) {
				jdbcTemplate.update("DELETE FROM bookings WHERE event_id = ?", eventId);
				jdbcTemplate.update("DELETE FROM events WHERE id = ?", eventId);
			}
			createdEventIds.clear();
		}
	}

	@Test
	void addSeatsRequiresAdminValidCountAndExistingEvent() throws Exception {
		String adminToken = loginAdminToken();
		String userToken = registerUserToken("seats-user@example.com");

		Event event = saveEvent(
			"SEATS-1",
			"Arena Show",
			Instant.parse("2032-07-01T18:00:00Z"),
			new BigDecimal("800.00"),
			20);

		mockMvc.perform(post("/api/events/" + event.getId() + "/add-seats")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"seats":50}
					"""))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.status").value(401))
			.andExpect(jsonPath("$.requestId").isNotEmpty());

		mockMvc.perform(post("/api/events/" + event.getId() + "/add-seats")
				.header("Authorization", "Bearer " + userToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"seats":50}
					"""))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.status").value(403))
			.andExpect(jsonPath("$.requestId").isNotEmpty());

		mockMvc.perform(post("/api/events/999999/add-seats")
				.header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"seats":10}
					"""))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.status").value(404));

		mockMvc.perform(post("/api/events/" + event.getId() + "/add-seats")
				.header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"seats":0}
					"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.status").value(400));

		mockMvc.perform(post("/api/events/" + event.getId() + "/add-seats")
				.header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"seats":-5}
					"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.status").value(400));

		mockMvc.perform(post("/api/events/" + event.getId() + "/add-seats")
				.header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{}"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.status").value(400));

		mockMvc.perform(post("/api/events/" + event.getId() + "/add-seats")
				.header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"seats":50}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(event.getId()))
			.andExpect(jsonPath("$.seatsAvailable").value(70));

		assertThat(eventRepository.findById(event.getId()).orElseThrow().getSeatsAvailable()).isEqualTo(70);
	}

	@Test
	void myBookingsRequiresAuthAndReturnsOnlyOwnBookings() throws Exception {
		mockMvc.perform(get("/api/bookings/me"))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.status").value(401))
			.andExpect(jsonPath("$.requestId").isNotEmpty());

		String aliceToken = registerUserToken("my-alice@example.com");
		String bobToken = registerUserToken("my-bob@example.com");

		Event first = saveEvent(
			"MY-EVT-1",
			"First Event",
			Instant.parse("2032-08-01T18:00:00Z"),
			new BigDecimal("400.00"),
			10);
		Event second = saveEvent(
			"MY-EVT-2",
			"Second Event",
			Instant.parse("2032-08-02T18:00:00Z"),
			new BigDecimal("600.00"),
			10);

		bookTickets(aliceToken, first.getId(), 2);
		bookTickets(aliceToken, second.getId(), 1);
		bookTickets(bobToken, first.getId(), 3);

		mockMvc.perform(get("/api/bookings/me")
				.header("Authorization", "Bearer " + aliceToken))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(2))
			.andExpect(jsonPath("$[?(@.eventCode == 'MY-EVT-1')].tickets").value(2))
			.andExpect(jsonPath("$[?(@.eventCode == 'MY-EVT-2')].tickets").value(1));

		mockMvc.perform(get("/api/bookings/me")
				.header("Authorization", "Bearer " + bobToken))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(1))
			.andExpect(jsonPath("$[0].eventCode").value("MY-EVT-1"))
			.andExpect(jsonPath("$[0].tickets").value(3));
	}

	@Test
	void cancelEnforcesOwnershipAndReturnsSeatsToEvent() throws Exception {
		String ownerToken = registerUserToken("cancel-owner@example.com");
		String otherToken = registerUserToken("cancel-other@example.com");
		String adminToken = loginAdminToken();

		Event event = saveEvent(
			"CANCEL-OWN-1",
			"Comedy Night",
			Instant.parse("2032-09-01T19:00:00Z"),
			new BigDecimal("500.00"),
			10);

		long bookingId = bookTickets(ownerToken, event.getId(), 4);
		assertThat(eventRepository.findById(event.getId()).orElseThrow().getSeatsAvailable()).isEqualTo(6);

		mockMvc.perform(post("/api/bookings/" + bookingId + "/cancel"))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.status").value(401));

		mockMvc.perform(post("/api/bookings/999999/cancel")
				.header("Authorization", "Bearer " + ownerToken))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.status").value(404));

		mockMvc.perform(post("/api/bookings/" + bookingId + "/cancel")
				.header("Authorization", "Bearer " + otherToken))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.status").value(403))
			.andExpect(jsonPath("$.requestId").isNotEmpty());

		// Admin who does not own the booking must also receive 403.
		mockMvc.perform(post("/api/bookings/" + bookingId + "/cancel")
				.header("Authorization", "Bearer " + adminToken))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.status").value(403));

		assertThat(eventRepository.findById(event.getId()).orElseThrow().getSeatsAvailable()).isEqualTo(6);

		mockMvc.perform(post("/api/bookings/" + bookingId + "/cancel")
				.header("Authorization", "Bearer " + ownerToken))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(bookingId))
			.andExpect(jsonPath("$.status").value("CANCELLED"))
			.andExpect(jsonPath("$.cancelledAt").isNotEmpty());

		assertThat(eventRepository.findById(event.getId()).orElseThrow().getSeatsAvailable()).isEqualTo(10);
	}

	@Test
	void cancelRejectsStartedEventsAndDoubleCancellationWithoutExtraSeats() throws Exception {
		String userToken = registerUserToken("cancel-rules@example.com");

		Event upcoming = saveEvent(
			"CANCEL-TWICE-1",
			"Future Gala",
			Instant.parse("2032-10-01T19:00:00Z"),
			new BigDecimal("750.00"),
			10);
		long upcomingBookingId = bookTickets(userToken, upcoming.getId(), 3);

		mockMvc.perform(post("/api/bookings/" + upcomingBookingId + "/cancel")
				.header("Authorization", "Bearer " + userToken))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("CANCELLED"));

		mockMvc.perform(post("/api/bookings/" + upcomingBookingId + "/cancel")
				.header("Authorization", "Bearer " + userToken))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.status").value(409))
			.andExpect(jsonPath("$.requestId").isNotEmpty());

		assertThat(eventRepository.findById(upcoming.getId()).orElseThrow().getSeatsAvailable()).isEqualTo(10);

		Event soonToStart = saveEvent(
			"CANCEL-STARTED-1",
			"Started Play",
			Instant.parse("2032-10-05T19:00:00Z"),
			new BigDecimal("650.00"),
			10);
		long startedBookingId = bookTickets(userToken, soonToStart.getId(), 2);

		// Move event start into the past to simulate cancelling after the event has started.
		jdbcTemplate.update(
			"UPDATE events SET starts_at = ? WHERE id = ?",
			Timestamp.from(Instant.parse("2020-01-01T00:00:00Z")),
			soonToStart.getId());

		mockMvc.perform(post("/api/bookings/" + startedBookingId + "/cancel")
				.header("Authorization", "Bearer " + userToken))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.status").value(409))
			.andExpect(jsonPath("$.requestId").isNotEmpty());

		assertThat(eventRepository.findById(soonToStart.getId()).orElseThrow().getSeatsAvailable()).isEqualTo(8);
	}

	private long bookTickets(String token, Long eventId, int tickets) throws Exception {
		String body = mockMvc.perform(post("/api/events/" + eventId + "/book")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"tickets":%d}
					""".formatted(tickets)))
			.andExpect(status().isCreated())
			.andReturn()
			.getResponse()
			.getContentAsString();
		Number id = JsonPath.read(body, "$.id");
		return id.longValue();
	}

	private Event saveEvent(String code, String name, Instant startsAt, BigDecimal price, int seats) {
		Event saved = eventRepository.save(new Event(
			code,
			name,
			"Main Hall",
			EventCategory.CONCERT,
			startsAt,
			price,
			seats,
			Instant.now()));
		createdEventIds.add(saved.getId());
		return saved;
	}

	private String loginAdminToken() throws Exception {
		String body = mockMvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"email":"admin@example.com","password":"admin-test-pass"}
					"""))
			.andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsString();
		return JsonPath.read(body, "$.token");
	}

	private String registerUserToken(String email) throws Exception {
		String body = mockMvc.perform(post("/api/auth/register")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"name":"Member","email":"%s","password":"password123"}
					""".formatted(email)))
			.andExpect(status().isCreated())
			.andReturn()
			.getResponse()
			.getContentAsString();
		return JsonPath.read(body, "$.token");
	}

}
