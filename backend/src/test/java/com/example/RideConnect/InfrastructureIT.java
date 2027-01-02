package com.example.RideConnect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

import com.example.RideConnect.account.rides.RideAccounts;
import com.example.RideConnect.account.rides.RideAccounts.DriverEligibility;
import com.example.RideConnect.application.port.RefreshTokenRepository;
import com.example.RideConnect.domain.entity.RefreshToken;
import com.example.RideConnect.domain.entity.User;
import com.example.RideConnect.domain.enums.Role;
import com.example.RideConnect.helper.AuthTestFactory;
import com.example.RideConnect.helper.UserTestFactory;
import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

class InfrastructureIT extends PostgresFixture {
  private static TestTls tls;

  @org.springframework.test.context.DynamicPropertySource
  static void certificateSettings(
      org.springframework.test.context.DynamicPropertyRegistry properties) throws Exception {
    tls = new TestTls();
    tls.configure(properties);
  }

  private User enrolled;

  @Override
  int changeAccess(User user, String action) throws Exception {
    int status = changeAccess(user, action, tls.fingerprint(), postgres.getUsername());
    if (status == 0) enrolled = action.equals("GRANT") ? user : null;
    return status;
  }

  @org.junit.jupiter.api.AfterEach
  void retireTestCertificate() throws Exception {
    if (enrolled != null) assertThat(changeAccess(enrolled, "REVOKE")).isZero();
  }

  @Test
  void migratesEmptyDatabaseBeforeHibernateValidation(@Autowired Flyway flyway) {
    flyway.validate();
    assertThat(flyway.info().applied())
        .extracting(m -> m.getScript())
        .containsExactly(
            "V1__initial_schema.sql",
            "V2__admin_grants.sql",
            "V3__session_lifecycle.sql",
            "V4__mail_outbox.sql",
            "V5__privileged_access.sql",
            "V6__trip_foundation.sql");
    assertThat(flyway.info().pending()).isEmpty();
  }

  @Value("${local.server.port}")
  int port;

  @Autowired ObjectMapper json;
  private static final String[] PUBLIC = {"id", "name", "photo", "rating"};
  private static final String[] OWNER = {
    "id",
    "name",
    "lastname",
    "birthDate",
    "age",
    "sex",
    "address",
    "email",
    "phone",
    "photo",
    "verified",
    "profileComplete",
    "status",
    "rating",
    "createdAt",
    "updatedAt"
  };
  private static final String[] ADMIN = {
    "id", "name", "lastname", "email", "verified", "profileComplete", "status", "licenseNumber"
  };

  @Autowired RefreshTokenRepository sessions;

  private String session(User user) {
    var id = UUID.randomUUID().toString();
    sessions.save(
        RefreshToken.builder()
            .user(user)
            .tokenId(id)
            .tokenHash(jwt.hashToken(id))
            .expiresAt(LocalDateTime.now().plusHours(1))
            .build());
    return jwt.generateAccessToken(user, id);
  }

  @Test
  void registrationRejectsAllRoleInputsAndAlwaysCreatesPassengers() throws Exception {
    var body = json.valueToTree(AuthTestFactory.aRegisterRequest()).asObject();
    String path = "/auth/register";
    for (String role : new String[] {"ROLE_ADMIN", "ROLE_DRIVER", "ROLE_PASSENGER"}) {
      body.putArray("roles").add(role);
      request(null, "POST", path, body, 400);
    }
    body.remove("roles");
    for (String field : new String[] {"role", "salary", "licenseNumber", "verified", "status"}) {
      body.put(field, "blocked");
      request(null, "POST", path, body, 400);
      body.remove(field);
    }
    var email = body.get("email").asString();
    assertThat(accounts.findByEmail(email)).isEmpty();
    request(null, "POST", path, body, 200);
    var account = accounts.findByEmail(email).orElseThrow();
    assertThat(account.getRoles()).containsExactly(Role.ROLE_PASSENGER);
    assertThat(account.getLicenseNumber()).isNull();
    assertThat(account.getSalary()).isNull();
  }

