package com.example.RideConnect.infrastructure.persistence;

import com.example.RideConnect.domain.entity.User;
import com.example.RideConnect.domain.enums.AuthProvider;
import com.example.RideConnect.domain.enums.Role;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * SpringDataUserRepository — the raw Spring Data JPA interface.
 *
 * <p>VISIBILITY RULE: This interface is package-private by intention. Only JpaUserRepository (in
 * the same package) can use it. Nothing outside the persistence package should ever import this.
 *
 * <p>Spring Data generates implementations for all these methods at startup via its query
 * derivation mechanism.
 */
interface SpringDataUserRepository extends JpaRepository<User, UUID> {

  @Query(
      """
    select u from RefreshToken t join t.user u
    where t.tokenId = :tokenId and u.id = :userId and t.revoked = false and t.expiresAt > :now
    """)
  Optional<User> findSessionUser(
      @Param("userId") UUID userId,
      @Param("tokenId") String tokenId,
      @Param("now") LocalDateTime now);

  Optional<User> findByEmail(String email);

  @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
  Optional<User> findLockedByEmail(String email);

  @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
  Optional<User> findLockedById(UUID id);

  @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
  @Query(
      "select u from User u where u.id = (select t.user.id from PasswordResetToken t where t.tokenHash = :hash)")
  Optional<User> lockResetOwner(@Param("hash") String hash);

  Optional<User> findByCin(String cin);

  @Query(
      value = "select exists(select 1 from admin_grants where user_id=:id and revoked_at is null)",
      nativeQuery = true)
  boolean hasAdminGrant(@Param("id") UUID id);

  boolean existsByEmail(String email);

  boolean existsByCin(String cin);

  /**
   * Finds all active, verified users with a specific role.
   *
   * <p>WHY @Query here instead of a derived method name?
   *
   * <p>The derived equivalent would be: findAllByRolesContainingAndStatusAndVerified(Role,
   * UserStatus, boolean)
   *
   * <p>That method name is longer than the query itself. When derived names exceed ~4 conditions,
   * use @Query for readability.
   *
   * <p>WHY JPQL and not native SQL? - JPQL is database-agnostic (works with PostgreSQL, MySQL, H2)
   * - Native SQL ties you to one dialect - Use native SQL only for DB-specific features (full-text
   * search, etc.)
   */
  @Query(
      """
        SELECT u FROM User u
        JOIN u.roles r
        WHERE r = :role
          AND u.status = 'ACTIVE'
          AND u.verified = true
        """)
  List<User> findActiveUsersByRole(@Param("role") Role role);

  @Query(
      """
        SELECT u FROM User u
        WHERE u.status != 'DELETED'
        ORDER BY u.createdAt DESC
        """)
  List<User> findAllNonDeleted();

  // Finds a user by their OAuth2 provider enum + provider-specific subject ID.
  Optional<User> findByAuthProviderAndProviderId(AuthProvider authProvider, String providerId);

  @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
  Optional<User> findByVerificationTokenHash(String verificationTokenHash);
}
