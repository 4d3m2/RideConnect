package com.example.RideConnect.common.config;

import com.example.RideConnect.application.dto.response.PublicUserDto;
import com.example.RideConnect.infrastructure.cache.CacheProperties;
import java.time.Duration;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;
import org.springframework.data.redis.serializer.StringRedisSerializer;

/** Only authenticated public summaries can enter Redis. Ignore legacy full-profile keys. */
@Configuration
@EnableCaching
@ConditionalOnProperty(name = "spring.cache.type", havingValue = "redis", matchIfMissing = true)
@RequiredArgsConstructor
public class CacheConfig {

  public static final String CACHE_USERS = "public-users-v1";
  private final CacheProperties cacheProperties;

  @Bean
  public RedisCacheManager cacheManager(RedisConnectionFactory factory) {
    var summaries =
        cacheConfiguration(
            PublicUserDto.class, Duration.ofSeconds(cacheProperties.getUsersTtlSeconds()));
    return RedisCacheManager.builder(factory)
        .withInitialCacheConfigurations(Map.of(CACHE_USERS, summaries))
        .transactionAware()
        .build();
  }

  private <T> RedisCacheConfiguration cacheConfiguration(Class<T> type, Duration ttl) {

    JacksonJsonRedisSerializer<T> serializer = new JacksonJsonRedisSerializer<>(type);

    return RedisCacheConfiguration.defaultCacheConfig()
        .disableCachingNullValues()

        /*
         * Store Redis keys as plain UTF-8 strings.
         *
         * Example:
         *
         * public-users-v1::1cf7f557-69a8-4d10-b45a-e0a996c39848
         *
         * instead of binary data.
         */
        .serializeKeysWith(SerializationPair.fromSerializer(new StringRedisSerializer()))

        /*
         * Serialize values as JSON.
         *
         * Unlike Object.class, this serializer already knows the target
         * Java type and can reconstruct it correctly.
         */
        .serializeValuesWith(SerializationPair.fromSerializer(serializer))

        /*
         * Configure the Time-To-Live for this cache.
         *
         * Every cache can have a different expiration policy.
         */
        .entryTtl(ttl);
  }
}
