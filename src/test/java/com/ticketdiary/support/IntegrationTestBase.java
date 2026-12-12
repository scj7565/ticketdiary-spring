package com.ticketdiary.support;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.context.ImportTestcontainers;
import org.springframework.context.annotation.Import;

// DB가 필요한 테스트의 공통 베이스. 모든 하위 클래스가 같은 설정을 쓰므로 스프링 컨텍스트도 캐시되어 재사용된다.
@SpringBootTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@ImportTestcontainers(PostgresContainers.class)
@Import(SupportConfiguration.class)
public abstract class IntegrationTestBase {

	@Autowired
	protected DatabaseCleaner databaseCleaner;

	@Autowired
	protected QueryCounter queryCounter;

}
