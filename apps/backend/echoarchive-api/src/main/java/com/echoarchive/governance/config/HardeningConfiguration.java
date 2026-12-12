package com.echoarchive.governance.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(HardeningProperties.class)
public class HardeningConfiguration {
}
