package com.example.RideConnect;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.RideConnect.application.port.UserRepository;
import com.example.RideConnect.domain.enums.AuthProvider;
import com.example.RideConnect.domain.enums.Role;
import com.example.RideConnect.helper.AuthTestFactory;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.CookieManager;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.web.util.UriComponentsBuilder;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@TestPropertySource(
    locations = "classpath:application-test.properties",
    properties = "server.address=127.0.0.1")
class GoogleLoginIT {
  private static HttpServer provider;
  private static volatile String subject = "sample";
  @Autowired UserRepository accounts;

  @DynamicPropertySource
  static void localProvider(DynamicPropertyRegistry settings) throws IOException {
    provider = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    respond(
        "/token",
        """
        {"access_token":"synthetic","token_type":"Bearer","expires_in":3600}
        """);
    respond(
        "/user",
        """
        {"sub":"%s","email":"%s@example.invalid","email_verified":%b,
         "given_name":"Sample","family_name":"Passenger"}
        """);
    provider.start();
    String base = "http://127.0.0.1:" + provider.getAddress().getPort();
    String prefix = "spring.security.oauth2.client.provider.google.";
    settings.add(prefix + "authorization-uri", () -> base + "/authorize");
    settings.add(prefix + "token-uri", () -> base + "/token");
    settings.add(prefix + "user-info-uri", () -> base + "/user");
  }

  private static void respond(String path, String json) {
    provider.createContext(
        path,
        exchange -> {
          try (exchange) {
            String id = "sample".equals(subject) ? "123456789012345678901" : subject;
            String reply = json.formatted(id, subject, !"unverified".equals(subject));
            byte[] body = reply.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
          }
        });
  }

  @AfterAll
  static void stopProvider() {
    if (provider != null) provider.stop(0);
  }

  @Test
  void callbackSetsCookiesAndRedirectsToFrontend(@Value("${local.server.port}") int port)
      throws Exception {
    String base = "http://127.0.0.1:" + port;
    try (var browser = HttpClient.newBuilder().cookieHandler(new CookieManager()).build()) {
      var start = get(browser, base + "/oauth2/authorize/google");
      assertThat(start.statusCode()).isEqualTo(302);
      String location = start.headers().firstValue("Location").orElseThrow();
      assertThat(location)
          .startsWith("http://127.0.0.1:" + provider.getAddress().getPort() + "/authorize?");
      String state =
          UriComponentsBuilder.fromUriString(location).build().getQueryParams().getFirst("state");
      assertThat(state).isNotBlank();

      var callback = get(browser, base + "/login/oauth2/code/google?code=synthetic&state=" + state);
      assertThat(callback.statusCode()).isEqualTo(302);
      assertThat(callback.headers().firstValue("Location"))
          .contains("https://example.invalid/oauth2/callback?oauth2=success");
      var account = accounts.findByEmail("sample@example.invalid").orElseThrow();
      assertThat(account.getRoles()).containsExactly(Role.ROLE_PASSENGER);
      var cookies = callback.headers().allValues("Set-Cookie");
      for (String name : new String[] {"accessToken", "refreshToken"}) {
        assertThat(
                cookies.stream().anyMatch(c -> c.startsWith(name + "=") && c.contains("HttpOnly")))
            .isTrue();
      }
    }
  }

  private HttpResponse<Void> get(HttpClient browser, String url) throws Exception {
    var request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10)).build();
    return browser.send(request, HttpResponse.BodyHandlers.discarding());
  }

  @Test
  void unverifiedProviderEmailCannotIssueCookies(@Value("${local.server.port}") int port)
      throws Exception {
    assertDenied(port, "unverified", "oauth2_failed");
    assertThat(accounts.findByEmail("unverified@example.invalid")).isEmpty();
  }

  @Test
  void conflictingEmailCannotLinkOrRevealLocalProvider(@Value("${local.server.port}") int port)
      throws Exception {
    var local = AuthTestFactory.aLocalUser();
    local.setId(null);
    local.setEmail("conflict@example.invalid");
    var id = accounts.save(local).getId();
    assertDenied(port, "conflict", "email_conflict");
    var unchanged = accounts.findByEmail(local.getEmail()).orElseThrow();
    assertThat(unchanged.getId()).isEqualTo(id);
    assertThat(unchanged.getAuthProvider()).isEqualTo(AuthProvider.LOCAL);
    assertThat(unchanged.getProviderId()).isNull();
    assertThat(accounts.findByAuthProviderAndProviderId(AuthProvider.GOOGLE, "conflict")).isEmpty();
  }

  private void assertDenied(int port, String identity, String error) throws Exception {
    String base = "http://127.0.0.1:" + port;
    subject = identity;
    try (var browser = HttpClient.newBuilder().cookieHandler(new CookieManager()).build()) {
      var start = get(browser, base + "/oauth2/authorize/google");
      var location = start.headers().firstValue("Location").orElseThrow();
      var state =
          UriComponentsBuilder.fromUriString(location).build().getQueryParams().getFirst("state");
      var response = get(browser, base + "/login/oauth2/code/google?code=synthetic&state=" + state);
      assertThat(response.headers().firstValue("Location"))
          .contains("https://example.invalid/oauth2/callback?error=" + error);
      assertThat(response.headers().allValues("Set-Cookie"))
          .noneMatch(c -> c.startsWith("accessToken=") || c.startsWith("refreshToken="));
    } finally {
      subject = "sample";
    }
  }
}
