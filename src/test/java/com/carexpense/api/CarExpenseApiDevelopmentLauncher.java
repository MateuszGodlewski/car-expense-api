package com.carexpense.api;

import org.springframework.boot.SpringApplication;

public class CarExpenseApiDevelopmentLauncher {

	public static void main(String[] args) {
		SpringApplication.from(CarExpenseApiApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
