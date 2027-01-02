package com.example.RideConnect;

import static org.assertj.core.api.Assertions.*;

import java.util.List;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
class TripMigrationIT {
  @Container
  static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine");

  private DriverManagerDataSource database(String name) {
    var server =
        new DriverManagerDataSource(
            postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
    new JdbcTemplate(server).execute("create database " + name);
    return new DriverManagerDataSource(
        "jdbc:postgresql://" + postgres.getHost() + ":" + postgres.getMappedPort(5432) + "/" + name,
        postgres.getUsername(),
        postgres.getPassword());
  }

  private UUID account(JdbcTemplate sql) {
    var id = UUID.randomUUID();
    sql.update(
        """
        insert into users(id,auth_provider,birth_date,cin,created_at,email,lastname,name,phone,
          profile_complete,sex,status,updated_at,verified,license_number)
        values(?,'LOCAL','2000-01-01',?,now(),?,'Test','Upgrade','00000000',
          true,'OTHER','ACTIVE',now(),true,'ON-FILE')
        """,
        id,
        id.toString(),
        id + "@example.invalid");
    sql.update("insert into user_roles values (?, 'ROLE_PASSENGER'), (?, 'ROLE_DRIVER')", id, id);
    return id;
  }

  @ParameterizedTest
  @ValueSource(strings = {"baseline", "1", "5"})
  void preservesAccountsAndAppliedHistory(String start) {
    var source = database("upgrade_" + start);
    var sql = new JdbcTemplate(source);
    boolean baseline = start.equals("baseline");
    if (baseline) {
      new ResourceDatabasePopulator(new ClassPathResource("db/migration/V1__initial_schema.sql"))
          .execute(source);
    } else {
      Flyway.configure().dataSource(source).target(start).load().migrate();
    }
    var owner = account(sql);
    sql.update(
        """
        insert into refresh_tokens(id, created_at, expires_at, revoked, token_hash, token_id, user_id)
        values(gen_random_uuid(), now(), now()+interval '1 hour', false, repeat('a',64), gen_random_uuid(), ?)
        """,
        owner);
    if (start.equals("5")) {
      sql.update(
          "insert into admin_grants(user_id, certificate_sha256) values (?,repeat('b',64))", owner);
    }
    var users = sql.queryForList("select * from users");
    var roles = sql.queryForList("select * from user_roles order by role");
    var sessions = sql.queryForList("select * from refresh_tokens");
    String history = "select * from flyway_schema_history order by installed_rank";
    var prior = baseline ? List.of() : sql.queryForList(history);

    var latest =
        Flyway.configure().dataSource(source).baselineOnMigrate(true).baselineVersion("1").load();
    assertThat(latest.migrate().migrationsExecuted).isEqualTo(start.equals("5") ? 1 : 5);
    latest.validate();
    assertThat(latest.info().pending()).isEmpty();
    assertThat(latest.migrate().migrationsExecuted).isZero();
    var applied = sql.queryForList(history);
    assertThat(applied).hasSize(6);
    assertThat(applied.subList(0, prior.size())).isEqualTo(prior);
    if (baseline)
      assertThat(applied.getFirst())
          .containsEntry("type", "BASELINE")
          .containsEntry("version", "1");
    assertThat(sql.queryForList("select * from users")).isEqualTo(users);
    assertThat(sql.queryForList("select * from user_roles order by role")).isEqualTo(roles);
    assertThat(sql.queryForMap("select * from refresh_tokens"))
        .containsAllEntriesOf(sessions.getFirst());
    if (start.equals("5")) {
      assertThat(
              sql.queryForObject(
                  "select user_id from admin_grants where revoked_at is null", UUID.class))
          .isEqualTo(owner);
    }
    assertThat(sql.queryForList("select * from trips")).isEmpty();
    sql.update("insert into trips(id,owner_id) values(gen_random_uuid(),?)", owner);
  }

  @Test
  void cleanInstallEnforcesIdentityCapacityMoneyAndScheduleEvenForDirectWrites() {
    var source = database("fresh");
    var flyway = Flyway.configure().dataSource(source).load();
    flyway.migrate();
    flyway.validate();
    var sql = new JdbcTemplate(source);
    var owner = account(sql);
    var other = account(sql);
    var trip = UUID.randomUUID();
    String draft = "insert into trips(id,owner_id) values(?,?)";
    assertThatThrownBy(() -> sql.update(draft, trip, UUID.randomUUID()))
        .isInstanceOf(DataIntegrityViolationException.class);
    sql.update(draft, trip, owner);
    assertThatThrownBy(() -> sql.update("update trips set owner_id=?", other))
        .isInstanceOf(DataIntegrityViolationException.class);
    assertThatThrownBy(() -> sql.update("update trips set state='PUBLISHED',published_at=now()"))
        .isInstanceOf(DataIntegrityViolationException.class);
    sql.update(
        """
        update trips set state='PUBLISHED', published_at='2027-01-01 12:00Z',
          origin='Tunis', destination='Sousse', pickup='Point A', dropoff='Point B',
          vehicle_make='Make', vehicle_model='Model', vehicle_color='Blue',
          total_seats=9, offered_seats=8, price_millimes=999999, currency='TND',
          departure_at='2027-01-03 23:10+01', arrival_at='2027-01-04 00:10+01'
        """);
    var before = sql.queryForMap("select * from trips");
    assertThat(before).containsEntry("owner_id", owner).containsEntry("id", trip);
    for (String change :
        List.of(
            "id=gen_random_uuid()",
            "state='FULL'",
            "terms_revision=0",
            "published_at=null",
            "destination='TUNIS'",
            "destination=' Sousse '",
            "pickup=null",
            "dropoff=' '",
            "description=repeat('x',201)",
            "vehicle_make=''",
            "vehicle_model=null",
            "vehicle_color=chr(9)",
            "total_seats=1,offered_seats=1",
            "total_seats=10",
            "total_seats=8.5",
            "offered_seats=0",
            "offered_seats=9",
            "offered_seats=2.5",
            "total_seats=8",
            "price_millimes=-1",
            "price_millimes=1000000",
            "price_millimes=1.5",
            "price_millimes=null",
            "currency=null",
            "currency='EUR'",
            "departure_at=null",
            "arrival_at=null",
            "arrival_at=departure_at",
            "arrival_at=departure_at-interval '1 minute'",
            "published_at=departure_at",
            "departure_at=departure_at+interval '1 second'",
            "arrival_at='infinity'")) {
      assertThatThrownBy(() -> sql.update("update trips set " + change))
          .as(change)
          .isInstanceOf(DataIntegrityViolationException.class);
    }
    assertThat(sql.queryForMap("select * from trips")).isEqualTo(before);
    sql.update("update trips set total_seats=2,offered_seats=1,price_millimes=0");
  }
}
