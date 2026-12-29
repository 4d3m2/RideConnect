package com.example.RideConnect.application.service;

import static com.example.RideConnect.helper.UserTestFactory.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.example.RideConnect.domain.entity.User;
import com.example.RideConnect.domain.enums.Role;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("UserService — Edge Cases")
class UserServiceEdgeCaseTest {

  @Test
  void firstPublicationAddsDriverAndKeepsPassenger() {
    User user = aPassenger();
    user.setProfileComplete(true);
    user.prepareForRidePublication("  TEST-01  ");
    assertThat(user.getRoles()).containsExactlyInAnyOrder(Role.ROLE_DRIVER, Role.ROLE_PASSENGER);
    assertThat(user.canAcceptRides()).isTrue();
    user.prepareForRidePublication(null);
    user.prepareForRidePublication("replace");
    assertThat(user.getLicenseNumber()).isEqualTo("TEST-01");
  }

  @Test
  void publicationRejectsIncompleteInactiveOrUnlicensedAccountsWithoutChangingRoles() {
    User user = aPassenger();
    assertThatIllegalStateException().isThrownBy(() -> user.prepareForRidePublication("TEST-01"));
    user.setProfileComplete(true);
    for (String license : new String[] {null, "  ", "x".repeat(51)}) {
      assertThatIllegalStateException().isThrownBy(() -> user.prepareForRidePublication(license));
    }
    user.setVerified(false);
    assertThatIllegalStateException().isThrownBy(() -> user.prepareForRidePublication("TEST-01"));
    assertThat(user.getRoles()).containsExactly(Role.ROLE_PASSENGER);
    assertThat(user.getLicenseNumber()).isNull();
  }
}
