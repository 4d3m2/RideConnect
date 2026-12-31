package com.example.RideConnect.application.port;

import com.example.RideConnect.domain.entity.User;
import com.example.RideConnect.domain.enums.AuthProvider;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository {

  // Write Operations
  User save(User user);

  /** Recognize only email and CIN uniqueness failures after a registration rollback. */
  boolean isRegistrationConflict(RuntimeException failure);

  void deleteById(
      UUID id); // This only exists for admin purge operations, we never hard delete instead (status

  // = DELETED)

  // Read Operations
  Optional<User> findById(UUID id);

  Optional<User> lockAccount(UUID id);

  Optional<User> lockResetOwner(String hash);

  Optional<User> findSessionUser(UUID userId, String tokenId);

  Optional<User> findByEmail(String email);

  Optional<User> findByCin(String cin);

  // Existence check
  boolean hasAdminGrant(UUID id);

  boolean existsByEmail(String email);

  boolean existsByCin(String cin);

  /**
   * Finds a user by their OAuth2 provider and provider-specific ID.
   *
   * <p>Called by: OAuth2UserService on every OAuth2 login.
   *
   * <p>WHY both provider AND providerId?
   *
   * <p>providerId alone is not globally unique. GitHub user #12345 and Google user #12345 are
   * different people. The combination (GOOGLE, "109284756839203847562") is globally unique.
   *
   * <p>This is the PRIMARY lookup for returning OAuth2 users — more reliable than email because: -
   * providerId is immutable (never changes) - Email can be changed on the provider side
   */
  Optional<User> findByAuthProviderAndProviderId(AuthProvider provider, String providerId);

  /** Locks the account through credential verification or reset issuance. */
  Optional<User> findByEmailForAuth(String email);

  Optional<User> findByVerificationTokenHash(String tokenHash);
}
