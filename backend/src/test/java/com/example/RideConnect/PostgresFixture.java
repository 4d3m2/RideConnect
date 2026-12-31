package com.example.RideConnect;

import com.example.RideConnect.application.port.UserRepository;
import com.example.RideConnect.domain.entity.User;
import com.example.RideConnect.infrastructure.security.jwt.JwtService;
import java.util.UUID;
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
import org.testcontainers.utility.MountableFile;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@TestPropertySource(
    locations = "classpath:application-test.properties",
    properties = {
      "server.address=127.0.0.1",
      "spring.datasource.driver-class-name=org.postgresql.Driver",
      "spring.datasource.username=test",
      "spring.datasource.password=synthetic",
      "spring.jpa.hibernate.ddl-auto=validate",
      "spring.flyway.enabled=true",
      "spring.flyway.baseline-on-migrate=false",
      "spring.cache.type=redis"
    })
@org.springframework.test.annotation.DirtiesContext
abstract class PostgresFixture {
  @Container
  static final PostgreSQLContainer postgres =
      new PostgreSQLContainer("postgres:16-alpine").withUsername("test").withPassword("synthetic");

  @Container
  static final GenericContainer<?> redis =
      new GenericContainer<>("redis:7-alpine")
          .withCommand("redis-server", "--requirepass", "synthetic")
          .withExposedPorts(6379);

  @DynamicPropertySource
  static void connections(DynamicPropertyRegistry properties) {
    properties.add("spring.datasource.url", postgres::getJdbcUrl);
    properties.add("spring.data.redis.host", redis::getHost);
    properties.add("spring.data.redis.port", redis::getFirstMappedPort);
  }

  @Autowired UserRepository accounts;
  @Autowired JwtService jwt;
  @Autowired StringRedisTemplate cache;
  @Autowired JdbcTemplate database;

  User persist(User user) {
    user.setId(null);
    user.setEmail(UUID.randomUUID() + "@example.invalid");
    user.setCin(UUID.randomUUID().toString().substring(0, 8));
    user.setProfileComplete(true);
    return accounts.save(user);
  }

  int changeAccess(User user, String confirmation) throws Exception {
    return changeAccess(
        user, confirmation, jwt.hashToken(user.getId().toString()), postgres.getUsername());
  }

  int changeAccess(User user, String confirmation, String fingerprint, String operator)
      throws Exception {
    postgres.copyFileToContainer(
        MountableFile.forHostPath("../scripts/admin/admin-access.sql"), "/tmp/grant.sql");
    return postgres
        .execInContainer(
            "sh",
            "-c",
            """
        printf '%s\n' "$1" "$2" "$3" | psql -X -U "$4" -d "$POSTGRES_DB" -f /tmp/grant.sql
        """,
            "grant",
            user.getId().toString(),
            confirmation,
            fingerprint,
            operator)
        .getExitCode();
  }
}
