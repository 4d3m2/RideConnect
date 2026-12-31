package com.example.RideConnect;

import static org.assertj.core.api.Assertions.*;
import static org.awaitility.Awaitility.await;
import static org.mockito.Mockito.*;

import com.example.RideConnect.api.exception.BadRequestException;
import com.example.RideConnect.application.dto.request.RegisterRequestDto;
import com.example.RideConnect.application.dto.request.ResetPasswordRequestDto;
import com.example.RideConnect.application.service.AuthService;
import com.example.RideConnect.helper.AuthTestFactory;
import com.example.RideConnect.infrastructure.email.EmailService;
import com.example.RideConnect.infrastructure.queue.*;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.transaction.support.TransactionTemplate;

@ExtendWith(OutputCaptureExtension.class)
class MailOutboxIT extends PostgresFixture {
  @Autowired AuthService auth;
  @Autowired TransactionTemplate transaction;
  @Autowired MailOutbox outbox;
  private final EmailService sender = mock(EmailService.class);
  private final ArgumentCaptor<String> proof = ArgumentCaptor.forClass(String.class);

  @BeforeEach
  void isolate() {
    database.execute("truncate users cascade");
  }

  void tick() {
    new EmailQueueWorker(outbox, sender).processNext();
  }

  void advance() {
    database.update("update mail_outbox set available_at=now()");
  }

  @Test
  void duplicateDetectedOnlyAtDatabaseCommit() throws Exception {
    // Exercise a genuine commit failure separately from Hibernate's pre-commit flush.
    database.execute(
        "alter table users drop constraint idx_user_email, add constraint idx_user_email unique(email) deferrable initially deferred");
    try {
      concurrentDuplicateReturnsGenericResponseAndRollsBackLosingMail("email");
    } finally {
      database.execute(
          "alter table users drop constraint idx_user_email, add constraint idx_user_email unique(email)");
    }
  }

  @ParameterizedTest
  @ValueSource(strings = {"email", "cin"})
  void concurrentDuplicateReturnsGenericResponseAndRollsBackLosingMail(String field)
      throws Exception {
    var first = AuthTestFactory.aRegisterRequest();
    var second =
        new RegisterRequestDto(
            first.name(),
            first.lastname(),
            first.birthDate(),
            first.sex(),
            field.equals("cin") ? first.cin() : "87654321",
            first.address(),
            field.equals("email") ? first.email() : "second@example.invalid",
            first.phone(),
            first.password(),
            first.photo());

    try (var pool = Executors.newSingleThreadExecutor()) {
      var loser =
          transaction.execute(
              status -> {
                auth.register(first);
                // Flush the winner but keep it invisible to the second request's prechecks.
                assertThat(accounts.findByEmail(first.email())).isPresent();
                int pid = database.queryForObject("select pg_backend_pid()", Integer.class);
                var pending = pool.submit(() -> auth.register(second));
                await()
                    .atMost(5, TimeUnit.SECONDS)
                    .until(
                        () ->
                            Boolean.TRUE.equals(
                                database.queryForObject(
                                    "select exists(select from pg_stat_activity where ? = any(pg_blocking_pids(pid)))",
                                    Boolean.class,
                                    pid)));
                return pending;
              });
      assertThat(loser.get(5, TimeUnit.SECONDS)).isEqualTo(auth.register(first));
    }
    assertThat(database.queryForObject("select count(*) from users", Integer.class)).isOne();
    assertThat(database.queryForObject("select user_id from mail_outbox", java.util.UUID.class))
        .isEqualTo(accounts.findByEmail(first.email()).orElseThrow().getId());
  }

  @Test
  void unrelatedUniqueViolationStillFailsAndRollsBackRegistration() {
    database.execute("create unique index test_unique_phone on users(phone)");
    try {
      persist(AuthTestFactory.aLocalUser());
      assertThatThrownBy(() -> auth.register(AuthTestFactory.aRegisterRequest()))
          .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
      assertThat(database.queryForObject("select count(*) from mail_outbox", Integer.class))
          .isZero();
    } finally {
      database.execute("drop index test_unique_phone");
    }
  }

