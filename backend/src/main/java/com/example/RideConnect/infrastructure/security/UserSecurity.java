package com.example.RideConnect.infrastructure.security;

import com.example.RideConnect.application.port.UserRepository;
import com.example.RideConnect.common.logging.LogMessages;
import com.example.RideConnect.domain.entity.User;
import com.example.RideConnect.infrastructure.security.jwt.AuthenticatedUser;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/**
 * UserSecurity — custom security logic for SpEL expressions in @PreAuthorize.
 *
 * <p>Spring Security's @PreAuthorize supports SpEL (Spring Expression Language). You can call
 * methods on any Spring bean using the @beanName
 * syntax: @PreAuthorize("@userSecurity.isOwner(authentication, #id)") ↑ bean name ↑ method ↑
 * injected ↑ path variable
 *
 * <p>This pattern lets you express complex authorization rules as readable method calls rather than
 * giant SpEL strings.
 *
 * <p>WHY not put this logic in the service? Authorization is a cross-cutting concern — it belongs
 * in the security layer. The service should focus on business logic, not on checking whether the
 * caller is allowed to call it.
 */
@Slf4j
@Component("userSecurity") // ← Bean name used in @PreAuthorize SpEL
@RequiredArgsConstructor
public class UserSecurity {

  private final UserRepository userRepository;

  /**
   * Returns true if the authenticated user IS the user being accessed.
   *
   * <p>Used in: @PreAuthorize("@userSecurity.isOwner(authentication, #id)")
   *
   * <p>Flow: 1. Get the authenticated user's email from the Authentication object 2. Load the
   * target user by the path variable UUID 3. Compare emails — same person = owner
   *
   * <p>Returns false (not true throws) on any failure — a missing user is "not your resource", not
   * a 404 here. The service will throw 404 when it actually runs.
   *
   * @param authentication Spring Security injects this automatically in SpEL
   * @param targetUserId The UUID from the @PathVariable
   */
  public boolean isOwner(Authentication authentication, UUID targetUserId) {
    if (authentication == null || !authentication.isAuthenticated()) {
      return false;
    }

    String authenticatedEmail = authentication.getName();
    // authentication.getName() returns getUsername() from UserDetails
    // which we set to email in DomainUserDetails

    log.debug(LogMessages.SECURITY.OWNER_CHECK(authenticatedEmail, targetUserId));

    return userRepository
        .findById(targetUserId)
        .map(User::getEmail)
        .map(ownerEmail -> ownerEmail.equals(authenticatedEmail))
        .orElse(false);
  }

  public boolean isProfileComplete(Authentication authentication) {
    if (authentication == null || !authentication.isAuthenticated()) {
      return false;
    }
    if (authentication.getPrincipal() instanceof AuthenticatedUser principal) {
      return principal.isProfileComplete();
    }

    return false;
  }
}
