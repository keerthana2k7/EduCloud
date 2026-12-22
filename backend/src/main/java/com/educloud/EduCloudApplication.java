package com.educloud;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for the EduCloud Student Management System backend API.
 *
 * <p>Uses a modular monolithic architecture organized under {@code com.educloud}:
 * controller, service, repository, entity, dto, mapper, security, exception,
 * validation, audit, config, and util.
 */
@SpringBootApplication
public class EduCloudApplication {

    public static void main(String[] args) {
        SpringApplication.run(EduCloudApplication.class, args);
    }
}
