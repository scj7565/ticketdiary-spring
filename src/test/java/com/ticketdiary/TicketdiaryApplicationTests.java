package com.ticketdiary;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class TicketdiaryApplicationTests {

	@Autowired
	Environment env;

	@Autowired
	Clock clock;

	@Test
	void contextLoads() {
	}

	@Test
	void OSIV가_꺼져_있다() {
		assertThat(env.getProperty("spring.jpa.open-in-view", Boolean.class)).isFalse();
	}

	@Test
	void Clock은_서울_시간대다() {
		assertThat(clock.getZone().getId()).isEqualTo("Asia/Seoul");
	}

}