  @Test
  void onlyServerScriptCanGrantAdminAndExistingSessionsCannotInheritAccess() throws Exception {
    var passenger = persist(UserTestFactory.aPassenger());
    var target = persist(UserTestFactory.aPendingUser());
    var create = json.createObjectNode();
    create.putArray("roles").add("ROLE_ADMIN");
    request(null, "POST", "/users", create, 401);
    request(passenger, "POST", "/users", create, 403);
    assertThat(changeAccess(target, "GRANT")).isNotZero();
    target.activate();
    accounts.save(target);
    request(persist(UserTestFactory.anAdmin()), "GET", "/users", null, 403);
    request(target, "GET", "/users", null, 403);
    assertThat(changeAccess(target, "cancel")).isNotZero();
    var oldToken = session(target);
    database.update(
        """
        insert into password_reset_tokens (id, created_at, expires_at, token_hash, used, user_id)
        values (?, localtimestamp, localtimestamp + interval '5 minutes', ?, false, ?)
        """,
        UUID.randomUUID(),
        jwt.hashToken("synthetic-reset"),
        target.getId());
    assertThat(changeAccess(target, "GRANT")).isZero();
    assertThat(changeAccess(target, "GRANT")).isNotZero();
    var admin = accounts.findById(target.getId()).orElseThrow();
    assertThat(admin.getRoles()).containsExactly(Role.ROLE_PASSENGER);

    assertThat(
            database.queryForObject(
                "select used from password_reset_tokens where user_id = ?",
                Boolean.class,
                admin.getId()))
        .isTrue();
    try (var client = HttpClient.newBuilder().sslContext(tls.context(true)).build()) {
      var oldRequest =
          HttpRequest.newBuilder(URI.create("https://127.0.0.1:" + port + "/api/v1/users"))
              .header("Authorization", "Bearer " + oldToken)
              .build();
      assertThat(client.send(oldRequest, HttpResponse.BodyHandlers.discarding()).statusCode())
          .isEqualTo(401);
    }
    request(admin, "POST", "/users", create, 403);
    String path = "/users/" + admin.getId();
    request(admin, "PUT", "/admin" + path, create, 400);
    request(passenger, "GET", "/admin" + path, null, 403);
    request(passenger, "GET", "/users", null, 403);

    request(passenger, "DELETE", path, null, 403);
    var salary = json.readTree("{\"salary\":1234}");
    request(
        passenger,
        "PUT",
        "/admin" + path,
        json.createObjectNode().put("licenseNumber", "TEST"),
        403);
    request(admin, "PUT", "/admin" + path, json.readTree("{\"licenseNumber\":\"unused\"}"), 400);
    request(admin, "PUT", "/admin" + path, salary, 400);
    var list = request(admin, "GET", "/users", null, 200).get("content");
    assertThat(list.size()).isPositive();
    list.forEach(row -> assertThat(row.propertyNames()).containsExactlyInAnyOrder(ADMIN));
    assertThat(changeAccess(admin, "REVOKE")).isZero();
    request(admin, "GET", "/users", null, 403);
    assertThat(
            database.queryForObject(
                """
        select count(*) from admin_grants where user_id = ? and granted_by is not null
        and revoked_by is not null and revoked_at >= granted_at
        """,
                Integer.class,
                admin.getId()))
        .isOne();
  }

  @Test
  void grantsRequireAnIndependentlyEnrolledCertificate() throws Exception {
    var admin = operatorApprovedAdmin();
    var target = persist(UserTestFactory.aPassenger());
    try (var client = HttpClient.newBuilder().sslContext(tls.context(false)).build()) {
      request(client, admin, "GET", "/users", null, 403);
      request(client, admin, "DELETE", "/users/" + target.getId(), null, 403);
    }
    assertThat(accounts.findById(target.getId()).orElseThrow().isActive()).isTrue();
    request(admin, "GET", "/users", null, 200);
    assertThat(changeAccess(admin, "REVOKE")).isZero();
    assertThat(changeAccess(admin, "GRANT", "invalid", postgres.getUsername())).isNotZero();
    assertThat(changeAccess(admin, "GRANT", "a".repeat(64), postgres.getUsername())).isZero();
    request(admin, "GET", "/users", null, 403);
  }

