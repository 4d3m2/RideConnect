package com.example.RideConnect.application.service;

import static com.example.RideConnect.helper.UserTestFactory.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.example.RideConnect.domain.entity.User;
import com.example.RideConnect.domain.enums.Role;
import com.example.RideConnect.domain.enums.UserStatus;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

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
  void licenseOnFileDoesNotRequireDriverRoleToBePreserved() {
    for (String supplied : new String[] {null, "replacement"}) {
      var user = aPassenger();
      user.setProfileComplete(true);
      user.setLicenseNumber("ON-FILE");
      assertThat(user.canAcceptRides()).isFalse();
      user.prepareForRidePublication(supplied);
      assertThat(user.getLicenseNumber()).isEqualTo("ON-FILE");
      assertThat(user.getRoles()).containsExactlyInAnyOrder(Role.ROLE_DRIVER, Role.ROLE_PASSENGER);
    }
  }

  @ParameterizedTest
  @EnumSource(value = UserStatus.class, mode = EnumSource.Mode.EXCLUDE, names = "ACTIVE")
  void inactiveDriversCannotParticipate(UserStatus status) {
    var user = aDriverPassenger();
    user.setProfileComplete(true);
    user.setStatus(status);
    assertThat(user.canAcceptRides()).isFalse();
    assertThatIllegalStateException().isThrownBy(() -> user.prepareForRidePublication(null));
  }

  @Test
  void neitherDriverRoleAloneNorAdminPrivilegesBypassParticipationRules() {
    var driver = aDriver();
    assertThat(driver.canAcceptRides()).isFalse();
    driver.setProfileComplete(true);
    driver.prepareForRidePublication(null);
    assertThat(driver.getRoles()).containsExactlyInAnyOrder(Role.ROLE_DRIVER, Role.ROLE_PASSENGER);
    var user = aPassenger();
    user.setProfileComplete(true);
    user.setRoles(Set.of(Role.ROLE_ADMIN));
    assertThatIllegalStateException().isThrownBy(() -> user.prepareForRidePublication("TEST-01"));
    assertThat(user.getRoles()).containsExactly(Role.ROLE_ADMIN);
    assertThat(user.getLicenseNumber()).isNull();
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
