package com.example.RideConnect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.example.RideConnect.helper.AuthTestFactory;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = {"app.trusted-proxy=127.0.0.1", "spring.data.redis.timeout=500ms"})
class RateLimitIT extends HttpFixture {
  @Test
  void windowsAreIndependentAndExpire() throws Exception {
    String ip = "192.0.2.14";
    for (String endpoint : List.of("login", "register", "request-reset", "reset-password")) {
      int limit =
          switch (endpoint) {
            case "login" -> 5;
            case "register" -> 12;
            default -> 10;
          };
      for (int i = 0; i < limit; i++)
        send(valid(post("auth/" + endpoint, "{}")).header("X-Forwarded-For", ip), 400);
      var denied = send(valid(post("auth/" + endpoint, "{}")).header("X-Forwarded-For", ip), 429);
      assertThat(Integer.parseInt(denied.headers().firstValue("Retry-After").orElseThrow()))
          .isPositive();
      send(valid(post("auth/" + endpoint, "{}")).header("X-Forwarded-For", "192.0.2.12"), 400);
      var keys =
          cache.keys(
              "rideconnect:rate:"
                  + switch (endpoint) {
                    case "request-reset" -> "requestPasswordReset";
                    case "reset-password" -> "resetPassword";
                    default -> endpoint;
                  }
                  + ":*");
      assertThat(keys).isNotEmpty();
      for (String key : keys) cache.expire(key, Duration.ofMillis(50));
      await().until(() -> keys.stream().noneMatch(cache::hasKey));
      send(valid(post("auth/" + endpoint, "{}")).header("X-Forwarded-For", ip), 400);
    }
    for (int i = 0; i < 4; i++) {
      var email = i == 3 ? "TEST@example.invalid" : "test@example.invalid";
      send(
          valid(post("auth/request-reset", json.createObjectNode().put("email", email).toString()))
              .header("X-Forwarded-For", "192.0.2.20"),
          i == 3 ? 429 : 200);
    }
    assertThat(cache.keys("rideconnect:rate:*"))
        .noneMatch(k -> k.contains("@") || k.contains("192.0."));
  }

  @Test
  void distributedLoginAndPasswordChangesHaveIndependentAccountLimits() throws Exception {
    var fixture = AuthTestFactory.aLocalUser();
    String password = "synthetic user phrase";
    fixture.setPassword(passwords.encode(password));
    var user = persist(fixture);
    var credentials =
        json.createObjectNode().put("email", user.getEmail()).put("password", password);
    var login =
        send(
            valid(post("auth/login", credentials.toString()))
                .header("X-Forwarded-For", "192.0.2.100"),
            200);
    var cookie = String.join("; ", cookies(login, false));
    for (int i = 1; i <= 10; i++) {
      credentials.put("email", user.getEmail().toUpperCase(java.util.Locale.ROOT));
      send(
          valid(post("auth/login", credentials.toString()))
              .header("X-Forwarded-For", "192.0.2." + i),
          i == 10 ? 429 : 401);
    }
    var change = json.createObjectNode().put("newPassword", "different sample phrase");
    for (int i = 1; i <= 6; i++) {
      change.put("currentPassword", i == 6 ? password : "incorrect");
      send(
          valid(post("auth/change-password", change.toString())).header("Cookie", cookie),
          i == 6 ? 429 : 400);
    }
    assertThat(accounts.findById(user.getId()).orElseThrow().getPassword())
        .isEqualTo(user.getPassword());
    send(request("users/me").header("Cookie", cookie), 200);
  }

  @Test
  void redisInterruptionFailsClosedAndResumes() throws Exception {
    var dto = AuthTestFactory.aRegisterRequest();
    var registration = json.writeValueAsString(dto);
    try {
      scripts("-eval", "-evalsha");
      for (String path : List.of("login", "register", "request-reset", "reset-password")) {
        send(
            valid(post("auth/" + path, registration)).header("X-Forwarded-For", "192.0.2.85"), 503);
      }
      assertThat(accounts.findByEmail(dto.email())).isEmpty();
    } finally {
      scripts("+eval", "+evalsha");
    }
    send(valid(post("auth/register", registration)).header("X-Forwarded-For", "192.0.2.85"), 200);
    assertThat(accounts.findByEmail(dto.email())).isPresent();
  }

  private void scripts(String eval, String sha) throws Exception {
    var result =
        redis.execInContainer(
            "redis-cli",
            "--no-auth-warning",
            "-a",
            "synthetic",
            "ACL",
            "SETUSER",
            "default",
            eval,
            sha);
    assertThat(result.getStdout().strip()).isEqualTo("OK");
  }
}
