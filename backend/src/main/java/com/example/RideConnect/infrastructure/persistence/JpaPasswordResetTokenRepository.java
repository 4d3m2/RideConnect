package com.example.RideConnect.infrastructure.persistence;

import com.example.RideConnect.application.port.PasswordResetTokenRepository;
import com.example.RideConnect.domain.entity.PasswordResetToken;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JpaPasswordResetTokenRepository implements PasswordResetTokenRepository {

  private final SpringDataPasswordResetTokenRepository springDataRepo;

  @Override
  public PasswordResetToken save(PasswordResetToken token) {
    return springDataRepo.save(token);
  }

  @Override
  public Optional<PasswordResetToken> findValidByHash(String tokenHash) {
    return springDataRepo.findValidByTokenHash(tokenHash, LocalDateTime.now());
  }

  @Override
  public Optional<PasswordResetToken> findByHashIncludingUsed(String tokenHash) {
    return springDataRepo.findByTokenHash(tokenHash);
  }

  @Override
  public long countActiveTokensByUser(UUID userId) {
    return springDataRepo.countActiveByUserId(userId, LocalDateTime.now());
  }

  @Override
  public int deleteExpiredAndUsedBefore(LocalDateTime cutoff) {
    return springDataRepo.deleteOldInactiveTokens(cutoff, LocalDateTime.now());
  }
}
