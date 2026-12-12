package com.ticketdiary.support;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

// @Transactional을 쓰지 않는다: 실제로 커밋된 데이터가 지워지는지 확인해야 하기 때문이다.
class DatabaseCleanerTest extends IntegrationTestBase {

	@Autowired
	JdbcTemplate jdbc;

	@Test
	void 커밋된_데이터를_모두_지우되_Flyway_이력은_남긴다() {
		jdbc.update("INSERT INTO users (id, role, guest_token_hash) VALUES (nextval('users_seq'), 'GUEST', 'cleaner-test')");
		jdbc.update("INSERT INTO concerts (id, kopis_id, name, start_date, end_date) "
				+ "VALUES (nextval('concerts_seq'), 'PF-CLEAN', 'c', DATE '2027-01-10', DATE '2027-01-10')");
		assertThat(jdbc.queryForObject("SELECT count(*) FROM users", Integer.class)).isEqualTo(1);

		databaseCleaner.cleanAll();

		assertThat(jdbc.queryForObject("SELECT count(*) FROM users", Integer.class)).isZero();
		assertThat(jdbc.queryForObject("SELECT count(*) FROM concerts", Integer.class)).isZero();
		assertThat(jdbc.queryForObject("SELECT count(*) FROM flyway_schema_history", Integer.class)).isPositive();
	}

}
