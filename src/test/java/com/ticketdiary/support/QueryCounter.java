package com.ticketdiary.support;

import static org.assertj.core.api.Assertions.assertThat;

import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;

import jakarta.persistence.EntityManagerFactory;

// Hibernate Statistics로 실행된 SQL 수를 센다. N+1 개선을 "쿼리 수 단언"으로 고정하는 데 쓴다.
// getQueryExecutionCount()는 JPQL/HQL만 세어서 지연 로딩(SELECT ... WHERE id=?)을 놓친다.
// 그래서 JDBC PreparedStatement 생성 수(getPrepareStatementCount)를 센다. 시퀀스 nextval 호출도 포함된다.
public class QueryCounter {

	private final Statistics statistics;

	public QueryCounter(EntityManagerFactory emf) {
		this.statistics = emf.unwrap(SessionFactory.class).getStatistics();
		this.statistics.setStatisticsEnabled(true);
	}

	public long count(Runnable block) {
		statistics.clear();
		block.run();
		return statistics.getPrepareStatementCount();
	}

	public void assertCount(long expected, Runnable block) {
		long actual = count(block);
		assertThat(actual).as("실행된 SQL 수 (기대 %d, 실제 %d)", expected, actual).isEqualTo(expected);
	}

}
