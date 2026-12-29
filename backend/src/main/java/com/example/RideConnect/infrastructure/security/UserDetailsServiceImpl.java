package com.example.RideConnect.infrastructure.security;

import com.example.RideConnect.application.port.UserRepository;
import com.example.RideConnect.common.logging.ErrorMessages;
import com.example.RideConnect.common.logging.LogMessages;
import com.example.RideConnect.domain.entity.User;
import com.example.RideConnect.domain.enums.Role;
import com.example.RideConnect.domain.enums.UserStatus;
import java.util.Collection;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * UserDetailsServiceImpl — the bridge between Spring Security and your domain.
 *
 * <p>Spring Security calls loadUserByUsername() during authentication. We load the User from our
 * repository and wrap it in a UserDetails object that Spring Security understands.
 *
 * <p>WHY a separate class and not implement UserDetailsService on UserService?
 *
 * <p>UserService is an APPLICATION layer concern — it knows about DTOs, business rules, and use
 * cases. UserDetailsService is an INFRASTRUCTURE concern — it knows about Spring Security's
 * authentication mechanism.
 *
 * <p>Mixing them violates single responsibility and creates a circular dependency risk
 * (SecurityConfig → UserService → UserRepository → SecurityConfig via PasswordEncoder).
 *
 * <p>Keeping them separate avoids this entirely.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

  private final UserRepository userRepository;

  @Override
  @Transactional(readOnly = true)
  public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
    log.debug(LogMessages.USER.SECURITY_LOAD_USER_START(email));

    User user =
        userRepository
            .findByEmail(email)
            .orElseThrow(
                () -> {
                  log.debug(LogMessages.USER.SECURITY_LOAD_USER_NOT_FOUND(email));
                  return new UsernameNotFoundException(
                      ErrorMessages.USER.NOT_FOUND_BY_EMAIL(email));
                });

    log.debug(LogMessages.USER.SECURITY_LOAD_USER_SUCCESS(email, user.getRoles()));
    return new DomainUserDetails(user);
  }

  // ═══════════════════════════════════════════════════════════════
  // INNER CLASS — DomainUserDetails
  // ═══════════════════════════════════════════════════════════════

  /**
   * DomainUserDetails — wraps your domain User as Spring Security's UserDetails.
   *
   * <p>WHY a private inner class?
   *
   * <p>DomainUserDetails is only ever created and used inside UserDetailsServiceImpl. It's an
   * implementation detail of how we bridge the two worlds — nothing outside needs it. Private inner
   * class signals this coupling explicitly.
   */
  private record DomainUserDetails(User user) implements UserDetails {

    /**
     * Converts our Set<Role> into Spring Security's GrantedAuthority collection.
     *
     * <p>SimpleGrantedAuthority("ROLE_DRIVER") is what Spring Security checks against when you
     * write: @PreAuthorize("hasRole('DRIVER')") ← strips "ROLE_" prefix
     * automatically @PreAuthorize("hasAuthority('ROLE_DRIVER')") ← exact match
     *
     * <p>hasRole() vs hasAuthority(): hasRole('DRIVER') → Spring prepends "ROLE_", checks
     * "ROLE_DRIVER" hasAuthority('ROLE_DRIVER') → exact string match, no prefix added
     *
     * <p>We use hasAuthority() throughout to be explicit. No magic prefix stripping — what you
     * write is what gets checked.
     */
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
      return user.getRoles().stream()
          .filter(role -> role != Role.ROLE_ADMIN)
          .map(role -> new SimpleGrantedAuthority(role.name()))
          .toList();
    }

    @Override
    public String getPassword() {
      return user.getPassword(); // BCrypt hash stored in DB
    }

    @Override
    public String getUsername() {
      return user.getEmail(); // Email is our "username"
    }

    /**
     * Account state flags — Spring Security checks all four before granting access, even if
     * credentials are correct.
     */
    @Override
    public boolean isAccountNonExpired() {
      return true; // We don't expire accounts — add logic here if needed
    }

    @Override
    public boolean isAccountNonLocked() {
      /*
       * A SUSPENDED user's account is "locked" —
       * they cannot authenticate even with correct credentials.
       * Returning false here causes Spring Security to throw
       * LockedException before even checking the password.
       */
      return user.getStatus() != UserStatus.SUSPENDED && user.getStatus() != UserStatus.DELETED;
    }

    @Override
    public boolean isCredentialsNonExpired() {
      return true; // Add credential rotation logic here if needed
    }

    @Override
    public boolean isEnabled() {
      /*
       * A PENDING (unverified) user's account is "disabled" —
       * they registered but haven't verified their email yet.
       * Returning false causes Spring Security to throw
       * DisabledException before checking the password.
       *
       * This enforces email verification at the authentication
       * layer — even if someone guesses the password, they
       * can't log in until verified.
       */
      return user.isVerified() && user.getStatus() == UserStatus.ACTIVE;
    }
  }
}
