package com.echoarchive.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.boot.actuate.health.ReactiveRedisHealthIndicator;
import org.springframework.kafka.core.KafkaTemplate;

/**
 * Health Check Configuration
 * 
 * Configures custom health indicators for EchoArchive services.
 */
@Configuration
public class HealthConfiguration {

    @Bean
    public HealthIndicator redisHealthIndicator(RedisConnectionFactory connectionFactory) {
        return () -> {
            try (var connection = connectionFactory.getConnection()) {
                connection.ping();
                return Health.up().withDetail("host", connectionFactory.getConnectionString()).build();
            } catch (Exception e) {
                return Health.down().withDetail("error", e.getMessage()).build();
            }
        };
    }

    @Bean
    public HealthIndicator kafkaHealthIndicator(KafkaTemplate<String, Object> kafkaTemplate) {
        return () -> {
            try {
                kafkaTemplate.metrics();
                return Health.up().withDetail("brokers", kafkaTemplate.getKafkaProducerConfiguration().get("bootstrap.servers")).build();
            } catch (Exception e) {
                return Health.down().withDetail("error", e.getMessage()).build();
            }
        };
    }
}