package com.hitesh.tickets.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hitesh.tickets.AbstractIntegrationTest;
import java.time.Duration;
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

}
