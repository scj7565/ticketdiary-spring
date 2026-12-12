package com.ticketdiary.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;

import jakarta.persistence.EntityManagerFactory;

@TestConfiguration(proxyBeanMethods = false)
public class SupportConfiguration {

	@Bean
	DatabaseCleaner databaseCleaner(JdbcTemplate jdbcTemplate) {
		return new DatabaseCleaner(jdbcTemplate);
	}

	@Bean
	QueryCounter queryCounter(EntityManagerFactory emf) {
		return new QueryCounter(emf);
	}

}
