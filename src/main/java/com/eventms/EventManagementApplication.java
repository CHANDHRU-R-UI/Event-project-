package com.eventms;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the Event Registration and QR-Based Attendance Management System.
 *
 * @SpringBootApplication enables:
 *  - @Configuration: marks this class as a source of Spring bean definitions
 *  - @EnableAutoConfiguration: automatically configures Tomcat, Spring MVC, JPA, Security, etc.
 *  - @ComponentScan: scans com.eventms.* for controllers, services, repositories, and configs
 */
@SpringBootApplication
public class EventManagementApplication {

    public static void main(String[] args) {
        SpringApplication.run(EventManagementApplication.class, args);
    }
}

