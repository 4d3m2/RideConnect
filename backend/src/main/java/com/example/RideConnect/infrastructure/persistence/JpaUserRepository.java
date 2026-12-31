package com.example.RideConnect.infrastructure.persistence;

import com.example.RideConnect.application.port.UserRepository;
import com.example.RideConnect.domain.entity.User;
import com.example.RideConnect.domain.enums.AuthProvider;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.postgresql.util.PSQLException;
import org.postgresql.util.PSQLState;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.stereotype.Repository;

/**
 * JpaUserRepository — the Spring Data implementation of UserRepository.
 *
 * <p>This class lives in the INFRASTRUCTURE layer for good reason: - It knows about Spring Data JPA
 * - It knows about database queries - It is the ONLY class that talks to the database for user data
 *
 * <p>Design: We use COMPOSITION over inheritance here. Instead of "implements JpaRepository" (which
 * would expose 30+ methods to the rest of the app), we inject SpringDataUserRepository privately
 * and delegate only the methods our domain interface defines.
 *
 * <p>This means our service layer can NEVER accidentally call saveAndFlush(), deleteAllInBatch(),
 * or other JPA-specific operations.
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class JpaUserRepository implements UserRepository {

  private final SpringDataUserRepository springDataRepo;

  // Write Operations
  @Override
  public User save(User user) {
    return springDataRepo.save(user);
  }

  @Override
  public boolean isRegistrationConflict(RuntimeException failure) {
    // Flush and commit use different wrappers. Match V1 metadata, never error text or values.
    if (!(NestedExceptionUtils.getMostSpecificCause(failure) instanceof PSQLException sql)
        || !PSQLState.UNIQUE_VIOLATION.getState().equals(sql.getSQLState())) return false;
    var error = sql.getServerErrorMessage();
    return error != null
        && "users".equals(error.getTable())
        && ("idx_user_email".equals(error.getConstraint())
            || "ukka6m8ghsr7vna1ti6lftwww8o".equals(error.getConstraint()));
  }

  @Override
  public void deleteById(UUID id) {
    springDataRepo.deleteById(id);
  }

  @Override
  public Optional<User> findSessionUser(UUID userId, String tokenId) {
    return springDataRepo.findSessionUser(userId, tokenId, LocalDateTime.now());
  }

  // Read Operations
  @Override
  public Optional<User> findById(UUID id) {
    return springDataRepo.findById(id);
  }

  @Override
  public Optional<User> findByEmail(String email) {
    return springDataRepo.findByEmail(email);
  }

  @Override
  public Optional<User> findByCin(String cin) {
    return springDataRepo.findByCin(cin);
  }

  // Existence checks
  @Override
  public boolean hasAdminGrant(UUID id) {
    return springDataRepo.hasAdminGrant(id);
  }

  @Override
  public boolean existsByEmail(String email) {
    return springDataRepo.existsByEmail(email);
  }

  @Override
  public boolean existsByCin(String cin) {
    return springDataRepo.existsByCin(cin);
  }

  @Override
  public Optional<User> findByAuthProviderAndProviderId(AuthProvider provider, String providerId) {
    return springDataRepo.findByAuthProviderAndProviderId(provider, providerId);
  }

  @Override
  public Optional<User> findByEmailForAuth(String email) {
    return springDataRepo.findLockedByEmail(email);
  }

  @Override
  public Optional<User> lockAccount(UUID id) {
    return springDataRepo.findLockedById(id);
  }

  @Override
  public Optional<User> lockResetOwner(String hash) {
    return springDataRepo.lockResetOwner(hash);
  }

  @Override
  public Optional<User> findByVerificationTokenHash(String tokenHash) {
    return springDataRepo.findByVerificationTokenHash(tokenHash);
  }
}
