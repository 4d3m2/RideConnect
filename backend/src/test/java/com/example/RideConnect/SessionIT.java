package com.example.RideConnect;

import static org.assertj.core.api.Assertions.*;
import static org.awaitility.Awaitility.await;

import com.example.RideConnect.api.exception.BadRequestException;
import com.example.RideConnect.api.exception.UnauthorizedException;
import com.example.RideConnect.application.dto.request.*;
import com.example.RideConnect.application.service.AuthResult;
import com.example.RideConnect.application.service.AuthService;
import com.example.RideConnect.domain.entity.User;
import com.example.RideConnect.helper.AuthTestFactory;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;

// No enclosing test transaction. Each service call commits before the JDBC observations.
class SessionIT extends PostgresFixture {
  @Autowired AuthService auth;
  @Autowired PasswordEncoder encoder;
  @Autowired TransactionTemplate transaction;
  User user;
  AuthResult original;
  static final String PASSWORD = "Synthetic!234";
  static final String NEW_PASSWORD = "Changed passphrase!234";

  @BeforeEach
  void login() {
    var account = AuthTestFactory.aLocalUser();
    account.setPassword(encoder.encode(PASSWORD));
    user = persist(account);
    original = login(PASSWORD);
  }

  AuthResult login(String password) {
    return auth.login(new LoginRequestDto(user.getEmail(), password));
  }

  String id(AuthResult pair) {
    return jwt.verifyAccessToken(pair.accessToken()).tokenId();
  }

  void active(int expected) {
    assertThat(
            database.queryForObject(
                "select count(*) from refresh_tokens where user_id=? and not revoked",
                Integer.class,
                user.getId()))
        .isEqualTo(expected);
  }

  void rejected(AuthResult pair) {
    assertThat(accounts.findSessionUser(user.getId(), id(pair))).isEmpty();
    assertThatThrownBy(() -> auth.refresh(pair.refreshToken()))
        .isInstanceOf(UnauthorizedException.class);
    active(0);
  }

  @Test
  void rotationKeepsTheOriginalDeadline() {
    var rotated = auth.refresh(original.refreshToken());
    assertThat(
            database.queryForObject(
                "select count(distinct expires_at) from refresh_tokens where user_id=?",
                Integer.class,
                user.getId()))
        .isOne();
    database.update(
        "update refresh_tokens set expires_at=localtimestamp - interval '1 second' where user_id=?",
        user.getId());
    rejected(rotated);
  }

  @Test
  void rotationAndReplayRevokeEvenAfterRejection() {
    var other = login(PASSWORD);
    var next = auth.refresh(original.refreshToken());
    active(2);
    assertThat(accounts.findSessionUser(user.getId(), id(next))).isPresent();
    rejected(original);
    rejected(next);
    rejected(other);
  }

  @Test
  void hashMismatchCommitsRevocation() {
    database.update(
        "update refresh_tokens set token_hash=? where user_id=?", "f".repeat(64), user.getId());
    assertThatThrownBy(() -> auth.refresh(original.refreshToken()))
        .isInstanceOf(UnauthorizedException.class);
    active(0);
  }

  @Test
  void logoutAfterConcurrentRotationEndsOnlyThatDevice() {
    var other = login(PASSWORD);
    var next = auth.refresh(original.refreshToken());
    auth.logout(user.getId(), id(original));
    active(1);
    assertThat(accounts.findSessionUser(user.getId(), id(next))).isEmpty();
    auth.logout(user.getId(), id(other));
    rejected(other);
  }

  @Test
  void suspendedSessionsCannotReturnOnReactivation() {
    login(PASSWORD);
    database.update("update users set status='SUSPENDED' where id=?", user.getId());
    assertThatThrownBy(() -> login(PASSWORD)).isInstanceOf(UnauthorizedException.class);
    database.update("update users set status='ACTIVE' where id=?", user.getId());
    active(0);
    rejected(original);
  }

