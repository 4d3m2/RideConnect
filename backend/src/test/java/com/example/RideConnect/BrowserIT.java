package com.example.RideConnect;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.RideConnect.helper.AuthTestFactory;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import tools.jackson.databind.ObjectMapper;

@TestPropertySource(
    properties = {"app.browser-origin=https://app.example.invalid", "app.cookie.secure=true"})
class SecureBrowserIT extends BrowserIT {}

abstract class HttpFixture extends PostgresFixture {
  @Value("${local.server.port}")
  int port;

  @Value("${app.browser-origin}")
  String origin;

  @Value("${app.cookie.secure}")
  boolean secure;

  @Autowired PasswordEncoder passwords;
  @Autowired ObjectMapper json;

  HttpRequest.Builder request(String path) {
    return HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1/" + path))
        .timeout(Duration.ofSeconds(10))
        .header("Content-Type", "application/json");
  }

  HttpResponse<Void> send(HttpRequest.Builder request, int expected) throws Exception {
    try (var client = HttpClient.newHttpClient()) {
      var response = client.send(request.build(), HttpResponse.BodyHandlers.discarding());
      assertThat(response.statusCode()).isEqualTo(expected);
      return response;
    }
  }

  HttpRequest.Builder post(String path, String body) {
    return request(path).POST(HttpRequest.BodyPublishers.ofString(body));
  }

  HttpRequest.Builder valid(HttpRequest.Builder builder) {
    return builder.header("Origin", origin).header("X-RideConnect", "1");
  }

  List<String> cookies(HttpResponse<Void> response, boolean cleared) {
    var values = response.headers().allValues("Set-Cookie");
    assertThat(values).hasSize(2);
    for (var cookie : values) {
      var refresh = cookie.startsWith("refreshToken=");
      var path = refresh ? "/api/v1/auth/refresh" : "/";
      int age = cleared ? 0 : refresh ? 604800 : 900;
      assertThat(cookie.contains("Path=" + path + ";")).isTrue();
      assertThat(cookie.contains("Max-Age=" + age + ";")).isTrue();
      assertThat(
              cookie.contains("HttpOnly")
                  && cookie.contains("SameSite=Strict")
                  && cookie.contains("Expires="))
          .isTrue();
      assertThat(cookie.contains("Secure")).isEqualTo(secure);
      assertThat(cookie.contains("Domain=")).isFalse();
      if (cleared) assertThat(cookie.contains("=;")).isTrue();
    }
    return values.stream().map(c -> c.split(";")[0]).toList();
  }
}

class BrowserIT extends HttpFixture {
  @Test
  void preflightOnlyAllowsConfiguredOriginAndHeaders() throws Exception {
    for (String from : List.of(origin, "https://other.example.invalid")) {
      var response =
          send(
              request("auth/login")
                  .method("OPTIONS", HttpRequest.BodyPublishers.noBody())
                  .header("Origin", from)
                  .header("Access-Control-Request-Method", "POST")
                  .header("Access-Control-Request-Headers", "X-RideConnect,Content-Type"),
              from.equals(origin) ? 200 : 403);
      if (from.equals(origin)) {
        assertThat(response.headers().firstValue("Access-Control-Allow-Origin")).contains(origin);
        assertThat(response.headers().firstValue("Access-Control-Allow-Credentials"))
            .contains("true");
      } else assertThat(response.headers().firstValue("Access-Control-Allow-Origin")).isEmpty();
    }
  }

  @Test
  void deniedFormsAndCookieWritesLeaveStateIntact() throws Exception {
    var fixture = AuthTestFactory.aLocalUser();
    fixture.setPassword(passwords.encode("Synthetic!123"));
    var user = persist(fixture);
    var credentials =
        json.createObjectNode()
            .put("email", user.getEmail())
            .put("password", "Synthetic!123")
            .toString();
    var registration = AuthTestFactory.aRegisterRequest();
    var body = json.writeValueAsString(registration);
    send(post("auth/register", body).header("Origin", origin), 403);
    send(
        post("auth/register", body)
            .header("Origin", "https://other.example.invalid")
            .header("X-RideConnect", "1"),
        403);
    assertThat(accounts.findByEmail(registration.email())).isEmpty();
    send(post("auth/login", credentials).header("X-RideConnect", "1"), 403);
    send(post("auth/login", credentials).header("Origin", origin), 403);
    assertThat(
            database.queryForObject(
                "select count(*) from refresh_tokens where user_id=?", Integer.class, user.getId()))
        .isZero();
    var pair = cookies(send(valid(post("auth/login", credentials)), 200), false);
    String both = String.join("; ", pair);
    send(post("auth/refresh", "").header("Cookie", both).header("Origin", origin), 403);
    send(
        post("auth/logout", "")
            .header("Cookie", both)
            .header("Origin", "null")
            .header("X-RideConnect", "1"),
        403);
    send(
        request("users/" + user.getId()).DELETE().header("Cookie", both).header("Origin", origin),
        403);
    send(request("users/me").header("Cookie", both), 200);
    var rotated = cookies(send(valid(post("auth/refresh", "")).header("Cookie", both), 200), false);
    cookies(
        send(
            valid(post("auth/logout", ""))
                .header(
                    "Cookie",
                    rotated.stream()
                        .filter(v -> v.startsWith("accessToken="))
                        .findFirst()
                        .orElseThrow()),
            200),
        true);
    cookies(
        send(valid(post("auth/refresh", "")).header("Cookie", String.join("; ", rotated)), 401),
        true);
  }
}
