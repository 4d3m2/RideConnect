package com.example.RideConnect;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.RideConnect.helper.AuthTestFactory;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.utility.MountableFile;

/** Start the HTTP application with no migration or operator rights. */
class RestrictedWebIT extends HttpFixture {
  @DynamicPropertySource
  static void provisionRoles(DynamicPropertyRegistry properties) throws Exception {
    Flyway.configure()
        .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
        .load()
        .migrate();
    postgres.copyFileToContainer(
        MountableFile.forHostPath("../scripts/admin/database-access.sql"), "/tmp/permissions.sql");
    var setup =
        postgres.execInContainer(
            "psql",
            "-X",
            "-U",
            postgres.getUsername(),
            "-d",
            postgres.getDatabaseName(),
            "-v",
            "web=ride_web",
            "-v",
            "operator=ride_operator",
            "-v",
            "ON_ERROR_STOP=1",
            "-c",
            "create role ride_web login password 'test-runtime-only'; create role ride_operator login",
            "-f",
            "/tmp/permissions.sql");
    assertThat(setup.getExitCode()).isZero();
    properties.add("spring.datasource.username", () -> "ride_web");
    properties.add("spring.datasource.password", () -> "test-runtime-only");
    properties.add("spring.flyway.enabled", () -> false);
  }

  @Test
  void ordinaryAccountFlowWithRestrictedPrivileges() throws Exception {
    assertThat(database.queryForObject("select current_user", String.class)).isEqualTo("ride_web");
    var dto = AuthTestFactory.aRegisterRequest();
    send(valid(post("auth/register", json.writeValueAsString(dto))), 200);
    var user = accounts.findByEmail(dto.email()).orElseThrow();
    user.activate();
    accounts.save(user);
    var input =
        json.createObjectNode().put("email", user.getEmail()).put("password", dto.password());
    var pair = cookies(send(valid(post("auth/login", input.toString())), 200), false);
    var rotated =
        cookies(
            send(valid(post("auth/refresh", "")).header("Cookie", String.join("; ", pair)), 200),
            false);
    String cookie = String.join("; ", rotated);
    send(request("users/me").header("Cookie", cookie), 200);
    send(request("users").header("Cookie", cookie), 403);
    assertThat(changeAccess(user, "GRANT", "a".repeat(64), "ride_operator")).isZero();
    send(request("users/me").header("Cookie", cookie), 401);
    assertThat(accounts.hasAdminGrant(user.getId())).isTrue();
    assertThat(changeAccess(user, "REVOKE", "", "ride_operator")).isZero();
  }
}
