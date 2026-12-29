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

/** Accept verified Google identities and match returning users by provider subject. */
@Slf4j
@Service
@RequiredArgsConstructor
public class OAuth2UserService extends DefaultOAuth2UserService {

  private final UserRepository userRepository;

  @Override
  @Transactional
  public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {

    OAuth2User identity = super.loadUser(userRequest);
    String registration = userRequest.getClientRegistration().getRegistrationId();
    if (!"google".equals(registration)) {
      throw new OAuth2AuthenticationException("unsupported_provider");
    }
    OAuth2UserInfo userInfo = OAuth2UserInfo.ofGoogle(identity.getAttributes());
    if (!Boolean.TRUE.equals(identity.getAttribute("email_verified"))
        || userInfo.getEmail() == null
        || userInfo.getEmail().isBlank()
        || userInfo.getId() == null
        || userInfo.getId().isBlank()) {
      throw new OAuth2AuthenticationException("unverified_identity");
    }
    User user = findOrCreateUser(AuthProvider.GOOGLE, userInfo);
    return new DomainOAuth2User(identity, user);
  }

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

  private User handleNewOAuth2User(AuthProvider provider, OAuth2UserInfo userInfo) {
    // Never link a different identity by email or disclose the original provider.
    if (userRepository.findByEmailForAuth(userInfo.getEmail()).isPresent()) {
      throw new OAuth2AuthenticationException("email_conflict");
    }

    // ── Create new OAuth2 user ─────────────────────────────────
    User newUser = buildOAuth2User(provider, userInfo);

    try {
      newUser.validate();
    } catch (IllegalStateException ex) {
      throw new OAuth2AuthenticationException("validation_failed");
    }

    User savedUser = userRepository.save(newUser);

    log.info(LogMessages.AUTH.OAUTH2_USER_CREATED(provider.name(), savedUser.getId()));

    return savedUser;
  }

  /** Start as a passenger. Only the owner can complete the missing profile fields. */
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
}
