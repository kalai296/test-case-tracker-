package com.swiggy.testcasetracker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@EnableCaching
public class TrackerApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(TrackerApiApplication.class, args);
    }
}