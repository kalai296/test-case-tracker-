package com.swiggy.testcasetracker.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.swiggy.testcasetracker.web.MergedTrackerResponse;
import java.time.Duration;
import org.springframework.boot.autoconfigure.cache.RedisCacheManagerBuilderCustomizer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;

@Configuration
@EnableCaching
public class CacheConfig {

    /** Cache the merged tracker response as JSON (the record is not java.io.Serializable). */
    @Bean
    RedisCacheManagerBuilderCustomizer mergedTrackerCache() {
        Jackson2JsonRedisSerializer<MergedTrackerResponse> serializer =
                new Jackson2JsonRedisSerializer<>(new ObjectMapper(), MergedTrackerResponse.class);
        return builder -> builder.withCacheConfiguration(
                "mergedTracker",
                RedisCacheConfiguration.defaultCacheConfig()
                        .entryTtl(Duration.ofSeconds(60))
                        .serializeValuesWith(SerializationPair.fromSerializer(serializer)));
    }
}
