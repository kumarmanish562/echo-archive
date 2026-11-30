package com.echoarchive.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.jdbc.datasource.DataSourceHealthIndicator;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.boot.actuate.health.NamedHealthIndicator;
import org.springframework.boot.actuate.health.HealthContributor;
import org.springframework.boot.actuate.health.CompositeHealthContributor;
import org.springframework.boot.actuate.health.HealthContributorRegistry;
import org.springframework.boot.actuate.health.HealthContributorRegistrations;
import org.springframework.boot.actuate.health.HealthContributorAutoConfiguration;

import javax.sql.DataSource;

/**
 * Health Check Configuration
 * 
 * Configures custom health indicators for EchoArchive services
 */
@Configuration
public class HealthCheckConfiguration {

    @Bean
    public HealthIndicator postgresqlHealthIndicator(DataSource dataSource) {
        return new DataSourceHealthIndicator(dataSource);
    }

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

    @Bean
    public HealthIndicator databaseMigrationHealthIndicator(org.flywaydb.core.Flyway flyway) {
        return () -> {
            try {
                flyway.info();
                return Health.up().build();
            } catch (Exception e) {
                return Health.down().withDetail("error", e.getMessage()).build();
            }
        };
    }
}