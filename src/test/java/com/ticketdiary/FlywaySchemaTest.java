package com.ticketdiary;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

// V1 마이그레이션이 만든 제약이 실제로 동작하는지 검증한다. (테스트 베이스 정리는 #6에서)
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class FlywaySchemaTest {

	@Autowired
	JdbcTemplate jdbc;

	@Test
	void 시퀀스_증가폭은_allocationSize와_같은_50이다() {
		List<Long> increments = jdbc.queryForList(
				"SELECT increment_by FROM pg_sequences WHERE schemaname = 'public' AND sequencename LIKE '%\\_seq'",
				Long.class);
		assertThat(increments).hasSize(5).containsOnly(50L);
	}

	@Test
	void GUEST는_guest_token_hash가_없으면_저장할_수_없다() {
		assertThatThrownBy(() -> jdbc.update(
				"INSERT INTO users (id, role) VALUES (nextval('users_seq'), 'GUEST')"))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void KAKAO는_kakao_id가_없으면_저장할_수_없다() {
		assertThatThrownBy(() -> jdbc.update(
				"INSERT INTO users (id, role) VALUES (nextval('users_seq'), 'KAKAO')"))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void 관람일이_NULL이어도_같은_공연_티켓은_중복_등록할_수_없다() {
		long userId = insertGuest("hash-dup");
		long concertId = insertConcert("PF-DUP");
		insertTicket(userId, concertId, null);

		assertThatThrownBy(() -> insertTicket(userId, concertId, null))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void 관람일이_다르면_같은_공연_티켓을_여러_장_등록할_수_있다() {
		long userId = insertGuest("hash-multi");
		long concertId = insertConcert("PF-MULTI");
		insertTicket(userId, concertId, "2027-01-10");
		insertTicket(userId, concertId, "2027-01-11");

		Integer count = jdbc.queryForObject("SELECT count(*) FROM tickets WHERE user_id = ?", Integer.class, userId);
		assertThat(count).isEqualTo(2);
	}

	@Test
	void 사용자를_삭제하면_토큰_티켓_알림이_함께_삭제된다() {
		long userId = insertGuest("hash-cascade");
		long concertId = insertConcert("PF-CASCADE");
		long ticketId = insertTicket(userId, concertId, null);
		jdbc.update("INSERT INTO notifications (id, user_id, ticket_id, type, title, body, scheduled_at) "
				+ "VALUES (nextval('notifications_seq'), ?, ?, 'DAY_BEFORE', 't', 'b', now())", userId, ticketId);
		jdbc.update("INSERT INTO refresh_tokens (id, user_id, token_hash, expires_at) "
				+ "VALUES (nextval('refresh_tokens_seq'), ?, 'th-cascade', now())", userId);

		jdbc.update("DELETE FROM users WHERE id = ?", userId);

		assertThat(count("tickets", userId)).isZero();
		assertThat(count("notifications", userId)).isZero();
		assertThat(count("refresh_tokens", userId)).isZero();
	}

	@Test
	void 티켓이_있는_공연은_삭제할_수_없다() {
		long userId = insertGuest("hash-restrict");
		long concertId = insertConcert("PF-RESTRICT");
		insertTicket(userId, concertId, null);

		assertThatThrownBy(() -> jdbc.update("DELETE FROM concerts WHERE id = ?", concertId))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void 티켓당_같은_종류_알림은_한_건만_만들_수_있다() {
		long userId = insertGuest("hash-notif");
		long concertId = insertConcert("PF-NOTIF");
		long ticketId = insertTicket(userId, concertId, null);
		String sql = "INSERT INTO notifications (id, user_id, ticket_id, type, title, body, scheduled_at) "
				+ "VALUES (nextval('notifications_seq'), ?, ?, 'CONCERT_DAY', 't', 'b', now())";
		jdbc.update(sql, userId, ticketId);

		assertThatThrownBy(() -> jdbc.update(sql, userId, ticketId))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void PENDING_알림용_부분_인덱스가_존재한다() {
		String def = jdbc.queryForObject(
				"SELECT indexdef FROM pg_indexes WHERE indexname = 'idx_notifications_pending'", String.class);
		assertThat(def).contains("scheduled_at").contains("PENDING");
	}

	@Test
	void created_at은_기본값으로_채워진다() {
		long userId = insertGuest("hash-created");
		Object createdAt = jdbc.queryForObject("SELECT created_at FROM users WHERE id = ?", Object.class, userId);
		assertThat(createdAt).isNotNull();
	}

	private int count(String table, long userId) {
		return jdbc.queryForObject("SELECT count(*) FROM " + table + " WHERE user_id = ?", Integer.class, userId);
	}

	private long insertGuest(String hash) {
		return jdbc.queryForObject(
				"INSERT INTO users (id, role, guest_token_hash) VALUES (nextval('users_seq'), 'GUEST', ?) RETURNING id",
				Long.class, hash);
	}

	private long insertConcert(String kopisId) {
		return jdbc.queryForObject("INSERT INTO concerts (id, kopis_id, name, start_date, end_date) "
				+ "VALUES (nextval('concerts_seq'), ?, 'c', DATE '2027-01-10', DATE '2027-01-12') RETURNING id",
				Long.class, kopisId);
	}

	private long insertTicket(long userId, long concertId, String attendedDate) {
		return jdbc.queryForObject("INSERT INTO tickets (id, user_id, concert_id, status, attended_date) "
				+ "VALUES (nextval('tickets_seq'), ?, ?, 'BEFORE_CONCERT', CAST(? AS DATE)) RETURNING id",
				Long.class, userId, concertId, attendedDate);
	}

}
