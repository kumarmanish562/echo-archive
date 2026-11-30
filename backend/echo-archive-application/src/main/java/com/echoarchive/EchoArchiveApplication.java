package com.echoarchive;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * EchoArchive Main Application Entry Point
 * 
 * AI-powered digital cultural heritage preservation and discovery platform
 */
@SpringBootApplication
@EnableCaching
@EnableAsync
@EnableScheduling
public class EchoArchiveApplication {

    public static void main(String[] args) {
        SpringApplication.run(EchoArchiveApplication.class, args);
    }
}