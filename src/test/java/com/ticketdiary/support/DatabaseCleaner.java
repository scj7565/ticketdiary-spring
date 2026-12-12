package com.ticketdiary.support;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;

// 커밋된 데이터를 지워야 하는 테스트(락, 배치, 다중 인스턴스)에서 사용한다.
// @Transactional 롤백은 다른 트랜잭션이 보는 커밋 결과를 검증할 수 없기 때문이다.
public class DatabaseCleaner {

	private static final String FLYWAY_HISTORY = "flyway_schema_history";

	private final JdbcTemplate jdbc;

	public DatabaseCleaner(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	// 시퀀스는 컬럼 소유가 아니라 RESTART IDENTITY로 초기화되지 않는다. 테스트는 ID 값에 의존하지 않는다.
	public void cleanAll() {
		List<String> tables = jdbc.queryForList(
				"SELECT tablename FROM pg_tables WHERE schemaname = 'public' AND tablename <> ?",
				String.class, FLYWAY_HISTORY);
		if (tables.isEmpty()) {
			return;
		}
		jdbc.execute("TRUNCATE TABLE " + String.join(", ", tables) + " CASCADE");
	}

}
