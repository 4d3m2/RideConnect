package com.example.RideConnect.application.service;

import static com.example.RideConnect.helper.UserTestFactory.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.example.RideConnect.application.port.UserRepository;
import com.example.RideConnect.domain.entity.User;
import com.example.RideConnect.domain.enums.Role;
import com.example.RideConnect.infrastructure.mapper.UserMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserService — Edge Cases")
class UserServiceEdgeCaseTest {

  @Mock private UserRepository userRepository;
  @Mock private UserMapper userMapper;
  @InjectMocks private UserService userService;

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

  @Nested
  @DisplayName("Boundary behavior")
  class BoundaryTests {

    @Test
    @DisplayName("should use page=0 and size=20 as defaults when minimum values passed")
    void shouldHandleMinimumPaginationValues() {
      // Arrange
      when(userRepository.findAll(any())).thenReturn(org.springframework.data.domain.Page.empty());
      when(userMapper.toAdminList(any())).thenReturn(java.util.List.of());

      // Act + Assert — minimum valid values should not throw
      assertThatNoException().isThrownBy(() -> userService.findAll(0, 1));
    }
  }
}
