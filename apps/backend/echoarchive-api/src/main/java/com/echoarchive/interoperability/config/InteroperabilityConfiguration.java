package com.echoarchive.interoperability.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(InteroperabilityProperties.class)
public class InteroperabilityConfiguration {
}
