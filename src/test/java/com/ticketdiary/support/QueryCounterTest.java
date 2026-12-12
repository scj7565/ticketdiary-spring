package com.ticketdiary.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import jakarta.persistence.EntityManager;

// 엔티티가 아직 없으므로 native query로 헬퍼 자체를 검증한다. 실제 N+1 테스트는 티켓 목록 이슈(#19~#20)에서 작성한다.
class QueryCounterTest extends IntegrationTestBase {

	@Autowired
	EntityManager em;

	@Test
	void 실행한_SQL_수를_센다() {
		long count = queryCounter.count(() -> {
			for (int i = 0; i < 3; i++) {
				em.createNativeQuery("SELECT 1").getSingleResult();
			}
		});
		assertThat(count).isEqualTo(3);
	}

	@Test
	void 쿼리가_없으면_0이다() {
		assertThat(queryCounter.count(() -> {
		})).isZero();
	}

	@Test
	void 이전_측정값이_다음_측정에_섞이지_않는다() {
		queryCounter.count(() -> em.createNativeQuery("SELECT 1").getSingleResult());
		long count = queryCounter.count(() -> em.createNativeQuery("SELECT 1").getSingleResult());
		assertThat(count).isEqualTo(1);
	}

	@Test
	void 기대한_횟수와_같으면_통과한다() {
		queryCounter.assertCount(2, () -> {
			em.createNativeQuery("SELECT 1").getSingleResult();
			em.createNativeQuery("SELECT 2").getSingleResult();
		});
	}

	@Test
	void 기대한_횟수와_다르면_실제_횟수를_담아_실패한다() {
		assertThatThrownBy(() -> queryCounter.assertCount(1, () -> {
			em.createNativeQuery("SELECT 1").getSingleResult();
			em.createNativeQuery("SELECT 2").getSingleResult();
		})).isInstanceOf(AssertionError.class).hasMessageContaining("실제 2");
	}

}
