package com.example.RideConnect.infrastructure.queue;

import com.example.RideConnect.application.port.EmailQueuePort;
import com.example.RideConnect.infrastructure.email.EmailJobType;
import com.example.RideConnect.infrastructure.security.jwt.JwtService;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
public class MailOutbox implements EmailQueuePort {
  private final JdbcTemplate db;
  private final EmailQueueProperties settings;
  private final SecretKeySpec key;
  private final JwtService jwt;

  public MailOutbox(
      JdbcTemplate db,
      EmailQueueProperties settings,
      JwtService jwt,
      @Value("${app.mail-key}") String secret) {
    this.db = db;
    this.settings = settings;
    this.jwt = jwt;
    if (secret.isBlank() || secret.length() < 32)
      throw new IllegalStateException("Mail key must have at least 32 characters");
    key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
  }

  private String proof(UUID id, UUID account, EmailJobType type) {
    try {
      var mac = Mac.getInstance("HmacSHA256");
      mac.init(key);
      return HexFormat.of()
          .formatHex(
              mac.doFinal((type + "/" + account + "/" + id).getBytes(StandardCharsets.US_ASCII)));
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException(e);
    }
  }

  @Override
  @Transactional(propagation = Propagation.MANDATORY)
  public String enqueue(UUID account, EmailJobType type) {
    var id = UUID.randomUUID();
    db.update(
        """
     insert into mail_outbox(id,user_id,channel,kind,expires_at)
     values(?,?,?,?,now()+?*interval '1 hour')
     """,
        id,
        account,
        settings.getQueueKey(),
        type.name(),
        type == EmailJobType.VERIFICATION ? 24 : 1);
    return proof(id, account, type);
  }

  public record Claim(UUID id, UUID account, EmailJobType type, UUID lease, int attempts) {}

  record Message(String email, String name, String token) {
    @Override
    public String toString() {
      return "Message[redacted]";
    }
  }

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public Optional<Claim> claim() {
    db.update("delete from mail_outbox where expires_at<=now()");
    db.update(
        """
     update mail_outbox set dead=true,lease=null where channel=? and not dead
     and available_at<=now() and attempts>?
     """,
        settings.getQueueKey(),
        settings.getMaxRetries());
    return db
        .query(
            """
     update mail_outbox set lease=gen_random_uuid(),attempts=attempts+1,available_at=now()+interval '2 minutes'
     where id=(select id from mail_outbox where channel=? and not dead and available_at<=now()
     order by available_at,id limit 1 for update skip locked)
     returning id,user_id,kind,lease,attempts
     """,
            (rs, n) ->
                new Claim(
                    rs.getObject(1, UUID.class),
                    rs.getObject(2, UUID.class),
                    EmailJobType.valueOf(rs.getString(3)),
                    rs.getObject(4, UUID.class),
                    rs.getInt(5)),
            settings.getQueueKey())
        .stream()
        .findFirst();
  }

  Optional<Message> liveMessage(Claim job) {
    String token = proof(job.id(), job.account(), job.type());
    String hash = jwt.hashToken(token);
    return db
        .query(
            """
     select u.email,u.name from mail_outbox m join users u on u.id=m.user_id
     where m.id=? and m.lease=? and m.expires_at>now() and m.available_at>now() and
     ((m.kind='VERIFICATION' and u.status='PENDING' and u.verification_token_hash=?
        and u.verification_token_expiry>?) or
      (m.kind='PASSWORD_RESET' and u.status='ACTIVE' and u.verified and exists
        (select from password_reset_tokens t where t.user_id=u.id and not t.used and t.token_hash=? and t.expires_at>?)))
     """,
            (rs, n) -> new Message(rs.getString(1), rs.getString(2), token),
            job.id(),
            job.lease(),
            hash,
            java.time.LocalDateTime.now(),
            hash,
            java.time.LocalDateTime.now())
        .stream()
        .findFirst();
  }

  void finish(Claim job) {
    db.update("delete from mail_outbox where id=? and lease=?", job.id(), job.lease());
  }

  boolean failed(Claim job) {
    boolean dead = job.attempts() > settings.getMaxRetries();
    db.update(
        """
     update mail_outbox set lease=null,dead=?,available_at=now()+interval '30 seconds'
     where id=? and lease=?
     """,
        dead,
        job.id(),
        job.lease());
    return dead;
  }
}