  @Test
  void separateWebAndOperatorLoginsHaveOnlyTheirAssignedRights() throws Exception {
    var user = persist(UserTestFactory.aPassenger());
    database.execute("create role web_test login");
    database.execute("create role operator_test login");
    postgres.copyFileToContainer(
        org.testcontainers.utility.MountableFile.forHostPath(
            "../scripts/admin/database-access.sql"),
        "/tmp/permissions.sql");
    assertThat(
            postgres
                .execInContainer(
                    "psql",
                    "-X",
                    "-U",
                    postgres.getUsername(),
                    "-d",
                    postgres.getDatabaseName(),
                    "-v",
                    "web=web_test",
                    "-v",
                    "operator=operator_test",
                    "-f",
                    "/tmp/permissions.sql")
                .getExitCode())
        .isZero();
    String pin = tls.fingerprint();
    assertThat(changeAccess(user, "GRANT", pin, "web_test")).isNotZero();
    assertThat(changeAccess(user, "GRANT", pin, "operator_test")).isZero();
    assertThat(changeAccess(user, "REVOKE", pin, "web_test")).isNotZero();
    assertThat(changeAccess(user, "REVOKE", pin, "operator_test")).isZero();
    assertThat(
            database.queryForObject(
                "select granted_by = 'operator_test' and revoked_by = 'operator_test' from admin_grants where user_id=?",
                Boolean.class,
                user.getId()))
        .isTrue();
    for (String role : java.util.List.of("web_test", "operator_test")) {
      for (String sql :
          java.util.List.of(
              "insert into admin_grants(user_id) values(gen_random_uuid())",
              "update admin_grants set revoked_at=now()",
              "delete from admin_grants",
              "create table public.unauthorized(id int)",
              "alter table users add unauthorized int",
              "select * from flyway_schema_history",
              "select * from trips",
              "update trips set state='PUBLISHED'")) {
        var denied =
            postgres.execInContainer(
                "psql", "-X", "-U", role, "-d", postgres.getDatabaseName(), "-c", sql);
        assertThat(denied.getExitCode()).isNotZero();
        assertThat(denied.getStderr()).containsAnyOf("permission denied", "must be owner");
      }
    }
    assertThat(
            postgres
                .execInContainer(
                    "psql",
                    "-X",
                    "-U",
                    "operator_test",
                    "-d",
                    postgres.getDatabaseName(),
                    "-c",
                    "select password from users")
                .getStderr())
        .contains("permission denied");
    assertThat(
            postgres
                .execInContainer(
                    "psql",
                    "-X",
                    "-U",
                    "web_test",
                    "-d",
                    postgres.getDatabaseName(),
                    "-c",
                    "select count(*) from admin_grants")
                .getExitCode())
        .isZero();
  }

  private User operatorApprovedAdmin() throws Exception {
    var user = persist(UserTestFactory.aPassenger());
    assertThat(changeAccess(user, "GRANT")).isZero();
    return user;
  }

  @Test
  void loginAndRefreshReturnOnlyOwnerFields() throws Exception {
    var dto = AuthTestFactory.aRegisterRequest();
    var body = json.valueToTree(dto).asObject();
    body.put("email", "session@example.invalid").put("cin", "90000009");
    request(null, "POST", "/auth/register", body, 200);
    var account = accounts.findByEmail("session@example.invalid").orElseThrow();
    account.activate();
    accounts.save(account);

    var cookies = new CookieManager();
    try (var browser =
        HttpClient.newBuilder().sslContext(tls.context(false)).cookieHandler(cookies).build()) {
      var credentials =
          json.createObjectNode().put("email", account.getEmail()).put("password", dto.password());
      var login = request(browser, null, "POST", "/auth/login", credentials, 200);
      var access =
          cookies.getCookieStore().getCookies().stream()
              .filter(c -> c.getName().equals("accessToken"))
              .findFirst()
              .orElseThrow();
      var payload = json.readTree(Base64.getUrlDecoder().decode(access.getValue().split("\\.")[1]));
      assertThat(payload.propertyNames()).containsExactlyInAnyOrder("sub", "tokenId", "iat", "exp");
      assertThat(login.propertyNames()).containsExactlyInAnyOrder(OWNER);
      assertThat(request(browser, null, "POST", "/auth/refresh", null, 200)).isEqualTo(login);
      assertThat(request(browser, null, "GET", "/users/me", null, 200)).isEqualTo(login);
    }
  }