  @Test
  void rollbackAndLostWorkerThenSingleUse(CapturedOutput logs) {
    var request = AuthTestFactory.aRegisterRequest();
    transaction.executeWithoutResult(
        tx -> {
          auth.register(request);
          assertThat(outbox.claim()).isEmpty();
          tx.setRollbackOnly();
        });
    tick();
    verifyNoInteractions(sender);
    assertThat(accounts.findByEmail(request.email())).isEmpty();
    auth.register(request);
    var abandoned = outbox.claim().orElseThrow();
    tick();
    verifyNoInteractions(sender);
    advance();
    tick();
    verify(sender)
        .sendVerificationEmail(
            eq(request.email()), eq(abandoned.account()), any(), proof.capture());
    String verification = proof.getValue();
    auth.verifyEmail(verification);
    assertThatThrownBy(() -> auth.verifyEmail(verification))
        .isInstanceOf(BadRequestException.class);
    auth.requestPasswordReset(request.email());
    tick();
    verify(sender).sendPasswordResetEmail(eq(request.email()), any(), proof.capture());
    String token = proof.getValue();
    var reset = new ResetPasswordRequestDto(token, "Synthetic!567");
    auth.resetPassword(reset);
    assertThatThrownBy(() -> auth.resetPassword(reset)).isInstanceOf(BadRequestException.class);
    assertThat(logs.getAll().contains(verification) || logs.getAll().contains(token)).isFalse();
    assertThat(database.queryForObject("select count(*) from mail_outbox", Integer.class)).isZero();
  }

  @Test
  void deadLetterAndExplicitReplayDoNotRenewTokens(CapturedOutput logs) {
    var account = persist(AuthTestFactory.aLocalUser());
    auth.requestPasswordReset(account.getEmail());
    doAnswer(
            invocation -> {
              throw new IllegalStateException("provider echoed " + invocation.getArgument(2));
            })
        .when(sender)
        .sendPasswordResetEmail(any(), any(), any());
    tick();
    tick();
    verify(sender, times(1)).sendPasswordResetEmail(any(), any(), any());
    for (int i = 0; i < 4; i++) {
      advance();
      tick();
    }
    verify(sender, times(4)).sendPasswordResetEmail(any(), any(), proof.capture());
    assertThat(proof.getAllValues().stream().distinct().count()).isOne();
    var token = proof.getValue();
    assertThat(logs.getAll().contains(token)).isFalse();
    var job =
        database.queryForObject(
            "select row_to_json(m)::text from mail_outbox m where dead and attempts=4",
            String.class);
    assertThat(job.contains(token) || job.contains(account.getEmail())).isFalse();
    reset(sender);
    replay();
    tick();
    verify(sender).sendPasswordResetEmail(any(), any(), proof.capture());
    assertThat(token.equals(proof.getValue())).isTrue();
    database.update(
        "update password_reset_tokens set expires_at=localtimestamp - interval '1 day'");
    assertThatThrownBy(
            () -> auth.resetPassword(new ResetPasswordRequestDto(token, "Synthetic!987")))
        .isInstanceOf(BadRequestException.class);
  }

  void replay() {
    assertThat(
            database.update(
                """
       update mail_outbox set attempts=0,dead=false,available_at=now(),lease=null
       where dead and expires_at>now()
       """))
        .isOne();
  }

  @Test
  void staleAndExpiredJobsAreDiscarded() {
    var user = persist(AuthTestFactory.aLocalUser());
    auth.requestPasswordReset(user.getEmail());
    database.update("update mail_outbox set dead=true");
    database.update("update password_reset_tokens set used=true");
    replay();
    tick();
    auth.requestPasswordReset(user.getEmail());
    database.update("update mail_outbox set expires_at=now(),dead=true");
    tick();
    verifyNoInteractions(sender);
    assertThat(database.queryForObject("select count(*) from mail_outbox", Integer.class)).isZero();
  }

  @Test
  void committedJobSurvivesBackendReconnect(
      @org.springframework.beans.factory.annotation.Value("${app.mail-key}") String key) {
    var signup = AuthTestFactory.aRegisterRequest();
    auth.register(signup);
    var connection =
        new org.springframework.jdbc.datasource.DriverManagerDataSource(
            postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
    var restarted =
        new MailOutbox(
            new org.springframework.jdbc.core.JdbcTemplate(connection),
            new EmailQueueProperties(),
            jwt,
            key);
    new EmailQueueWorker(restarted, sender).processNext();
    verify(sender).sendVerificationEmail(eq(signup.email()), any(), any(), proof.capture());
    database.update("update users set verification_token_expiry=localtimestamp-interval '1 day'");
    assertThatThrownBy(() -> auth.verifyEmail(proof.getValue()))
        .isInstanceOf(BadRequestException.class);
    assertThat(accounts.findByEmail(signup.email()).orElseThrow().isVerified()).isFalse();
  }
}
