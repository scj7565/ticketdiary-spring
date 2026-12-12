package com.ticketdiary.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.context.ImportTestcontainers;

// bootTestRun(TestTicketdiaryApplication)에서 Testcontainers DB로 앱을 띄울 때 사용한다.
@TestConfiguration(proxyBeanMethods = false)
@ImportTestcontainers(PostgresContainers.class)
public class TestcontainersConfiguration {

}
