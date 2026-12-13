package com.hitesh.tickets.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hitesh.tickets.AbstractIntegrationTest;
import com.jayway.jsonpath.JsonPath;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class LoggingAndAuditIntegrationTest extends AbstractIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private final List<Long> createdEventIds = new ArrayList<>();
	private final List<String> recordedRequestIds = new ArrayList<>();

	@AfterEach
	void cleanupTestRows() {
		for (String requestId : recordedRequestIds) {
			jdbcTemplate.update("DELETE FROM audit_logs WHERE request_id = ?", requestId);
		}
		recordedRequestIds.clear();

		for (Long eventId : createdEventIds) {
			jdbcTemplate.update("DELETE FROM bookings WHERE event_id = ?", eventId);
			jdbcTemplate.update("DELETE FROM events WHERE id = ?", eventId);
		}
		createdEventIds.clear();
	}

	@Test
	void requestIdPropagatedInHeadersErrorsAndStructuredLogs(CapturedOutput output) throws Exception {
		String userToken = registerUserToken("log-user@example.com", "password123", "req-log-reg-1");
		String customRequestId = "req-m6-custom-123";
		recordedRequestIds.add(customRequestId);

		mockMvc.perform(get("/api/events")
				.header("Authorization", "Bearer " + userToken)
				.header("X-Request-Id", customRequestId))
			.andExpect(status().isOk())
			.andExpect(header().string("X-Request-Id", customRequestId));

		MvcResult forbiddenResult = mockMvc.perform(post("/api/events")
				.header("Authorization", "Bearer " + userToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "eventCode": "LOG-FORBIDDEN-1",
					  "name": "Blocked Event",
					  "venue": "Hall A",
					  "category": "CONCERT",
					  "startsAt": "2032-11-01T18:00:00Z",
					  "price": 500.00,
					  "seatsAvailable": 20
					}
					"""))
			.andExpect(status().isForbidden())
			.andExpect(header().exists("X-Request-Id"))
			.andExpect(jsonPath("$.status").value(403))
			.andExpect(jsonPath("$.requestId").isNotEmpty())
			.andReturn();

		String generatedRequestId = forbiddenResult.getResponse().getHeader("X-Request-Id");
		String bodyRequestId = JsonPath.read(forbiddenResult.getResponse().getContentAsString(), "$.requestId");
		assertThat(generatedRequestId).isNotBlank().isEqualTo(bodyRequestId);
		recordedRequestIds.add(generatedRequestId);

		List<String> logLines = Arrays.asList(output.getOut().split("\\R"));
		assertThat(logLines)
			.anySatisfy(line -> assertThat(line)
				.contains(customRequestId)
				.contains("GET")
				.contains("/api/events")
				.contains("200"));
		assertThat(logLines)
			.anySatisfy(line -> assertThat(line)
				.contains(generatedRequestId)
				.contains("POST")
				.contains("/api/events")
				.contains("403"));
	}

	@Test
	void auditLogsRecordDomainActionsWithUserAndRequestId() throws Exception {
		String userEmail = "audit-user@example.com";
		String regRequestId = "req-audit-reg-1";
		String userToken = registerUserToken(userEmail, "password123", regRequestId);
		Long userId = findUserIdByEmail(userEmail);

		Map<String, Object> registerAudit = findSingleAuditByRequestId(regRequestId);
		assertThat(((Number) registerAudit.get("user_id")).longValue()).isEqualTo(userId);
		assertThat(registerAudit.get("entity_type")).isEqualTo("USER");
		assertThat(((Number) registerAudit.get("entity_id")).longValue()).isEqualTo(userId);
		assertThat((String) registerAudit.get("action")).isNotBlank();
		assertThat(registerAudit.get("created_at")).isNotNull();

		String adminToken = loginAdminToken("req-audit-admin-login");
		Long adminId = findUserIdByEmail("admin@example.com");

		String createReqId = "req-audit-evt-create";
		recordedRequestIds.add(createReqId);
		String createdBody = mockMvc.perform(post("/api/events")
				.header("Authorization", "Bearer " + adminToken)
				.header("X-Request-Id", createReqId)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "eventCode": "AUDIT-EVT-1",
					  "name": "Audit Show",
					  "venue": "Main Arena",
					  "category": "CONCERT",
					  "startsAt": "2032-11-10T18:00:00Z",
					  "price": 1000.00,
					  "seatsAvailable": 25
					}
					"""))
			.andExpect(status().isCreated())
			.andReturn()
			.getResponse()
			.getContentAsString();
		Long eventId = ((Number) JsonPath.read(createdBody, "$.id")).longValue();
		createdEventIds.add(eventId);

		Map<String, Object> createAudit = findSingleAuditByRequestId(createReqId);
		assertThat(((Number) createAudit.get("user_id")).longValue()).isEqualTo(adminId);
		assertThat(createAudit.get("entity_type")).isEqualTo("EVENT");
		assertThat(((Number) createAudit.get("entity_id")).longValue()).isEqualTo(eventId);
		assertThat((String) createAudit.get("action")).isNotBlank();

		String updateReqId = "req-audit-evt-update";
		recordedRequestIds.add(updateReqId);
		mockMvc.perform(put("/api/events/" + eventId)
				.header("Authorization", "Bearer " + adminToken)
				.header("X-Request-Id", updateReqId)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "eventCode": "AUDIT-EVT-1",
					  "name": "Audit Show Updated",
					  "venue": "Main Arena",
					  "category": "CONCERT",
					  "startsAt": "2032-11-10T18:00:00Z",
					  "price": 1100.00,
					  "seatsAvailable": 25
					}
					"""))
			.andExpect(status().isOk());

		Map<String, Object> updateAudit = findSingleAuditByRequestId(updateReqId);
		assertThat(((Number) updateAudit.get("user_id")).longValue()).isEqualTo(adminId);
		assertThat(updateAudit.get("entity_type")).isEqualTo("EVENT");
		assertThat(((Number) updateAudit.get("entity_id")).longValue()).isEqualTo(eventId);

		String addSeatsReqId = "req-audit-evt-seats";
		recordedRequestIds.add(addSeatsReqId);
		mockMvc.perform(post("/api/events/" + eventId + "/add-seats")
				.header("Authorization", "Bearer " + adminToken)
				.header("X-Request-Id", addSeatsReqId)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"seats":15}
					"""))
			.andExpect(status().isOk());

		Map<String, Object> seatsAudit = findSingleAuditByRequestId(addSeatsReqId);
		assertThat(((Number) seatsAudit.get("user_id")).longValue()).isEqualTo(adminId);
		assertThat(seatsAudit.get("entity_type")).isEqualTo("EVENT");
		assertThat(((Number) seatsAudit.get("entity_id")).longValue()).isEqualTo(eventId);

		String bookReqId = "req-audit-book-1";
		recordedRequestIds.add(bookReqId);
		String bookingBody = mockMvc.perform(post("/api/events/" + eventId + "/book")
				.header("Authorization", "Bearer " + userToken)
				.header("X-Request-Id", bookReqId)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"tickets":2}
					"""))
			.andExpect(status().isCreated())
			.andReturn()
			.getResponse()
			.getContentAsString();
		Long bookingId = ((Number) JsonPath.read(bookingBody, "$.id")).longValue();

		Map<String, Object> bookAudit = findSingleAuditByRequestId(bookReqId);
		assertThat(((Number) bookAudit.get("user_id")).longValue()).isEqualTo(userId);
		assertThat(bookAudit.get("entity_type")).isEqualTo("BOOKING");
		assertThat(((Number) bookAudit.get("entity_id")).longValue()).isEqualTo(bookingId);

		String cancelReqId = "req-audit-cancel-1";
		recordedRequestIds.add(cancelReqId);
		mockMvc.perform(post("/api/bookings/" + bookingId + "/cancel")
				.header("Authorization", "Bearer " + userToken)
				.header("X-Request-Id", cancelReqId))
			.andExpect(status().isOk());

		Map<String, Object> cancelAudit = findSingleAuditByRequestId(cancelReqId);
		assertThat(((Number) cancelAudit.get("user_id")).longValue()).isEqualTo(userId);
		assertThat(cancelAudit.get("entity_type")).isEqualTo("BOOKING");
		assertThat(((Number) cancelAudit.get("entity_id")).longValue()).isEqualTo(bookingId);
		assertThat(cancelAudit.get("action")).isNotEqualTo(bookAudit.get("action"));

		String createDelReqId = "req-audit-evt-create-del";
		recordedRequestIds.add(createDelReqId);
		String deletableBody = mockMvc.perform(post("/api/events")
				.header("Authorization", "Bearer " + adminToken)
				.header("X-Request-Id", createDelReqId)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "eventCode": "AUDIT-DEL-1",
					  "name": "Deletable Event",
					  "venue": "Side Hall",
					  "category": "THEATRE",
					  "startsAt": "2032-12-01T18:00:00Z",
					  "price": 400.00,
					  "seatsAvailable": 10
					}
					"""))
			.andExpect(status().isCreated())
			.andReturn()
			.getResponse()
			.getContentAsString();
		Long deletableEventId = ((Number) JsonPath.read(deletableBody, "$.id")).longValue();
		createdEventIds.add(deletableEventId);

		String deleteReqId = "req-audit-evt-delete";
		recordedRequestIds.add(deleteReqId);
		mockMvc.perform(delete("/api/events/" + deletableEventId)
				.header("Authorization", "Bearer " + adminToken)
				.header("X-Request-Id", deleteReqId))
			.andExpect(status().isNoContent());

		Map<String, Object> deleteAudit = findSingleAuditByRequestId(deleteReqId);
		assertThat(((Number) deleteAudit.get("user_id")).longValue()).isEqualTo(adminId);
		assertThat(deleteAudit.get("entity_type")).isEqualTo("EVENT");
		assertThat(((Number) deleteAudit.get("entity_id")).longValue()).isEqualTo(deletableEventId);
	}

	@Test
	void logsAndAuditDetailsNeverExposeSecrets(CapturedOutput output) throws Exception {
		String rawPassword = "UniqueSecretPass!987";
		String regReqId = "req-secret-reg-1";
		String userToken = registerUserToken("secret-check@example.com", rawPassword, regReqId);

		String loginReqId = "req-secret-login-1";
		recordedRequestIds.add(loginReqId);
		String loginBody = mockMvc.perform(post("/api/auth/login")
				.header("X-Request-Id", loginReqId)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"email":"secret-check@example.com","password":"%s"}
					""".formatted(rawPassword)))
			.andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsString();
		String loginToken = JsonPath.read(loginBody, "$.token");

		String adminToken = loginAdminToken("req-secret-admin-login");

		String meReqId = "req-secret-me-1";
		recordedRequestIds.add(meReqId);
		mockMvc.perform(get("/api/auth/me")
				.header("Authorization", "Bearer " + loginToken)
				.header("X-Request-Id", meReqId))
			.andExpect(status().isOk());

		String allLogs = output.getOut() + "\n" + output.getErr();
		assertThat(allLogs)
			.contains(meReqId)
			.doesNotContain(rawPassword)
			.doesNotContain("admin-test-pass")
			.doesNotContain("test-only-jwt-secret-key-at-least-32-bytes-long")
			.doesNotContain(userToken)
			.doesNotContain(loginToken)
			.doesNotContain(adminToken)
			.doesNotContain("Bearer ");

		List<String> auditDetails = jdbcTemplate.queryForList(
			"SELECT COALESCE(details, '') FROM audit_logs", String.class);
		assertThat(auditDetails).noneSatisfy(details -> assertThat(details)
			.containsAnyOf(
				rawPassword,
				"admin-test-pass",
				"test-only-jwt-secret-key-at-least-32-bytes-long",
				userToken,
				loginToken,
				adminToken,
				"Bearer "));
	}

	private Map<String, Object> findSingleAuditByRequestId(String requestId) {
		List<Map<String, Object>> rows = jdbcTemplate.queryForList(
			"SELECT user_id, action, entity_type, entity_id, request_id, details, created_at "
				+ "FROM audit_logs WHERE request_id = ?",
			requestId);
		assertThat(rows)
			.withFailMessage("Expected 1 audit_logs row for request_id=%s, found %d", requestId, rows.size())
			.hasSize(1);
		return rows.getFirst();
	}

	private Long findUserIdByEmail(String email) {
		return jdbcTemplate.queryForObject(
			"SELECT id FROM users WHERE lower(email) = lower(?)", Long.class, email);
	}

	private String loginAdminToken(String requestId) throws Exception {
		recordedRequestIds.add(requestId);
		String body = mockMvc.perform(post("/api/auth/login")
				.header("X-Request-Id", requestId)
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

	private String registerUserToken(String email, String password, String requestId) throws Exception {
		recordedRequestIds.add(requestId);
		String body = mockMvc.perform(post("/api/auth/register")
				.header("X-Request-Id", requestId)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"name":"Audit Member","email":"%s","password":"%s"}
					""".formatted(email, password)))
			.andExpect(status().isCreated())
			.andReturn()
			.getResponse()
			.getContentAsString();
		return JsonPath.read(body, "$.token");
	}

}
