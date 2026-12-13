package com.hitesh.tickets.event;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hitesh.tickets.AbstractIntegrationTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
class EventControllerIntegrationTest extends AbstractIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void adminCanCreateListUpdateAndDeleteEvent() throws Exception {
		String adminToken = loginAdminToken();
		String userToken = registerUserToken("evt-viewer@example.com");

		String created = mockMvc.perform(post("/api/events")
				.header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "eventCode": "rock-2026",
					  "name": "Rock Night",
					  "venue": "Mumbai Arena",
					  "category": "CONCERT",
					  "startsAt": "2030-05-01T18:00:00Z",
					  "price": 1500.00,
					  "seatsAvailable": 100
					}
					"""))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.id").isNumber())
			.andExpect(jsonPath("$.eventCode").value("ROCK-2026"))
			.andExpect(jsonPath("$.name").value("Rock Night"))
			.andExpect(jsonPath("$.seatsAvailable").value(100))
			.andReturn()
			.getResponse()
			.getContentAsString();

		Number id = JsonPath.read(created, "$.id");

		mockMvc.perform(get("/api/events")
				.header("Authorization", "Bearer " + userToken))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[?(@.eventCode == 'ROCK-2026')]").isNotEmpty());

		mockMvc.perform(put("/api/events/" + id)
				.header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "eventCode": "ROCK-2026",
					  "name": "Rock Night Updated",
					  "venue": "Pune Stadium",
					  "category": "CONCERT",
					  "startsAt": "2030-05-02T18:00:00Z",
					  "price": 1750.00,
					  "seatsAvailable": 120
					}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.name").value("Rock Night Updated"))
			.andExpect(jsonPath("$.venue").value("Pune Stadium"));

		mockMvc.perform(delete("/api/events/" + id)
				.header("Authorization", "Bearer " + adminToken))
			.andExpect(status().isNoContent());

		mockMvc.perform(delete("/api/events/" + id)
				.header("Authorization", "Bearer " + adminToken))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.status").value(404));
	}

	@Test
	void duplicateEventCodeReturns409OnCreateAndUpdate() throws Exception {
		String adminToken = loginAdminToken();

		mockMvc.perform(post("/api/events")
				.header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "eventCode": "CONF-101",
					  "name": "Java Conf",
					  "venue": "Bengaluru",
					  "category": "CONFERENCE",
					  "startsAt": "2030-06-01T09:00:00Z",
					  "price": 500.00,
					  "seatsAvailable": 50
					}
					"""))
			.andExpect(status().isCreated());

		// Lowercase variant must collide with stored uppercase eventCode.
		mockMvc.perform(post("/api/events")
				.header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "eventCode": "conf-101",
					  "name": "Duplicate Conf",
					  "venue": "Delhi",
					  "category": "CONFERENCE",
					  "startsAt": "2030-06-02T09:00:00Z",
					  "price": 500.00,
					  "seatsAvailable": 50
					}
					"""))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.status").value(409))
			.andExpect(jsonPath("$.requestId").isNotEmpty());

		String second = mockMvc.perform(post("/api/events")
				.header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "eventCode": "CONF-102",
					  "name": "Cloud Conf",
					  "venue": "Hyderabad",
					  "category": "CONFERENCE",
					  "startsAt": "2030-06-03T09:00:00Z",
					  "price": 600.00,
					  "seatsAvailable": 80
					}
					"""))
			.andExpect(status().isCreated())
			.andReturn()
			.getResponse()
			.getContentAsString();
		Number secondId = JsonPath.read(second, "$.id");

		mockMvc.perform(put("/api/events/" + secondId)
				.header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "eventCode": "conf-101",
					  "name": "Cloud Conf",
					  "venue": "Hyderabad",
					  "category": "CONFERENCE",
					  "startsAt": "2030-06-03T09:00:00Z",
					  "price": 600.00,
					  "seatsAvailable": 80
					}
					"""))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.status").value(409));
	}

	@Test
	void nonAdminGets403OnEventMutations() throws Exception {
		String userToken = registerUserToken("non-admin@example.com");
		String payload = """
			{
			  "eventCode": "SPORTS-1",
			  "name": "Derby",
			  "venue": "Kolkata",
			  "category": "SPORTS",
			  "startsAt": "2030-07-01T15:00:00Z",
			  "price": 300.00,
			  "seatsAvailable": 200
			}
			""";

		mockMvc.perform(post("/api/events")
				.header("Authorization", "Bearer " + userToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content(payload))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.status").value(403))
			.andExpect(jsonPath("$.requestId").isNotEmpty());

		mockMvc.perform(put("/api/events/1")
				.header("Authorization", "Bearer " + userToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content(payload))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.status").value(403));

		mockMvc.perform(delete("/api/events/1")
				.header("Authorization", "Bearer " + userToken))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.status").value(403));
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
					{"name":"Test User","email":"%s","password":"password123"}
					""".formatted(email)))
			.andExpect(status().isCreated())
			.andReturn()
			.getResponse()
			.getContentAsString();
		return JsonPath.read(body, "$.token");
	}

}
