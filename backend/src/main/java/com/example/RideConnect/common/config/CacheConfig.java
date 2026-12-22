package com.example.RideConnect.common.config;

// import com.example.RideConnect.application.dto.response.RideResponseDto;
import com.example.RideConnect.application.dto.response.UserResponseDto;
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

/**
 * ============================================================================ Redis Cache
 * Configuration ============================================================================
 *
 * <p>This class configures Spring's Cache Abstraction to use Redis as the backing cache store.
 *
 * <p>We intentionally configure each cache with its own serializer instead of using a single
 * generic serializer.
 *
 * <p>Why? -------------------------------------------------------------------------- Spring Data
 * Redis 4 (used by Spring Boot 4) deprecated GenericJackson2JsonRedisSerializer, which used to
 * automatically embed Java type information (@class) into every cached object.
 *
 * <p>Example:
 *
 * <p>UserResponseDto ↓ JSON + @class ↓ UserResponseDto
 *
 * <p>Without that type information, deserializing into Object.class results in Jackson creating a
 * LinkedHashMap because it has no idea which Java type should be reconstructed.
 *
 * <p>Example:
 *
 * <p>UserResponseDto ↓ JSON ↓ LinkedHashMap ❌
 *
 * <p>which later causes:
 *
 * <p>ClassCastException: LinkedHashMap cannot be cast to UserResponseDto
 *
 * <p>-------------------------------------------------------------------------- Why not use
 * JacksonJsonRedisSerializer<Object>?
 * -------------------------------------------------------------------------- Although possible,
 * JacksonJsonRedisSerializer<Object> does NOT preserve runtime type information by default.
 *
 * <p>Prior to Spring Boot 4 this was typically solved by:
 *
 * <p>GenericJackson2JsonRedisSerializer
 *
 * <p>or
 *
 * <p>ObjectMapper.activateDefaultTyping(...)
 *
 * <p>Both approaches depend on polymorphic type metadata.
 *
 * <p>With Spring Boot 4 the ecosystem is currently in transition:
 *
 * <p>• Spring Boot uses Jackson 3 (tools.jackson.*) • Some libraries (for example JJWT 0.12.x)
 * still depend on Jackson 2 (com.fasterxml.jackson.*)
 *
 * <p>Until the ecosystem fully migrates, configuring a generic polymorphic ObjectMapper becomes
 * considerably more complicated than before.
 *
 * <p>Instead we choose the simpler and more explicit approach:
 *
 * <p>Every cache stores exactly one DTO type.
 *
 * <p>users cache ↳ UserResponseDto
 *
 * <p>rides cache ↳ RideResponseDto
 *
 * <p>drivers cache ↳ DriverResponseDto
 *
 * <p>etc...
 *
 * <p>This avoids runtime casts, avoids deprecated APIs, and makes each cache strongly typed.
 *
 * <p>-------------------------------------------------------------------------- Future
 * considerations -------------------------------------------------------------------------- Once
 * the Jackson 3 ecosystem matures (and libraries such as JJWT officially support it), we may decide
 * to revisit this configuration and introduce a generic polymorphic serializer again if it provides
 * a meaningful benefit.
 *
 * <p>Until then, explicit serializers per cache provide a clean, predictable, and type-safe
 * solution.
 */
@Configuration
@EnableCaching
@ConditionalOnProperty(name = "spring.cache.type", havingValue = "redis", matchIfMissing = true)
@RequiredArgsConstructor
public class CacheConfig {

  /**
   * Cache names used throughout the application.
   *
   * <p>Keeping these as constants avoids accidental typos inside @Cacheable, @CacheEvict
   * and @CachePut annotations.
   */
  public static final String CACHE_USERS = "users";

  // public static final String CACHE_RIDES = "rides";

  private final CacheProperties cacheProperties;

  /**
   * Creates the application's Redis Cache Manager.
   *
   * <p>The cache manager is responsible only for Spring's caching abstraction.
   *
   * <p>It is completely independent from:
   *
   * <p>• RedisTemplate<String, Object> • StringRedisTemplate
   *
   * <p>Those beans are still used for direct Redis access (queues, rate limiting, distributed
   * locks, etc.).
   *
   * <p>This manager exists solely for @Cacheable, @CacheEvict and related annotations.
   */
  @Bean
  public RedisCacheManager cacheManager(RedisConnectionFactory factory) {

    return RedisCacheManager.builder(factory)
        .withInitialCacheConfigurations(
            Map.of(
                CACHE_USERS,
                cacheConfiguration(
                    UserResponseDto.class, Duration.ofSeconds(cacheProperties.getUsersTtlSeconds()))

                // CACHE_RIDES,
                // cacheConfiguration(
                //        RideResponseDto.class,
                //        Duration.ofSeconds(
                //              cacheProperties.getRidesTtlsSeconds()
                //        )
                // )
                ))
        .transactionAware()
        .build();
  }

  /**
   * Creates a cache configuration for a single DTO type.
   *
   * <p>Every cache gets:
   *
   * <p>• String keys • JSON values • A serializer that already knows the DTO type • Its own TTL
   *
   * <p>Because the serializer already knows the target class, Jackson can deserialize directly into
   * that type instead of producing a LinkedHashMap.
   *
   * <p>Example:
   *
   * <p>cacheConfiguration(UserResponseDto.class, 30 min)
   *
   * <p>results in:
   *
   * <p>Redis ↓ JSON ↓ UserResponseDto
   *
   * <p>instead of
   *
   * <p>Redis ↓ JSON ↓ LinkedHashMap
   */
  private <T> RedisCacheConfiguration cacheConfiguration(Class<T> type, Duration ttl) {

    JacksonJsonRedisSerializer<T> serializer = new JacksonJsonRedisSerializer<>(type);

    return RedisCacheConfiguration.defaultCacheConfig()
        .disableCachingNullValues()

        /*
         * Store Redis keys as plain UTF-8 strings.
         *
         * Example:
         *
         * users::1cf7f557-69a8-4d10-b45a-e0a996c39848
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
