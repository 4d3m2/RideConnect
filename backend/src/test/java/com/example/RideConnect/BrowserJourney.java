package com.example.RideConnect;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.RideConnect.helper.AuthTestFactory;
import java.io.File;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;

// Explicit Failsafe selection from scripts/ci/browser.sh. No request data reaches the process.
@TestPropertySource(properties = {"app.browser-origin=http://127.0.0.1:3310"})
class BrowserJourney extends PostgresFixture {
  @Test
  void realBrowser(@Value("${local.server.port}") int port, @Autowired PasswordEncoder passwords)
      throws Exception {
    var fixture = AuthTestFactory.aLocalUser();
    fixture.setId(null);
    fixture.setEmail("browser@example.invalid");
    fixture.setName("<b>Sample</b>");
    fixture.setPhoto("javascript:invalid");
    fixture.setProfileComplete(true);
    fixture.setPassword(passwords.encode("Synthetic!234"));
    var account = accounts.save(fixture);
    var recovery = persist(AuthTestFactory.aLocalUser());
    database.update(
        """
        insert into password_reset_tokens(id,created_at,expires_at,token_hash,used,user_id)
        values(gen_random_uuid(),localtimestamp,localtimestamp + interval '10 minutes',?,false,?)
        """,
        jwt.hashToken("synthetic-recovery"),
        recovery.getId());
    var runner =
        new ProcessBuilder("npm", "run", "test:e2e")
            .directory(new File(System.getenv("BROWSER_PROJECT")))
            .redirectErrorStream(true);
    runner.environment().put("NEXT_PUBLIC_API_URL", "http://127.0.0.1:" + port);
    runner.environment().put("NEXT_PUBLIC_GOOGLE_ENABLED", "false");
    runner.environment().put("NEXT_TELEMETRY_DISABLED", "1");
    var process = runner.start();
    var logs =
        Thread.startVirtualThread(() -> process.inputReader().lines().forEach(System.out::println));
    try {
      assertThat(process.waitFor(5, TimeUnit.MINUTES)).isTrue();
      logs.join(5000);
      assertThat(process.exitValue()).isZero();
    } finally {
      process.descendants().forEach(ProcessHandle::destroy);
      process.destroy();
    }
    assertThat(
            passwords.matches(
                "updated synthetic passphrase",
                accounts.findById(recovery.getId()).orElseThrow().getPassword()))
        .isTrue();
    assertThat(database.queryForObject("select count(*) from mail_outbox", Integer.class)).isOne();
    assertThat(
            database.queryForObject(
                "select count(*) from refresh_tokens where user_id=?",
                Integer.class,
                account.getId()))
        .isEqualTo(2);
    assertThat(
            database.queryForObject(
                "select count(*) from refresh_tokens where not revoked", Integer.class))
        .isZero();
  }
}