  @Test
  void allAudiencesHitOnlyThePublicCacheAndPrivateReadsStayFresh() throws Exception {
    User driver = persist(UserTestFactory.aDriver());
    var id = driver.getId();
    var passenger = persist(UserTestFactory.aPassenger());
    var admin = operatorApprovedAdmin();
    String path = "/users/" + id;
    String key = "public-users-v1::" + id;
    cache
        .opsForValue()
        .set("users::" + id, "{\"name\":\"Legacy\",\"cin\":\"private\"}", Duration.ofMinutes(1));
    assertThat(cache.hasKey(key)).isFalse();
    var first = request(passenger, "GET", path, null, 200);
    assertThat(first.propertyNames()).containsExactlyInAnyOrder(PUBLIC);
    assertThat(first.get("name").asString()).isEqualTo(driver.getName());
    await()
        .atMost(Duration.ofSeconds(5))
        .untilAsserted(() -> assertThat(cache.getExpire(key)).isPositive());
    assertThat(json.readTree(cache.opsForValue().get(key)).propertyNames())
        .containsExactlyInAnyOrder(PUBLIC);

    // Only a cache hit can return the old name.
    assertThat(database.update("update users set name = ? where id = ?", "Uncached", id)).isOne();
    request(null, "GET", path, null, 401);
    for (User caller : new User[] {driver, admin, passenger}) {
      assertThat(request(caller, "GET", path, null, 200)).isEqualTo(first);
    }
    var me = request(driver, "GET", "/users/me", null, 200);
    assertThat(me.propertyNames()).containsExactlyInAnyOrder(OWNER);
    assertThat(me.get("name").asString()).isEqualTo("Uncached");
    var support = request(admin, "GET", "/admin" + path, null, 200);
    assertThat(support.propertyNames()).containsExactlyInAnyOrder(ADMIN);
    assertThat(support.get("name").asString()).isEqualTo("Uncached");
    request(driver, "GET", "/admin" + path, null, 403);
    var edit = json.readTree("{\"name\":\"Updated\"}");
    request(passenger, "PUT", path, edit, 403);
    request(admin, "PUT", path, edit, 403);
    for (String field :
        new String[] {
          "salary", "roles", "licenseNumber", "cin", "verified", "status", "email", "password"
        }) {
      request(driver, "PUT", path, json.createObjectNode().put(field, "blocked"), 400);
    }
    var updated = request(driver, "PUT", path, edit, 200);
    assertThat(updated.propertyNames()).containsExactlyInAnyOrder(OWNER);
    awaitEviction(key);
    assertThat(request(passenger, "GET", path, null, 200).get("name").asString())
        .isEqualTo("Updated");
    await().until(() -> cache.hasKey(key));
    request(
        admin, "PUT", "/admin" + path, json.readTree("{\"licenseNumber\":\"new-license\"}"), 200);
    awaitEviction(key);
    assertThat(request(admin, "GET", "/admin" + path, null, 200).get("licenseNumber").asString())
        .isEqualTo("new-license");
    request(driver, "GET", path, null, 200);
    await().until(() -> cache.hasKey(key));
    request(admin, "DELETE", path, null, 204);
    awaitEviction(key);
    request(passenger, "GET", path, null, 404);
  }

  @Test
  void eligibilityRequiresACallerTransactionAndNeverPromotes(
      @Autowired TransactionTemplate transaction, @Autowired RideAccounts rides) {
    var passenger = persist(UserTestFactory.aPassenger());
    var licensed = UserTestFactory.aPassenger();
    licensed.setLicenseNumber("ON-FILE");
    var licensedId = persist(licensed).getId();
    var driver = persist(UserTestFactory.aDriverPassenger());
    var incomplete = persist(UserTestFactory.aPassenger());
    incomplete.setProfileComplete(false);
    accounts.save(incomplete);
    assertThatThrownBy(() -> rides.lockForDriving(passenger.getId()))
        .isInstanceOf(IllegalTransactionStateException.class);
    transaction.executeWithoutResult(
        status -> {
          assertThat(rides.lockForDriving(passenger.getId()))
              .isEqualTo(DriverEligibility.LICENSE_REQUIRED);
          assertThat(rides.lockForDriving(licensedId)).isEqualTo(DriverEligibility.LICENSE_ON_FILE);
          assertThat(rides.lockForDriving(driver.getId())).isEqualTo(DriverEligibility.DRIVER);
          assertThat(rides.lockForDriving(incomplete.getId()))
              .isEqualTo(DriverEligibility.INELIGIBLE);
          assertThat(rides.lockForDriving(UUID.randomUUID()))
              .isEqualTo(DriverEligibility.INELIGIBLE);
        });
    assertThat(accounts.findById(passenger.getId()).orElseThrow().getRoles())
        .containsExactly(Role.ROLE_PASSENGER);
    var unchanged = accounts.findById(licensedId).orElseThrow();
    assertThat(unchanged.getRoles()).containsExactly(Role.ROLE_PASSENGER);
    assertThat(unchanged.getLicenseNumber()).isEqualTo("ON-FILE");
  }

