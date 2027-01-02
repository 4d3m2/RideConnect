package com.example.RideConnect.account.rides;

import com.example.RideConnect.application.port.UserRepository;
import com.example.RideConnect.domain.entity.User;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RideAccounts {
  private final UserRepository accounts;

  public enum DriverEligibility {
    INELIGIBLE,
    LICENSE_REQUIRED,
    LICENSE_ON_FILE,
    DRIVER
  }

  /**
   * Use as the first read of this account in the command transaction, before trip locks.
   * Eligibility does not grant access or replace the session check.
   */
  @Transactional(propagation = Propagation.MANDATORY)
  public DriverEligibility lockForDriving(UUID accountId) {
    return accounts
        .lockAccount(accountId)
        .filter(User::canParticipateInRides)
        .map(
            user -> {
              if (user.canAcceptRides()) return DriverEligibility.DRIVER;
              return user.hasDrivingLicense()
                  ? DriverEligibility.LICENSE_ON_FILE
                  : DriverEligibility.LICENSE_REQUIRED;
            })
        .orElse(DriverEligibility.INELIGIBLE);
  }
}
