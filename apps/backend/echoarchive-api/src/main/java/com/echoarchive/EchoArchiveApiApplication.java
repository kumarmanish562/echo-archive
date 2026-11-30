package com.echoarchive;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * EchoArchive API Application
 * 
 * Main entry point for the EchoArchive Spring Boot application.
 * Provides REST API for digital cultural heritage preservation and discovery.
 */
@SpringBootApplication
@EnableCaching
@EnableAsync
@EnableScheduling
public class EchoArchiveApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(EchoArchiveApiApplication.class, args);
    }
}