package com.daon.daonpay;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class DaonpayApplication {

	public static void main(String[] args) {
		SpringApplication.run(DaonpayApplication.class, args);
	}

}
