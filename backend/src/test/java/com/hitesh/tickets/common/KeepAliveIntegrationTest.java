package com.hitesh.tickets.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hitesh.tickets.AbstractIntegrationTest;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.scheduling.config.FixedDelayTask;
import org.springframework.scheduling.config.FixedRateTask;
import org.springframework.scheduling.config.IntervalTask;
import org.springframework.scheduling.config.ScheduledTask;
import org.springframework.scheduling.config.ScheduledTaskHolder;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
class KeepAliveIntegrationTest extends AbstractIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired(required = false)
	private ScheduledTaskHolder scheduledTaskHolder;

	@Test
	void publicPingEndpointReturnsAliveWithoutAuth() throws Exception {
		mockMvc.perform(get("/api/ping"))
			.andExpect(status().isOk())
			.andExpect(header().exists("X-Request-Id"))
			.andExpect(jsonPath("$.status").value("ALIVE"))
			.andExpect(jsonPath("$.timestamp").isNotEmpty());
	}

	@Test
	void keepAliveSchedulerIsRegisteredForTenMinuteInterval() {
		assertThat(scheduledTaskHolder)
			.withFailMessage("Expected @EnableScheduling and a 10-minute keep-alive scheduled task")
			.isNotNull();

		long tenMinutesMs = Duration.ofMinutes(10).toMillis();
		assertThat(scheduledTaskHolder.getScheduledTasks())
			.map(ScheduledTask::getTask)
			.anySatisfy(task -> {
				assertThat(task).isInstanceOfAny(FixedDelayTask.class, FixedRateTask.class);
				assertThat(((IntervalTask) task).getIntervalDuration().toMillis()).isEqualTo(tenMinutesMs);
			});
	}

	@Test
	void keepAliveSchedulerSendsGetPingToConfiguredUrl() throws Exception {
		AtomicInteger hits = new AtomicInteger();
		HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext("/api/ping", exchange -> {
			if ("GET".equals(exchange.getRequestMethod())) {
				hits.incrementAndGet();
			}
			byte[] body = "{\"status\":\"ALIVE\"}".getBytes();
			exchange.sendResponseHeaders(200, body.length);
			exchange.getResponseBody().write(body);
			exchange.close();
		});
		server.start();
		try {
			int port = server.getAddress().getPort();
			KeepAliveScheduler scheduler = new KeepAliveScheduler("http://127.0.0.1:" + port + "/");
			scheduler.pingSelf();
			assertThat(hits.get()).isEqualTo(1);

			KeepAliveScheduler disabled = new KeepAliveScheduler(HttpClient.newHttpClient(), "");
			disabled.pingSelf();
		} finally {
			server.stop(0);
		}
	}

}
