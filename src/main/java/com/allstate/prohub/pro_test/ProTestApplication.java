package com.allstate.prohub.pro_test;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class ProTestApplication {

	public static void main(String[] args) {
		SpringApplication.run(ProTestApplication.class, args);
	}

}
