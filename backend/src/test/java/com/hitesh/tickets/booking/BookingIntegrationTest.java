package com.hitesh.tickets.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hitesh.tickets.AbstractIntegrationTest;
import com.hitesh.tickets.event.Event;
import com.hitesh.tickets.event.EventCategory;
import com.hitesh.tickets.event.EventRepository;
import com.jayway.jsonpath.JsonPath;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
class BookingIntegrationTest extends AbstractIntegrationTest {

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
	void bookRequiresAuthAndReturns404ForMissingEvent() throws Exception {
		mockMvc.perform(post("/api/events/999999/book")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"tickets":1}
					"""))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.status").value(401))
			.andExpect(jsonPath("$.requestId").isNotEmpty());

		String userToken = registerUserToken("book-notfound@example.com");

		mockMvc.perform(post("/api/events/999999/book")
				.header("Authorization", "Bearer " + userToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"tickets":1}
					"""))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.status").value(404))
			.andExpect(jsonPath("$.requestId").isNotEmpty());
	}

	@Test
	void bookRejectsBadCountsAndPastEventsWithoutChangingSeats() throws Exception {
		String userToken = registerUserToken("book-rules@example.com");

		Event upcoming = saveEvent(
			"BOOK-UP-1",
			"Upcoming Show",
			Instant.parse("2032-05-10T18:00:00Z"),
			new BigDecimal("1200.00"),
			5);
		Event past = saveEvent(
			"BOOK-PAST-1",
			"Past Show",
			Instant.parse("2020-01-10T18:00:00Z"),
			new BigDecimal("900.00"),
			10);

		mockMvc.perform(post("/api/events/" + upcoming.getId() + "/book")
				.header("Authorization", "Bearer " + userToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"tickets":0}
					"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.status").value(400))
			.andExpect(jsonPath("$.requestId").isNotEmpty());

		mockMvc.perform(post("/api/events/" + upcoming.getId() + "/book")
				.header("Authorization", "Bearer " + userToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"tickets":-2}
					"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.status").value(400));

		mockMvc.perform(post("/api/events/" + upcoming.getId() + "/book")
				.header("Authorization", "Bearer " + userToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{}"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.status").value(400));

		mockMvc.perform(post("/api/events/" + upcoming.getId() + "/book")
				.header("Authorization", "Bearer " + userToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"tickets":1.5}
					"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.status").value(400))
			.andExpect(jsonPath("$.requestId").isNotEmpty());

		mockMvc.perform(post("/api/events/" + upcoming.getId() + "/book")
				.header("Authorization", "Bearer " + userToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"tickets":6}
					"""))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.status").value(409))
			.andExpect(jsonPath("$.requestId").isNotEmpty());

		mockMvc.perform(post("/api/events/" + past.getId() + "/book")
				.header("Authorization", "Bearer " + userToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"tickets":1}
					"""))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.status").value(409))
			.andExpect(jsonPath("$.requestId").isNotEmpty());

		assertThat(eventRepository.findById(upcoming.getId()).orElseThrow().getSeatsAvailable()).isEqualTo(5);
		assertThat(eventRepository.findById(past.getId()).orElseThrow().getSeatsAvailable()).isEqualTo(10);
	}

	@Test
	void bookSnapshotsTotalPriceAtBookingTimeAndDecrementsSeats() throws Exception {
		String adminToken = loginAdminToken();
		String userToken = registerUserToken("book-price@example.com");

		Event event = saveEvent(
			"BOOK-PRICE-1",
			"Jazz Evening",
			Instant.parse("2032-08-15T19:00:00Z"),
			new BigDecimal("1000.00"),
			10);

		String bookingJson = mockMvc.perform(post("/api/events/" + event.getId() + "/book")
				.header("Authorization", "Bearer " + userToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"tickets":2}
					"""))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.id").isNumber())
			.andExpect(jsonPath("$.eventId").value(event.getId()))
			.andExpect(jsonPath("$.eventCode").value("BOOK-PRICE-1"))
			.andExpect(jsonPath("$.tickets").value(2))
			.andExpect(jsonPath("$.totalPrice").value(2000.0))
			.andExpect(jsonPath("$.status").value("CONFIRMED"))
			.andExpect(jsonPath("$.bookedAt").isNotEmpty())
			.andReturn()
			.getResponse()
			.getContentAsString();

		Number bookingId = JsonPath.read(bookingJson, "$.id");
		assertThat(eventRepository.findById(event.getId()).orElseThrow().getSeatsAvailable()).isEqualTo(8);

		// Admin changes event price later; existing booking total_price must remain 2000.00.
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
				.put("/api/events/" + event.getId())
				.header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "eventCode": "BOOK-PRICE-1",
					  "name": "Jazz Evening",
					  "venue": "Main Hall",
					  "category": "CONCERT",
					  "startsAt": "2032-08-15T19:00:00Z",
					  "price": 1500.00,
					  "seatsAvailable": 8
					}
					"""))
			.andExpect(status().isOk());

		BigDecimal persistedTotal = jdbcTemplate.queryForObject(
			"SELECT total_price FROM bookings WHERE id = ?",
			BigDecimal.class,
			bookingId.longValue());
		assertThat(persistedTotal).isEqualByComparingTo("2000.00");
	}

	@Test
	void parallelBookRequestsPreventOverbookingWithLock() throws Exception {
		Event event = saveEvent(
			"BOOK-PAR-1",
			"Hot Concert",
			Instant.parse("2032-09-20T19:00:00Z"),
			new BigDecimal("500.00"),
			3);

		int threadCount = 6;
		List<String> tokens = new ArrayList<>();
		for (int i = 0; i < threadCount; i++) {
			tokens.add(registerUserToken("parallel-" + i + "@example.com"));
		}

		ExecutorService pool = Executors.newFixedThreadPool(threadCount);
		CountDownLatch ready = new CountDownLatch(threadCount);
		CountDownLatch start = new CountDownLatch(1);
		List<Callable<Integer>> tasks = new ArrayList<>();

		for (int i = 0; i < threadCount; i++) {
			String token = tokens.get(i);
			tasks.add(() -> {
				ready.countDown();
				start.await(5, TimeUnit.SECONDS);
				return mockMvc.perform(post("/api/events/" + event.getId() + "/book")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
							{"tickets":1}
							"""))
					.andReturn()
					.getResponse()
					.getStatus();
			});
		}

		try {
			List<Future<Integer>> futures = new ArrayList<>();
			for (Callable<Integer> task : tasks) {
				futures.add(pool.submit(task));
			}
			assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
			start.countDown();

			List<Integer> statuses = new ArrayList<>();
			for (Future<Integer> future : futures) {
				statuses.add(future.get(15, TimeUnit.SECONDS));
			}

			long createdCount = statuses.stream().filter(s -> s == 201).count();
			long conflictCount = statuses.stream().filter(s -> s == 409).count();

			assertThat(createdCount).isEqualTo(3);
			assertThat(conflictCount).isEqualTo(3);
			assertThat(eventRepository.findById(event.getId()).orElseThrow().getSeatsAvailable()).isZero();

			Integer bookedTickets = jdbcTemplate.queryForObject(
				"SELECT COALESCE(SUM(tickets), 0) FROM bookings WHERE event_id = ? AND status = 'CONFIRMED'",
				Integer.class,
				event.getId());
			assertThat(bookedTickets).isEqualTo(3);
		} finally {
			pool.shutdownNow();
		}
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
					{"name":"Booker","email":"%s","password":"password123"}
					""".formatted(email)))
			.andExpect(status().isCreated())
			.andReturn()
			.getResponse()
			.getContentAsString();
		return JsonPath.read(body, "$.token");
	}

}
