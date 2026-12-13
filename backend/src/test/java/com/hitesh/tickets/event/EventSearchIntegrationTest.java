package com.hitesh.tickets.event;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hitesh.tickets.AbstractIntegrationTest;
import com.jayway.jsonpath.JsonPath;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
class EventSearchIntegrationTest extends AbstractIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private EventRepository eventRepository;

	@BeforeEach
	void seedEvents() {
		eventRepository.deleteAll();
		Instant now = Instant.now();
		eventRepository.save(new Event(
			"SRCH-PAST", "Old Rock", "Mumbai Arena", EventCategory.CONCERT,
			Instant.parse("2020-01-01T10:00:00Z"), new BigDecimal("500.00"), 50, now));
		eventRepository.save(new Event(
			"SRCH-1", "Indie Rock Night", "Mumbai Arena", EventCategory.CONCERT,
			Instant.parse("2031-05-10T18:00:00Z"), new BigDecimal("1200.00"), 100, now));
		eventRepository.save(new Event(
			"SRCH-2", "Spring Conf", "Bengaluru Hall", EventCategory.CONFERENCE,
			Instant.parse("2031-06-15T10:00:00Z"), new BigDecimal("2500.00"), 80, now));
		eventRepository.save(new Event(
			"SRCH-3", "Derby Match", "Mumbai Stadium", EventCategory.SPORTS,
			Instant.parse("2031-07-20T16:00:00Z"), new BigDecimal("800.00"), 200, now));
	}

	@Test
	void searchReturnsOnlyUpcomingEventsAndSupportsEachAndCombinedFilters() throws Exception {
		String userToken = registerUserToken("search-user@example.com");

		// Requires authentication.
		mockMvc.perform(get("/api/events/search"))
			.andExpect(status().isUnauthorized());

		// No filters -> all upcoming events, excluding past event.
		mockMvc.perform(get("/api/events/search")
				.header("Authorization", "Bearer " + userToken))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$", hasSize(3)))
			.andExpect(jsonPath("$[*].eventCode", not(hasItem("SRCH-PAST"))));

		// Name filter (case-insensitive substring, upcoming only).
		mockMvc.perform(get("/api/events/search")
				.param("name", "rock")
				.header("Authorization", "Bearer " + userToken))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$", hasSize(1)))
			.andExpect(jsonPath("$[0].eventCode").value("SRCH-1"));

		// Venue filter.
		mockMvc.perform(get("/api/events/search")
				.param("venue", "mumbai")
				.header("Authorization", "Bearer " + userToken))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$", hasSize(2)));

		// Category filter.
		mockMvc.perform(get("/api/events/search")
				.param("category", "CONFERENCE")
				.header("Authorization", "Bearer " + userToken))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$", hasSize(1)))
			.andExpect(jsonPath("$[0].eventCode").value("SRCH-2"));

		// Date range filter.
		mockMvc.perform(get("/api/events/search")
				.param("from", "2031-06-01T00:00:00Z")
				.param("to", "2031-06-30T23:59:59Z")
				.header("Authorization", "Bearer " + userToken))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$", hasSize(1)))
			.andExpect(jsonPath("$[0].eventCode").value("SRCH-2"));

		// Price range filter.
		mockMvc.perform(get("/api/events/search")
				.param("minPrice", "1000")
				.param("maxPrice", "2000")
				.header("Authorization", "Bearer " + userToken))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$", hasSize(1)))
			.andExpect(jsonPath("$[0].eventCode").value("SRCH-1"));

		// Combined filters.
		mockMvc.perform(get("/api/events/search")
				.param("venue", "mumbai")
				.param("category", "SPORTS")
				.param("maxPrice", "1000")
				.header("Authorization", "Bearer " + userToken))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$", hasSize(1)))
			.andExpect(jsonPath("$[0].eventCode").value("SRCH-3"));
	}

	@Test
	void searchRejectsInvalidRangesOrCategoryWith400() throws Exception {
		String userToken = registerUserToken("search-bad@example.com");

		mockMvc.perform(get("/api/events/search")
				.param("minPrice", "2000")
				.param("maxPrice", "1000")
				.header("Authorization", "Bearer " + userToken))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.status").value(400))
			.andExpect(jsonPath("$.requestId").isNotEmpty());

		mockMvc.perform(get("/api/events/search")
				.param("from", "2031-07-01T00:00:00Z")
				.param("to", "2031-06-01T00:00:00Z")
				.header("Authorization", "Bearer " + userToken))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.status").value(400));

		mockMvc.perform(get("/api/events/search")
				.param("category", "INVALID")
				.header("Authorization", "Bearer " + userToken))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.status").value(400));
	}

	private String registerUserToken(String email) throws Exception {
		String body = mockMvc.perform(post("/api/auth/register")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"name":"Searcher","email":"%s","password":"password123"}
					""".formatted(email)))
			.andExpect(status().isCreated())
			.andReturn()
			.getResponse()
			.getContentAsString();
		return JsonPath.read(body, "$.token");
	}

}