  ResetPasswordRequestDto reset() {
    var token = UUID.randomUUID().toString();
    database.update(
        """
      insert into password_reset_tokens (id,created_at,expires_at,token_hash,used,user_id)
      values (?,localtimestamp,localtimestamp+interval '1 hour',?,false,?)
      """,
        UUID.randomUUID(),
        jwt.hashToken(token),
        user.getId());
    return new ResetPasswordRequestDto(token, NEW_PASSWORD);
  }

  @Test
  void passwordChangeInvalidatesAllSessionsAndOutstandingResets() {
    var pending = reset();
    login(PASSWORD);
    assertThatThrownBy(
            () ->
                auth.changePassword(
                    user.getId(),
                    id(original),
                    new ChangePasswordRequestDto("wrong", NEW_PASSWORD)))
        .isInstanceOf(BadRequestException.class);
    active(2);
    auth.changePassword(
        user.getId(), id(original), new ChangePasswordRequestDto(PASSWORD, NEW_PASSWORD));
    rejected(original);
    assertThatThrownBy(() -> auth.resetPassword(pending)).isInstanceOf(BadRequestException.class);
    assertThatThrownBy(() -> login(PASSWORD)).isInstanceOf(UnauthorizedException.class);
    login(NEW_PASSWORD);
  }

  @Test
  void concurrentResetRedemptionKeepsOnlyTheWinningPassword() throws Exception {
    var winner = reset();
    var loser = new ResetPasswordRequestDto(winner.token(), "Competing passphrase!567");
    try (var pool = Executors.newSingleThreadExecutor()) {
      var blocked =
          transaction.execute(
              status -> {
                auth.resetPassword(winner);
                // Keep the first redemption uncommitted until the second is waiting in PostgreSQL.
                var attempt = pool.submit(() -> auth.resetPassword(loser));
                awaitBlockedWriter();
                return attempt;
              });
      assertThatThrownBy(() -> blocked.get(10, TimeUnit.SECONDS))
          .isInstanceOf(ExecutionException.class)
          .hasCauseInstanceOf(BadRequestException.class);
    }
    var stored =
        database.queryForObject(
            "select password from users where id=?", String.class, user.getId());
    assertThat(encoder.matches(winner.newPassword(), stored)).isTrue();
    assertThat(encoder.matches(loser.newPassword(), stored)).isFalse();
    active(0);
  }

  @Test
  void resetReplayCommitsRevocation() {
    var request = reset();
    auth.resetPassword(request);
    rejected(original);
    login(NEW_PASSWORD);
    assertThatThrownBy(() -> auth.resetPassword(request)).isInstanceOf(BadRequestException.class);
    active(0);
  }

  AuthResult rotate() {
    try {
      return auth.refresh(original.refreshToken());
    } catch (UnauthorizedException denied) {
      return null;
    }
  }

  @Test
  void simultaneousRefreshCreatesExactlyOneSuccessor() throws Exception {
    try (var pool = Executors.newFixedThreadPool(2)) {
      var start = new CyclicBarrier(2);
      Callable<AuthResult> attempt =
          () -> {
            start.await(5, TimeUnit.SECONDS);
            return rotate();
          };
      var a = pool.submit(attempt);
      var b = pool.submit(attempt);
      assertThat(
              java.util.stream.Stream.of(a.get(10, TimeUnit.SECONDS), b.get(10, TimeUnit.SECONDS))
                  .filter(java.util.Objects::nonNull))
          .hasSize(1);
      assertThat(
              database.queryForObject(
                  "select count(*) from refresh_tokens where user_id=?",
                  Integer.class,
                  user.getId()))
          .isEqualTo(2);
      active(0);
    }
  }

