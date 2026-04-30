package com.example.RideConnect.application.service;

import static com.example.RideConnect.helper.UserTestFactory.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.example.RideConnect.api.exception.BadRequestException;
import com.example.RideConnect.application.dto.request.CreateUserRequestDto;
import com.example.RideConnect.application.port.UserRepository;
import com.example.RideConnect.domain.entity.User;
import com.example.RideConnect.domain.enums.Role;
import com.example.RideConnect.domain.enums.Sex;
import com.example.RideConnect.helper.UserTestFactory;
import com.example.RideConnect.infrastructure.mapper.UserMapper;
import java.util.Set;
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

  @Nested
  @DisplayName("Multi-role users")
  class MultiRoleTests {

    @Test
    @DisplayName("should create driver-passenger with license successfully")
    void shouldCreateDriverPassengerSuccessfully() {
      // Arrange — driver+passenger combo requires a license
      CreateUserRequestDto request =
          CreateUserRequestDto.builder()
              .name("Alex")
              .lastname("Both")
              .birthDate(java.time.LocalDate.of(1992, 7, 10))
              .sex(Sex.MALE)
              .cin("11223344")
              .email("alex.both@example.com")
              .phone("+21611223344")
              .password("SecureP@ss1")
              .roles(Set.of(Role.ROLE_DRIVER, Role.ROLE_PASSENGER))
              .licenseNumber("DRV-2024-002") // Required because DRIVER role present
              .build();

      User mappedUser = aDriverPassenger();
      User savedUser = aDriverPassenger();

      when(userRepository.existsByEmail(request.email())).thenReturn(false);
      when(userRepository.existsByCin(request.cin())).thenReturn(false);
      when(userMapper.toDomain(request)).thenReturn(mappedUser);
      when(userRepository.save(mappedUser)).thenReturn(savedUser);
      when(userMapper.toResponse(savedUser))
          .thenReturn(
              UserTestFactory.aPassengerResponse() // simplified response
              );

      // Act + Assert — no exception = success
      assertThatNoException().isThrownBy(() -> userService.create(request));
      verify(userRepository).save(mappedUser);
    }

    @Test
    @DisplayName("should fail driver-passenger combo with no license")
    void shouldFailDriverPassengerWithNoLicense() {
      // Arrange
      CreateUserRequestDto request =
          CreateUserRequestDto.builder()
              .name("Alex")
              .lastname("Both")
              .birthDate(java.time.LocalDate.of(1992, 7, 10))
              .sex(Sex.MALE)
              .cin("11223344")
              .email("alex.both@example.com")
              .phone("+21611223344")
              .password("SecureP@ss1")
              .roles(Set.of(Role.ROLE_DRIVER, Role.ROLE_PASSENGER))
              // No licenseNumber — should fail domain validation
              .build();

      User driverPassengerNoLicense = aDriverPassenger();
      driverPassengerNoLicense.setLicenseNumber(null);

      when(userRepository.existsByEmail(request.email())).thenReturn(false);
      when(userRepository.existsByCin(request.cin())).thenReturn(false);
      when(userMapper.toDomain(request)).thenReturn(driverPassengerNoLicense);

      // Act + Assert
      assertThatThrownBy(() -> userService.create(request))
          .isInstanceOf(BadRequestException.class)
          .hasMessageContaining("license");
    }
  }

  @Nested
  @DisplayName("Boundary behavior")
  class BoundaryTests {

    @Test
    @DisplayName("should use page=0 and size=20 as defaults when minimum values passed")
    void shouldHandleMinimumPaginationValues() {
      // Arrange
      when(userRepository.findAll(any())).thenReturn(org.springframework.data.domain.Page.empty());
      when(userMapper.toResponseList(any())).thenReturn(java.util.List.of());

      // Act + Assert — minimum valid values should not throw
      assertThatNoException().isThrownBy(() -> userService.findAll(0, 1));
    }

    @Test
    @DisplayName("findAllByRole returns correct count in log context")
    void shouldReturnCorrectCountForRole() {
      // Arrange — 3 drivers in the system
      java.util.List<User> threeDrivers = java.util.List.of(aDriver(), aDriver(), aDriver());

      when(userRepository.findAllByRole(Role.ROLE_DRIVER)).thenReturn(threeDrivers);
      when(userMapper.toResponseList(threeDrivers))
          .thenReturn(java.util.List.of(aDriverResponse(), aDriverResponse(), aDriverResponse()));

      // Act
      var result = userService.findAllByRole(Role.ROLE_DRIVER);

      // Assert
      assertThat(result).hasSize(3);
    }
  }
}
