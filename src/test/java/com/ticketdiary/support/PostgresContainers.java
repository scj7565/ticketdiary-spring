package com.ticketdiary.support;

import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

// JVM당 하나만 만들어지는 PostgreSQL 컨테이너. static 필드라서 컨텍스트가 달라도 같은 컨테이너를 공유한다.
// @ImportTestcontainers(PostgresContainers.class)로 가져다 쓴다.
public final class PostgresContainers {

	@ServiceConnection
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(DockerImageName.parse("postgres:17"));

	private PostgresContainers() {
	}

}
