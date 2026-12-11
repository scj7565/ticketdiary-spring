package com.ticketdiary.global.config;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ClockConfig {

	public static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

	// 현재 시각은 항상 이 빈에서 얻는다. 테스트에서는 고정 Clock으로 교체한다.
	@Bean
	public Clock clock() {
		return Clock.system(SEOUL);
	}

}
