package com.example.RideConnect.infrastructure.security.oauth2;

import com.example.RideConnect.application.port.UserRepository;
import com.example.RideConnect.common.logging.LogMessages;
import com.example.RideConnect.domain.entity.User;
import com.example.RideConnect.domain.enums.AuthProvider;
import com.example.RideConnect.domain.enums.Role;
import com.example.RideConnect.domain.enums.Sex;
import com.example.RideConnect.domain.enums.UserStatus;
import java.time.LocalDate;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * OAuth2UserService — called by Spring Security after successfully exchanging the OAuth2
 * authorization code for an access token.
 *
 * <p>Spring calls loadUser() with the provider's user info. We extract the identity, then either:
 * A) Find the existing user (returning OAuth2 user) → update if needed B) Create a new user (first
 * OAuth2 login) → ACTIVE immediately C) Reject (email already registered as LOCAL) → conflict error
 *
 * <p>The returned OAuth2User is passed to OAuth2SuccessHandler. We attach our domain User to it so
 * the handler doesn't need another DB lookup.
 *
 * <p>Extends DefaultOAuth2UserService — we delegate the actual HTTP call to Google/GitHub's
 * userinfo endpoint to the parent, then intercept the result to apply our domain logic.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OAuth2UserService extends DefaultOAuth2UserService {

  private final UserRepository userRepository;

  @Override
  @Transactional
  public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {

    // ── Step 1: Delegate to Spring to call provider's userinfo endpoint ──
    OAuth2User oAuth2User = super.loadUser(userRequest);
    /*
     * super.loadUser() makes the HTTP call to Google/GitHub's
     * userinfo endpoint using the access token Spring already obtained.
     * Returns the raw attribute map from the provider.
     */

    // ── Step 2: Identify the provider ─────────────────────────
    String registrationId = userRequest.getClientRegistration().getRegistrationId();
    /*
     * registrationId = "google" or "github" —
     * matches the key in application.yml:
     *   spring.security.oauth2.client.registration.google
     */

    AuthProvider provider = resolveProvider(registrationId);

    // ── Step 3: Normalize provider-specific attributes ─────────
    OAuth2UserInfo userInfo = resolveUserInfo(provider, oAuth2User.getAttributes());

    log.info(LogMessages.AUTH.OAUTH2_LOGIN_START(provider.name(), userInfo.getEmail()));

    // ── Step 4: Find or create the user ───────────────────────
    User user = findOrCreateUser(provider, userInfo);

    /*
     * Wrap our domain User + Spring's OAuth2User together.
     * OAuth2SuccessHandler receives this object and can access
     * the domain User via principal.getDomainUser()
     * without any additional DB call.
     */
    return new DomainOAuth2User(oAuth2User, user);
  }

  // ═══════════════════════════════════════════════════════════════
  // CORE LOGIC
  // ═══════════════════════════════════════════════════════════════

  private User findOrCreateUser(AuthProvider provider, OAuth2UserInfo userInfo) {

    // ── Primary lookup: by provider + providerId ───────────────
    return userRepository
        .findByAuthProviderAndProviderId(provider, userInfo.getId())
        .map(existingUser -> updateExistingOAuth2User(existingUser, userInfo))
        /*
         * WHY look up by provider + providerId first (not email)?
         *
         * providerId is immutable — never changes.
         * Email can change on the provider side.
         * If a user changes their Google email, their providerId
         * stays the same — we still find them correctly.
         *
         * Email-first lookup would create a duplicate account
         * if the user's Google email changed.
         */
        .orElseGet(() -> handleNewOAuth2User(provider, userInfo));
  }

  /**
   * Updates a returning OAuth2 user's profile if it changed on the provider.
   *
   * <p>Example: user updated their Google profile photo. Next time they log in with Google, we sync
   * the new photo.
   *
   * <p>We only update fields the provider owns: - photo (provider profile picture) We do NOT
   * update: name, email — user may have changed these in our system.
   */
  private User updateExistingOAuth2User(User existingUser, OAuth2UserInfo userInfo) {

    log.info(
        LogMessages.AUTH.OAUTH2_USER_FOUND(
            existingUser.getAuthProvider().name(), existingUser.getId()));

    boolean changed = false;

    if (userInfo.getPhotoUrl() != null && !userInfo.getPhotoUrl().equals(existingUser.getPhoto())) {
      existingUser.setPhoto(userInfo.getPhotoUrl());
      changed = true;
    }

    if (changed) {
      return userRepository.save(existingUser);
    }
    return existingUser;
  }

  /**
   * Handles a user we've never seen before via OAuth2.
   *
   * <p>Two sub-cases: 1. Email is genuinely new → create ACTIVE account 2. Email exists as LOCAL →
   * conflict, reject with helpful message
   */
  private User handleNewOAuth2User(AuthProvider provider, OAuth2UserInfo userInfo) {

    // ── Check for email conflict ───────────────────────────────
    userRepository
        .findByEmailForAuth(userInfo.getEmail())
        .ifPresent(
            existingUser -> {
              /*
               * Email exists but belongs to a LOCAL (or different OAuth2) account.
               *
               * This fires when:
               *   "I registered with email+password, now I'm trying Google"
               *
               * We do NOT auto-link. See strategy discussion from our planning
               * session — auto-linking is a security risk.
               *
               * We give a clear actionable error message:
               *   "This email is registered with password login.
               *    Log in with your password, then link Google in settings."
               *
               * This is intentionally NOT a generic error:
               *   - The user already knows their email is registered
               *     (they typed it into Google — they know it's their email)
               *   - A helpful message prevents a support ticket
               *
               * OAuth2AuthenticationException → Spring catches it
               * → calls OAuth2FailureHandler → we redirect with error message
               */
              log.warn(
                  LogMessages.AUTH.OAUTH2_EMAIL_CONFLICT(
                      userInfo.getEmail(), existingUser.getAuthProvider().name()));
              throw new OAuth2AuthenticationException(
                  "email_conflict:" + existingUser.getAuthProvider().name());
              /*
               * WHY embed the provider in the error code?
               * OAuth2FailureHandler can extract it and give a
               * provider-specific message to the frontend:
               * "This email uses LOCAL login" vs "uses GITHUB login"
               */
            });

    // ── Create new OAuth2 user ─────────────────────────────────
    User newUser = buildOAuth2User(provider, userInfo);

    try {
      newUser.validate();
    } catch (IllegalStateException ex) {
      throw new OAuth2AuthenticationException("validation_failed:" + ex.getMessage());
    }

    User savedUser = userRepository.save(newUser);

    log.info(LogMessages.AUTH.OAUTH2_USER_CREATED(provider.name(), savedUser.getId()));

    return savedUser;
  }

  /**
   * Builds a new User entity from OAuth2 provider data.
   *
   * <p>Key differences from LOCAL registration: status = ACTIVE (provider already verified the
   * email) verified = true (same reason) password = null (no password for OAuth2 users) roles =
   * [PASSENGER] (default — safest starting role)
   *
   * <p>Role assignment for OAuth2 users: We default to ROLE_PASSENGER because: - It's the
   * lowest-privilege role - We can't ask for role during OAuth2 flow (no form) - Users can request
   * role changes through the app - Admins can promote users after identity verification
   *
   * <p>An alternative: after OAuth2 success, redirect to a "complete your profile" page where they
   * choose their role. We keep it simple for now.
   */
  private User buildOAuth2User(AuthProvider provider, OAuth2UserInfo userInfo) {
    return User.builder()
        .name(userInfo.getFirstName())
        .lastname(userInfo.getLastName())
        .email(userInfo.getEmail())
        .photo(userInfo.getPhotoUrl())
        .authProvider(provider)
        .providerId(userInfo.getId())
        // ── Security-enforced for OAuth2 ──────────────────────
        .password(null)
        .status(UserStatus.ACTIVE)
        .verified(true)
        // ── Default role — safest starting point ─────────────
        .roles(Set.of(Role.ROLE_PASSENGER))
        // ── Required fields — placeholders ───────────────────
        .cin("OAUTH2-" + userInfo.getId())
        /*
         * CIN is marked unique + required in our schema.
         * OAuth2 users don't have CINs.
         *
         * We currently generate a unique placeholder,
         * later we'll prompt the user for CIN on first OAuth login.
         *
         * We use a prefixed providerId as placeholder.
         * It's unique (providerId is unique per provider) and
         * clearly synthetic (OAUTH2- prefix makes it identifiable).
         *
         * The user can update their real CIN via profile settings.
         * Until then, the placeholder holds the uniqueness constraint.
         */
        .birthDate(LocalDate.now())
        .phone("")
        .sex(Sex.NOT_SPECIFIED)
        .build();
  }

  // ═══════════════════════════════════════════════════════════════
  // HELPERS
  // ═══════════════════════════════════════════════════════════════

  private AuthProvider resolveProvider(String registrationId) {
    return switch (registrationId.toLowerCase()) {
      case "google" -> AuthProvider.GOOGLE;
      case "github" -> AuthProvider.GITHUB;
      default ->
          throw new OAuth2AuthenticationException("Unsupported OAuth2 provider: " + registrationId);
    };
  }

  private OAuth2UserInfo resolveUserInfo(
      AuthProvider provider, java.util.Map<String, Object> attributes) {
    return switch (provider) {
      case GOOGLE -> OAuth2UserInfo.ofGoogle(attributes);
      case GITHUB -> OAuth2UserInfo.ofGithub(attributes);
      default ->
          throw new OAuth2AuthenticationException("No userInfo handler for provider: " + provider);
    };
  }
}
