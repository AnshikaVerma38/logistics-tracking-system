package com.logistics.trackingsystem;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class LogisticsTrackingSystemApplication {
	public static void main(String[] args) {
		SpringApplication.run(LogisticsTrackingSystemApplication.class, args);
	}
}