package com.phandabiz.phandabiz_api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class PhandabizApiApplication {

	public static void main(String[] args) {
		SpringApplication.run(PhandabizApiApplication.class, args);
	}

}
