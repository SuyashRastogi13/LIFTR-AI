package com.liftr;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Entry point. @SpringBootApplication turns on component scanning for every
 * class under com.liftr, so controllers, services and repositories are found
 * and wired together automatically (dependency injection).
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class LiftrApplication {

    public static void main(String[] args) {
        SpringApplication.run(LiftrApplication.class, args);
    }
}
