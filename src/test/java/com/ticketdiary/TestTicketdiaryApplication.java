package com.ticketdiary;

import org.springframework.boot.SpringApplication;

public class TestTicketdiaryApplication {

	public static void main(String[] args) {
		SpringApplication.from(TicketdiaryApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
