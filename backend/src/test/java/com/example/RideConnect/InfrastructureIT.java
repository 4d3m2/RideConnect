package com.example.RideConnect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.example.RideConnect.application.dto.request.UpdateUserRequestDto;
import com.example.RideConnect.application.service.UserService;
import com.example.RideConnect.helper.UserTestFactory;
import java.time.Duration;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(
    locations = "classpath:application-test.properties",
    properties = {
      "spring.datasource.driver-class-name=org.postgresql.Driver",
      "spring.jpa.hibernate.ddl-auto=validate",
      "spring.flyway.enabled=true",
      "spring.flyway.baseline-on-migrate=false",
      "spring.cache.type=redis"
    })
class InfrastructureIT {
  @Container
  static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine");

  @Container
  static final GenericContainer<?> redis =
      new GenericContainer<>("redis:7-alpine")
          .withCommand("redis-server", "--requirepass", "synthetic")
          .withExposedPorts(6379);

  @DynamicPropertySource
  static void connections(DynamicPropertyRegistry properties) {
    properties.add("spring.datasource.url", postgres::getJdbcUrl);
    properties.add("spring.datasource.username", postgres::getUsername);
    properties.add("spring.datasource.password", postgres::getPassword);
    properties.add("spring.data.redis.host", redis::getHost);
    properties.add("spring.data.redis.port", redis::getFirstMappedPort);
  }

  @Test
  void migratesEmptyDatabaseBeforeHibernateValidation(@Autowired Flyway flyway) {
    flyway.validate();
    assertThat(flyway.info().applied())
        .extracting(m -> m.getScript())
        .contains("V1__initial_schema.sql");
    assertThat(flyway.info().pending()).isEmpty();
  }

  @Test
  void readsCachedUserAndEvictsAfterUpdate(
      @Autowired UserService users,
      @Autowired JdbcTemplate database,
      @Autowired StringRedisTemplate cache) {
    var id = users.create(UserTestFactory.aCreatePassengerRequest()).id();
    String key = "users::" + id;
    assertThat(cache.hasKey(key)).isFalse();
    var first = users.findOne(id);
    // Lettuce can complete cache writes and evictions asynchronously after commit.
    await()
        .atMost(Duration.ofSeconds(5))
        .untilAsserted(() -> assertThat(cache.getExpire(key)).isPositive());

    // Change the row behind the cache so a database read would return a different name.
    assertThat(database.update("update users set name = ? where id = ?", "Uncached", id)).isOne();
    assertThat(users.findOne(id)).isEqualTo(first);

    users.update(id, UpdateUserRequestDto.builder().name("Updated").build());
    await()
        .atMost(Duration.ofSeconds(5))
        .untilAsserted(() -> assertThat(cache.hasKey(key)).isFalse());
    assertThat(users.findOne(id).name()).isEqualTo("Updated");
  }
}
