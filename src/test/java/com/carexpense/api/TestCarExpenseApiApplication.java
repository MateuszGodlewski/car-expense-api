package com.carexpense.api;

import org.springframework.boot.SpringApplication;

public class TestCarExpenseApiApplication {

	public static void main(String[] args) {
		SpringApplication.from(CarExpenseApiApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