  @Test
  void eligibilityHoldsAccountLockUntilCommit(
      @Autowired TransactionTemplate transaction, @Autowired RideAccounts rides) throws Exception {
    var id = persist(UserTestFactory.aDriverPassenger()).getId();
    try (var other = postgres.createConnection("");
        var lock = other.prepareStatement("select id from users where id=? for update nowait")) {
      lock.setObject(1, id);
      transaction.executeWithoutResult(
          status -> {
            assertThat(rides.lockForDriving(id)).isEqualTo(DriverEligibility.DRIVER);
            assertThatThrownBy(lock::executeQuery)
                .isInstanceOfSatisfying(
                    SQLException.class,
                    failure -> assertThat(failure.getSQLState()).isEqualTo("55P03"));
          });
      try (var rows = lock.executeQuery()) {
        assertThat(rows.next()).isTrue();
      }
    }
    database.update("update users set status='SUSPENDED' where id=?", id);
    transaction.executeWithoutResult(
        status -> assertThat(rides.lockForDriving(id)).isEqualTo(DriverEligibility.INELIGIBLE));
  }

  @Test
  void driverAccessCommitsOnlyWithPublication(@Autowired TransactionTemplate transaction) {
    var id = persist(UserTestFactory.aPassenger()).getId();
    transaction.executeWithoutResult(
        status -> {
          accounts.findById(id).orElseThrow().prepareForRidePublication("TEST-01");
          status.setRollbackOnly();
        });
    var unchanged = accounts.findById(id).orElseThrow();
    assertThat(unchanged.getRoles()).containsExactly(Role.ROLE_PASSENGER);
    assertThat(unchanged.getLicenseNumber()).isNull();

    transaction.executeWithoutResult(
        status -> accounts.findById(id).orElseThrow().prepareForRidePublication("TEST-02"));
    var driver = accounts.findById(id).orElseThrow();
    assertThat(driver.getRoles()).containsExactlyInAnyOrder(Role.ROLE_DRIVER, Role.ROLE_PASSENGER);
    assertThat(driver.getLicenseNumber()).isEqualTo("TEST-02");
  }

  @Test
  void onlyOwnerCompletesProfileAndEvictsSummary() throws Exception {
    User account = AuthTestFactory.anOAuth2User();
    account.setId(null);
    account.setBirthDate(java.time.LocalDate.of(2000, 1, 1));
    account.setEmail("oauth@example.invalid");
    account = accounts.save(account);
    var path = "/users/" + account.getId();
    var key = "public-users-v1::" + account.getId();
    request(account, "GET", path, null, 200);
    await().until(() -> cache.hasKey(key));
    var body =
        json.readTree(
            """
      {"cin":"73573573","phone":"12345678","birthDate":"1996-05-01","sex":"OTHER"}
      """);
    request(operatorApprovedAdmin(), "PUT", path + "/complete-profile", body, 403);
    var completed = request(account, "PUT", path + "/complete-profile", body, 200);
    assertThat(completed.propertyNames()).containsExactlyInAnyOrder(OWNER);
    assertThat(completed.get("profileComplete").asBoolean()).isTrue();
    awaitEviction(key);
    request(account, "PUT", path + "/complete-profile", body, 400);
  }

  private void awaitEviction(String key) {
    await()
        .atMost(Duration.ofSeconds(5))
        .untilAsserted(() -> assertThat(cache.hasKey(key)).isFalse());
  }

  private JsonNode request(User caller, String method, String path, JsonNode body, int status)
      throws Exception {
    try (var client = HttpClient.newBuilder().sslContext(tls.context(true)).build()) {
      return request(client, caller, method, path, body, status);
    }
  }

