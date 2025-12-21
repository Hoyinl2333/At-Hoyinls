package com.ho.hoecommerce;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class HoECommerceApplication {

    public static void main(String[] args) {
        SpringApplication.run(HoECommerceApplication.class, args);
    }

}