  @Test
  void administratorRecoveryRequiresRevocation() throws Exception {
    assertThat(changeAccess(user, "GRANT")).isZero();
    var generic = auth.requestPasswordReset(user.getEmail());
    assertThat(
            database.queryForObject(
                "select count(*) from password_reset_tokens where user_id=?",
                Integer.class,
                user.getId()))
        .isZero();
    database.update(
        """
      insert into password_reset_tokens(id,created_at,expires_at,token_hash,used,user_id)
      values(gen_random_uuid(),localtimestamp,localtimestamp + interval '5 minutes',?,false,?)
      """,
        jwt.hashToken("synthetic-unusable"),
        user.getId());
    assertThatThrownBy(
            () ->
                auth.resetPassword(new ResetPasswordRequestDto("synthetic-unusable", NEW_PASSWORD)))
        .isInstanceOf(BadRequestException.class);
    login(PASSWORD);
    assertThat(changeAccess(user, "REVOKE")).isZero();
    assertThat(auth.requestPasswordReset(user.getEmail())).isEqualTo(generic);
    assertThat(
            database.queryForObject(
                "select count(*) from password_reset_tokens where user_id=? and not used",
                Integer.class,
                user.getId()))
        .isOne();
  }

  @ParameterizedTest
  @ValueSource(strings = {"GRANT", "REVOKE"})
  void operatorWaitsForIssuanceThenInvalidatesBoth(String action) throws Exception {
    if (action.equals("REVOKE")) {
      assertThat(changeAccess(user, "GRANT")).isZero();
      original = login(PASSWORD);
    }
    try (var pool = Executors.newSingleThreadExecutor()) {
      var pending =
          transaction.execute(
              status -> {
                login(PASSWORD);
                auth.refresh(original.refreshToken());
                var result = pool.submit(() -> changeAccess(user, action));
                awaitBlockedWriter();
                return result;
              });
      assertThat(pending.get(10, TimeUnit.SECONDS)).isZero();
      active(0);
      rejected(original);
    }
  }

  @Test
  void blockedRefreshSeesCommittedPasswordChange() throws Exception {
    try (var pool = Executors.newSingleThreadExecutor()) {
      var blocked =
          transaction.execute(
              status -> {
                auth.changePassword(
                    user.getId(),
                    id(original),
                    new ChangePasswordRequestDto(PASSWORD, NEW_PASSWORD));
                var attempt = pool.submit(this::rotate);
                awaitBlockedWriter();
                return attempt;
              });
      assertThat(blocked.get(10, TimeUnit.SECONDS)).isNull();
      active(0);
    }
  }

  @Test
  void providerLoginRechecksStatusAndSubject() {
    var fixture = AuthTestFactory.anOAuth2User();
    fixture.setBirthDate(java.time.LocalDate.of(2000, 1, 1));
    var google = persist(fixture);
    assertThatThrownBy(
            () -> auth.loginWithProvider(google.getId(), google.getAuthProvider(), "other"))
        .isInstanceOf(UnauthorizedException.class);
    var pair =
        auth.loginWithProvider(google.getId(), google.getAuthProvider(), google.getProviderId());
    assertThat(accounts.findSessionUser(google.getId(), id(pair))).isPresent();
    database.update("update users set status='SUSPENDED' where id=?", google.getId());
    assertThatThrownBy(
            () ->
                auth.loginWithProvider(
                    google.getId(), google.getAuthProvider(), google.getProviderId()))
        .isInstanceOf(UnauthorizedException.class);
    assertThat(accounts.findSessionUser(google.getId(), id(pair))).isEmpty();
  }

  private void awaitBlockedWriter() {
    int blocker = database.queryForObject("select pg_backend_pid()", Integer.class);
    await()
        .atMost(Duration.ofSeconds(4))
        .until(
            () ->
                Boolean.TRUE.equals(
                    database.queryForObject(
                        """
      select exists(select from pg_stat_activity where wait_event_type='Lock' and ?=any(pg_blocking_pids(pid)))
      """,
                        Boolean.class,
                        blocker)));
  }

  @Test
  void rollbackLeavesOriginalUsable() {
    transaction.executeWithoutResult(
        tx -> {
          auth.refresh(original.refreshToken());
          tx.setRollbackOnly();
        });
    active(1);
    auth.refresh(original.refreshToken());
    active(1);
  }
}