  private JsonNode request(
      HttpClient client, User caller, String method, String path, JsonNode body, int status)
      throws Exception {
    var builder =
        HttpRequest.newBuilder(URI.create("https://127.0.0.1:" + port + "/api/v1" + path))
            .timeout(Duration.ofSeconds(10))
            .header("Content-Type", "application/json")
            .header("Origin", "http://localhost:3000")
            .header("X-RideConnect", "1")
            .method(
                method,
                body == null
                    ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(body.toString()));
    if (caller != null) builder.header("Authorization", "Bearer " + session(caller));
    var response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    assertThat(response.statusCode()).as("%s %s", method, path).isEqualTo(status);
    return status == 204 ? null : json.readTree(response.body());
  }

  @Test
  void directoryAcceptsOnlyBoundedPagesAndKnownOrders() throws Exception {
    var ordinary = persist(UserTestFactory.aPassenger());
    var admin = operatorApprovedAdmin();
    request(ordinary, "GET", "/users?size=1", null, 403);
    var newest = request(admin, "GET", "/users?size=1", null, 200);
    assertThat(newest.get("content").size()).isOne();
    assertThat(newest.get("content").get(0).get("id").asString())
        .isEqualTo(admin.getId().toString());
    var oldest = request(admin, "GET", "/users?order=oldest&size=1", null, 200);
    assertThat(oldest.get("content")).isNotEqualTo(newest.get("content"));
    var before = database.queryForObject("select count(*) from users", Long.class);
    for (String bad :
        new String[] {
          "page=-1",
          "size=101",
          "size=1&size=2",
          "order=private_marker",
          "sort=password",
          "page=2147483648",
          "order=desc%3Bselect%201"
        }) {
      var error = request(admin, "GET", "/users?" + bad, null, 400);
      assertThat(error.get("error").asString()).isEqualTo("INVALID_DIRECTORY_QUERY");
      assertThat(error.toString())
          .doesNotContain("private_marker", "password", "select", "SQLException");
    }
    assertThat(database.queryForObject("select count(*) from users", Long.class)).isEqualTo(before);
    assertThat(
            request(admin, "GET", "/users?page=100000&size=100", null, 200).get("content").size())
        .isZero();
  }

  @Test
  void upgradePreservesExistingRowsAndSeparatesDevices() {
    database.execute("create database legacy_fixture");
    var legacy =
        new org.springframework.jdbc.datasource.DriverManagerDataSource(
            "jdbc:postgresql://"
                + postgres.getHost()
                + ":"
                + postgres.getMappedPort(5432)
                + "/legacy_fixture",
            postgres.getUsername(),
            postgres.getPassword());
    Flyway.configure().dataSource(legacy).target("2").load().migrate();
    var sql = new org.springframework.jdbc.core.JdbcTemplate(legacy);
    var id = UUID.randomUUID();
    sql.update(
        """
      insert into users(id,auth_provider,birth_date,cin,created_at,email,lastname,name,phone,profile_complete,sex,status,updated_at,verified)
      values(?,'LOCAL','2000-01-01','12345678',now(),'upgrade@example.invalid','Test','Upgrade','00000000',true,'OTHER','ACTIVE',now(),true)
      """,
        id);
    for (int i = 0; i < 2; i++)
      sql.update(
          """
      insert into refresh_tokens(id,created_at,expires_at,revoked,token_hash,token_id,user_id)
      values(gen_random_uuid(),now(),now()+interval '1 hour',false,?,?,?)
      """,
          jwt.hashToken("upgrade" + i),
          UUID.randomUUID().toString(),
          id);
    sql.update("insert into admin_grants(user_id) values (?)", id);
    var latest = Flyway.configure().dataSource(legacy).load();
    latest.migrate();
    latest.validate();
    assertThat(
            sql.queryForObject(
                "select count(*) from admin_grants where revoked_at is null", Integer.class))
        .isZero();
    assertThat(
            sql.queryForObject(
                "select count(distinct family_id) from refresh_tokens where not revoked",
                Integer.class))
        .isEqualTo(2);
    sql.update("update users set status='SUSPENDED' where id=?", id);
    assertThat(
            sql.queryForObject("select count(*) from refresh_tokens where revoked", Integer.class))
        .isEqualTo(2);
  }
}
