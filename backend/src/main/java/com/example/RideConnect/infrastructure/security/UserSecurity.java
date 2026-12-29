package com.example.RideConnect.infrastructure.security;

import com.example.RideConnect.infrastructure.security.jwt.AuthenticatedUser;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserSecurity {
  private final JdbcTemplate database;

  /** Only a live operator grant authorizes administration. Never trust legacy user_roles. */
  public boolean isAdmin(Authentication authentication) {
    if (authentication == null
        || !authentication.isAuthenticated()
        || !(authentication.getPrincipal() instanceof AuthenticatedUser principal)) return false;
    return Boolean.TRUE.equals(
        database.queryForObject(
            """
        select exists (
          select 1 from admin_grants g join refresh_tokens t on t.user_id = g.user_id
          where g.user_id = ? and g.revoked_at is null and t.token_id = ? and not t.revoked
        )
        """,
            Boolean.class,
            principal.getUserId(),
            principal.getTokenId()));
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
