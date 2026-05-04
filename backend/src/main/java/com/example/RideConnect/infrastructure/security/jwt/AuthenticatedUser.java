package com.example.RideConnect.infrastructure.security.jwt;

import com.example.RideConnect.domain.enums.Role;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/**
 * AuthenticatedUser — UserDetails built entirely from JWT claims.
 *
 * <p>This is what lives in the SecurityContextHolder for the duration of a request. It is NOT
 * loaded from the database — it is reconstructed from the verified JWT on every request.
 *
 * <p>WHY a separate class from DomainUserDetails?
 *
 * <p>DomainUserDetails wraps a real User entity loaded from the DB. It's used during credential
 * authentication (login) where we need the full entity to check account state flags.
 *
 * <p>AuthenticatedUser wraps JWT claims — no entity, no DB. It's used after authentication is
 * already established: "We trust this token. Here's who it represents."
 *
 * <p>Two distinct concepts, two distinct classes. Mixing them would force a DB call on every
 * authenticated request.
 *
 * <p>Accessible via @AuthenticationPrincipal in controllers: @GetMapping("/me") public
 * ResponseEntity<?> getMe( @AuthenticationPrincipal AuthenticatedUser principal) { UUID userId =
 * principal.getUserId(); // no DB call needed for the user's identity }
 */
@Getter
public class AuthenticatedUser implements UserDetails {

  private final UUID userId;
  private final String email;
  private final Set<Role> roles;
  private final String tokenId;
  private final boolean profileComplete;

  /*
   * tokenId is carried here so controllers can access it
   * for logout() and changePassword() without needing to
   * re-parse the JWT or make any additional lookups.
   */

  public AuthenticatedUser(
      UUID userId, String email, Set<Role> roles, String tokenId, boolean profileComplete) {
    this.userId = userId;
    this.email = email;
    this.roles = roles;
    this.tokenId = tokenId;
    this.profileComplete = profileComplete;
  }

  /**
   * Static factory from TokenClaims — the primary construction path. Called by JwtAuthFilter after
   * successful token verification.
   */
  public static AuthenticatedUser from(TokenClaims claims) {
    return new AuthenticatedUser(
        claims.userId(),
        claims.email(),
        claims.roles(),
        claims.tokenId(),
        claims.profileComplete());
  }

  // ─────────────────────────────────────────────────────────────
  // UserDetails implementation
  // ─────────────────────────────────────────────────────────────

  @Override
  public Collection<? extends GrantedAuthority> getAuthorities() {
    return roles.stream()
        .map(role -> new SimpleGrantedAuthority(role.name()))
        .collect(Collectors.toSet());
    /*
     * Same mapping as DomainUserDetails:
     * Role.ROLE_DRIVER → SimpleGrantedAuthority("ROLE_DRIVER")
     *
     * This is what @PreAuthorize("hasAuthority('ROLE_DRIVER')") checks.
     * The mapping must be identical in both implementations —
     * otherwise @PreAuthorize behaves differently for DB-authenticated
     * vs JWT-authenticated users.
     */
  }

  @Override
  public String getPassword() {
    return null;
    /*
     * No password here — this principal was built from a JWT,
     * not from a credential check.
     *
     * Spring Security's ProviderManager won't call getPassword()
     * on this object — it's only called during UsernamePassword
     * authentication. JWT-authenticated requests bypass that entirely.
     */
  }

  @Override
  public String getUsername() {
    return this.email;
    /*
     * Email is the username in our system.
     * Consistent with DomainUserDetails.getUsername().
     * Spring Security uses this for logging and session management.
     */
  }

  // ─────────────────────────────────────────────────────────────
  // Account state flags
  // ─────────────────────────────────────────────────────────────

  /*
   * WHY all return true here when DomainUserDetails had logic?
   *
   * DomainUserDetails checks account state during LOGIN —
   * when the user is authenticating for the first time.
   *
   * AuthenticatedUser is used AFTER a valid JWT is presented.
   * If the JWT is valid, we already checked account state:
   *   - At login time (DomainUserDetails.isEnabled())
   *   - At refresh time (AuthService.refresh() user.isActive() check)
   *
   * A suspended user's JWT will expire in ≤15 minutes.
   * A suspended user trying to refresh will fail at the
   * user.isActive() check in AuthService.refresh().
   *
   * For instant revocation on suspension:
   *  we'll add a Redis blocklist check here in the future.
   * For now, 15-minute TTL is acceptable.
   */
  @Override
  public boolean isAccountNonExpired() {
    return true;
  }

  @Override
  public boolean isAccountNonLocked() {
    return true;
  }

  @Override
  public boolean isCredentialsNonExpired() {
    return true;
  }

  @Override
  public boolean isEnabled() {
    return true;
  }
}
