package com.example.RideConnect.application.port;

import com.example.RideConnect.domain.entity.User;
import com.example.RideConnect.domain.enums.AuthProvider;
import com.example.RideConnect.domain.enums.Role;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface UserRepository {

  // Write Operations
  User save(User user);

  void deleteById(
      UUID id); // This only exists for admin purge operations, we never hard delete instead (status

  // = DELETED)

  // Read Operations
  Optional<User> findById(UUID id);

  Optional<User> findByEmail(String email);

  Optional<User> findByCin(String cin);

  Page<User> findAll(Pageable page);

  List<User> findAllByRole(Role role);

  // Existence check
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

  /**
   * Finds a user by email specifically for authentication purposes.
   *
   * <p>WHY a separate method from the existing findByEmail()?
   *
   * <p>Functionally identical at the JPA level — both load the full User. The distinction is
   * SEMANTIC and important for two reasons:
   *
   * <p>1. Readability: when you see findByEmailForAuth() in AuthService, you immediately know it's
   * in a security-sensitive context. findByEmail() in UserService is a general lookup.
   *
   * <p>2. Future-proofing: if you add field-level encryption or column-level security to sensitive
   * fields, you might want the auth path to bypass certain filters the general path uses. Having a
   * separate method gives you that control point.
   *
   * <p>Called by: AuthService.login() only.
   */
  Optional<User> findByEmailForAuth(String email);

  Optional<User> findByVerificationTokenHash(String tokenHash);
}
