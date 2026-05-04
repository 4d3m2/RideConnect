package com.example.RideConnect.infrastructure.security.jwt;

import com.example.RideConnect.domain.enums.Role;
import java.util.Set;
import java.util.UUID;

public record TokenClaims(
    UUID userId, String tokenId, String email, Set<Role> roles, boolean profileComplete) {

  // Factory method for access token claims - all fields populated.
  public static TokenClaims ofAccessToken(
      UUID userId, String tokenId, String email, Set<Role> roles, boolean profileComplete) {
    return new TokenClaims(userId, tokenId, email, roles, profileComplete);
  }

  // Factory method for refresh token claims - minmal fields only
  public static TokenClaims ofRefreshToken(UUID userId, String tokenId) {
    return new TokenClaims(userId, tokenId, null, null, true);
  }

  public boolean isAccessToken() {
    return this.email != null && this.roles != null;
  }
}
