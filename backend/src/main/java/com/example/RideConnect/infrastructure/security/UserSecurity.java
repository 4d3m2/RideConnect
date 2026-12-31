package com.example.RideConnect.infrastructure.security;

import com.example.RideConnect.infrastructure.security.jwt.AuthenticatedUser;
import jakarta.servlet.http.HttpServletRequest;
import java.security.MessageDigest;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.util.HexFormat;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class UserSecurity {
  private final JdbcTemplate database;
  private final HttpServletRequest request;

  /** Require possession on every request. Only the TLS connector can supply the peer chain. */
  public boolean isAdmin(Authentication authentication) {
    if (authentication == null
        || !authentication.isAuthenticated()
        || !(authentication.getPrincipal() instanceof AuthenticatedUser principal)) return false;
    String fingerprint = clientFingerprint();
    boolean allowed =
        fingerprint != null
            && Boolean.TRUE.equals(
                database.queryForObject(
                    """
        select exists (
          select 1 from admin_grants g join refresh_tokens t on t.user_id = g.user_id
          join users u on u.id = g.user_id
          where g.user_id = ? and g.revoked_at is null and t.token_id = ? and not t.revoked
            and t.expires_at > localtimestamp and g.certificate_sha256 = ?
            and u.auth_provider = 'LOCAL' and u.status = 'ACTIVE' and u.verified
        )
        """,
                    Boolean.class,
                    principal.getUserId(),
                    principal.getTokenId(),
                    fingerprint));
    log.info(
        "Admin authorization actor={} method={} route={} allowed={}",
        principal.getUserId(),
        request.getMethod(),
        request.getAttribute(
            org.springframework.web.servlet.HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE),
        allowed);
    return allowed;
  }

  private String clientFingerprint() {
    if (!request.isSecure()
        || !(request.getAttribute("jakarta.servlet.request.X509Certificate")
            instanceof X509Certificate[] chain)
        || chain.length == 0) return null;
    try {
      chain[0].checkValidity();
      return HexFormat.of()
          .formatHex(MessageDigest.getInstance("SHA-256").digest(chain[0].getEncoded()));
    } catch (CertificateException invalid) {
      return null;
    } catch (java.security.NoSuchAlgorithmException impossible) {
      throw new IllegalStateException(impossible);
    }
  }

  public boolean isOwner(Authentication authentication, UUID targetUserId) {
    return authentication != null
        && authentication.isAuthenticated()
        && authentication.getPrincipal() instanceof AuthenticatedUser principal
        && targetUserId.equals(principal.getUserId());
  }

  public boolean isProfileComplete(Authentication authentication) {
    return authentication != null
        && authentication.isAuthenticated()
        && authentication.getPrincipal() instanceof AuthenticatedUser principal
        && principal.isProfileComplete();
  }
}
