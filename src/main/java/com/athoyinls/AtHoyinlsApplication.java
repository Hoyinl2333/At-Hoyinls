package com.athoyinls;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class AtHoyinlsApplication {

    public static void main(String[] args) {
        SpringApplication.run(AtHoyinlsApplication.class, args);
    }

}
