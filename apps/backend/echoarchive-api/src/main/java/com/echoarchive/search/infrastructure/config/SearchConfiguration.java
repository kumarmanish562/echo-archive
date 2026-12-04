package com.echoarchive.search.infrastructure.config;

import com.echoarchive.search.domain.port.EmbeddingProvider;
import com.echoarchive.search.infrastructure.embedding.EmbeddingProperties;
import com.echoarchive.search.infrastructure.embedding.LocalFeatureHashEmbeddingProvider;
import com.echoarchive.search.infrastructure.embedding.LocalHttpEmbeddingProvider;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(EmbeddingProperties.class)
public class SearchConfiguration {

    @Bean
    public EmbeddingProvider localHttpEmbeddingProvider(EmbeddingProperties properties, ObjectMapper objectMapper) {
        return new LocalHttpEmbeddingProvider(properties, objectMapper);
    }

    @Bean
    public EmbeddingProvider localFeatureHashEmbeddingProvider(EmbeddingProperties properties) {
        return new LocalFeatureHashEmbeddingProvider(properties);
    }
}
