package com.example.RideConnect.application.service;

import static com.example.RideConnect.helper.UserTestFactory.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.example.RideConnect.api.exception.BadRequestException;
import com.example.RideConnect.api.exception.UserNotFoundException;
import com.example.RideConnect.application.dto.request.CreateUserRequestDto;
import com.example.RideConnect.application.dto.request.UpdateUserRequestDto;
import com.example.RideConnect.application.dto.response.PageResponse;
import com.example.RideConnect.application.dto.response.UserResponseDto;
import com.example.RideConnect.application.port.UserRepository;
import com.example.RideConnect.domain.entity.User;
import com.example.RideConnect.domain.enums.Role;
import com.example.RideConnect.domain.enums.UserStatus;
import com.example.RideConnect.infrastructure.mapper.UserMapper;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;

/**
 * UserServiceTest — unit tests for the application layer.
 *
 * <p>Framework: JUnit 5 + Mockito + AssertJ JUnit 5 → test lifecycle (@Test, @BeforeEach, nested
 * classes) Mockito → mock collaborators, verify interactions AssertJ → fluent, readable assertions
 *
 * <p>Pattern: Arrange → Act → Assert (AAA) Arrange: set up mocks and inputs Act: call the method
 * under test Assert: verify the outcome @ExtendWith(MockitoExtension.class): Activates Mockito
 * annotations (@Mock, @InjectMocks). Does NOT start a Spring context — tests are pure Java. This is
 * what makes them run in milliseconds, not seconds.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("UserService")
class UserServiceTest {

  // ── Mocks — fake implementations injected into the service ─────
  @Mock private UserRepository userRepository;
  @Mock private UserMapper userMapper;

  // ── System Under Test — real instance with mocked dependencies ──
  @InjectMocks private UserService userService;

  /*
   * @InjectMocks creates a REAL UserService instance.
   * Mockito injects the @Mock fields into it via constructor injection.
   * The service runs real code — but calls fakes instead of real DB/mapper.
   *
   * This means: we test the service's LOGIC, not its dependencies.
   */

  // ═══════════════════════════════════════════════════════════════
  // CREATE TESTS
  // ═══════════════════════════════════════════════════════════════

  @Nested
  @DisplayName("create()")
  class CreateTests {

    private CreateUserRequestDto validPassengerRequest;
    private User mappedUser;
    private User savedUser;
    private UserResponseDto expectedResponse;

    @BeforeEach
    void setUp() {
      validPassengerRequest = aCreatePassengerRequest();
      mappedUser = aPassenger();
      savedUser = aPassenger();
      expectedResponse = aPassengerResponse();
    }

    @Test
    @DisplayName("should create a passenger successfully")
    void shouldCreatePassengerSuccessfully() {
      // ── Arrange ───────────────────────────────────────────
      when(userRepository.existsByEmail(validPassengerRequest.email())).thenReturn(false);
      when(userRepository.existsByCin(validPassengerRequest.cin())).thenReturn(false);
      when(userMapper.toDomain(validPassengerRequest)).thenReturn(mappedUser);
      when(userRepository.save(mappedUser)).thenReturn(savedUser);
      when(userMapper.toResponse(savedUser)).thenReturn(expectedResponse);

      // ── Act ───────────────────────────────────────────────
      UserResponseDto result = userService.create(validPassengerRequest);

      // ── Assert ────────────────────────────────────────────
      assertThat(result).isNotNull();
      assertThat(result.id()).isEqualTo(PASSENGER_ID);
      assertThat(result.email()).isEqualTo("john.doe@example.com");
      assertThat(result.roles()).containsExactly(Role.ROLE_PASSENGER);

      /*
       * WHY verify() in addition to assertThat()?
       *
       * assertThat() checks the RETURN VALUE — what came back.
       * verify() checks the INTERACTION — what was called.
       *
       * Without verify(save), a bug that returns a hardcoded
       * response without saving would pass the assertThat() check.
       * verify() catches that class of bug.
       */
      verify(userRepository).save(mappedUser);
      verify(userMapper).toResponse(savedUser);
    }

    @Test
    @DisplayName("should create a driver with license number successfully")
    void shouldCreateDriverSuccessfully() {
      // Arrange
      CreateUserRequestDto driverRequest = aCreateDriverRequest();
      User mappedDriver = aDriver();
      User savedDriver = aDriver();
      UserResponseDto driverResponse = aDriverResponse();

      when(userRepository.existsByEmail(driverRequest.email())).thenReturn(false);
      when(userRepository.existsByCin(driverRequest.cin())).thenReturn(false);
      when(userMapper.toDomain(driverRequest)).thenReturn(mappedDriver);
      when(userRepository.save(mappedDriver)).thenReturn(savedDriver);
      when(userMapper.toResponse(savedDriver)).thenReturn(driverResponse);

      // Act
      UserResponseDto result = userService.create(driverRequest);

      // Assert
      assertThat(result.licenseNumber()).isEqualTo("DRV-2024-001");
      assertThat(result.roles()).containsExactly(Role.ROLE_DRIVER);
      verify(userRepository).save(mappedDriver);
    }

    @Test
    @DisplayName("should throw BadRequestException when email already exists")
    void shouldThrowWhenEmailAlreadyExists() {
      // Arrange
      when(userRepository.existsByEmail(validPassengerRequest.email()))
          .thenReturn(true); // ← email exists

      // Act + Assert
      assertThatThrownBy(() -> userService.create(validPassengerRequest))
          .isInstanceOf(BadRequestException.class)
          .hasMessageContaining(validPassengerRequest.email());

      /*
       * Verify the fast-fail behavior:
       * Once duplicate email is detected, we should NOT:
       *   - check CIN (wasted work)
       *   - call the mapper (wasted BCrypt hash)
       *   - call save (would fail anyway)
       */
      verify(userRepository, never()).existsByCin(any());
      verify(userMapper, never()).toDomain(any());
      verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("should throw BadRequestException when CIN already exists")
    void shouldThrowWhenCinAlreadyExists() {
      // Arrange
      when(userRepository.existsByEmail(validPassengerRequest.email())).thenReturn(false);
      when(userRepository.existsByCin(validPassengerRequest.cin()))
          .thenReturn(true); // ← CIN exists

      // Act + Assert
      assertThatThrownBy(() -> userService.create(validPassengerRequest))
          .isInstanceOf(BadRequestException.class)
          .hasMessageContaining(validPassengerRequest.cin());

      // Mapper and save should never be reached
      verify(userMapper, never()).toDomain(any());
      verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("should throw BadRequestException when driver has no license number")
    void shouldThrowWhenDriverHasNoLicense() {
      // Arrange
      CreateUserRequestDto noLicenseRequest = aCreateDriverRequestWithoutLicense();

      /*
       * The mapper returns a driver entity without a license number.
       * When user.validate() runs inside the service, the domain
       * throws IllegalStateException.
       * The service catches it and throws BadRequestException.
       *
       * This test verifies that the service correctly translates
       * domain exceptions into API exceptions — a critical bridge.
       */
      User driverWithoutLicense = aDriver();
      driverWithoutLicense.setLicenseNumber(null); // No license

      when(userRepository.existsByEmail(noLicenseRequest.email())).thenReturn(false);
      when(userRepository.existsByCin(noLicenseRequest.cin())).thenReturn(false);
      when(userMapper.toDomain(noLicenseRequest)).thenReturn(driverWithoutLicense);

      // Act + Assert
      assertThatThrownBy(() -> userService.create(noLicenseRequest))
          .isInstanceOf(BadRequestException.class)
          .hasMessageContaining("license");

      // Domain rejected it — save should never be called
      verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("should throw BadRequestException when admin has no salary")
    void shouldThrowWhenAdminHasNoSalary() {
      // Arrange
      CreateUserRequestDto adminRequest = aCreateAdminRequest();

      User adminWithoutSalary = anAdmin();
      adminWithoutSalary.setSalary(null); // No salary

      when(userRepository.existsByEmail(adminRequest.email())).thenReturn(false);
      when(userRepository.existsByCin(adminRequest.cin())).thenReturn(false);
      when(userMapper.toDomain(adminRequest)).thenReturn(adminWithoutSalary);

      // Act + Assert
      assertThatThrownBy(() -> userService.create(adminRequest))
          .isInstanceOf(BadRequestException.class)
          .hasMessageContaining("salary");

      verify(userRepository, never()).save(any());
    }
  }

  // ═══════════════════════════════════════════════════════════════
  // FIND ONE TESTS
  // ═══════════════════════════════════════════════════════════════

  @Nested
  @DisplayName("findOne()")
  class FindOneTests {

    @Test
    @DisplayName("should return user when found by ID")
    void shouldReturnUserWhenFound() {
      // Arrange
      User passenger = aPassenger();
      UserResponseDto dto = aPassengerResponse();

      when(userRepository.findById(PASSENGER_ID)).thenReturn(Optional.of(passenger));
      when(userMapper.toResponse(passenger)).thenReturn(dto);

      // Act
      UserResponseDto result = userService.findOne(PASSENGER_ID);

      // Assert
      assertThat(result).isNotNull();
      assertThat(result.id()).isEqualTo(PASSENGER_ID);
      assertThat(result.email()).isEqualTo("john.doe@example.com");

      verify(userRepository).findById(PASSENGER_ID);
      verify(userMapper).toResponse(passenger);
    }

    @Test
    @DisplayName("should throw UserNotFoundException when user does not exist")
    void shouldThrowWhenUserNotFound() {
      // Arrange
      when(userRepository.findById(UNKNOWN_ID)).thenReturn(Optional.empty());

      // Act + Assert
      assertThatThrownBy(() -> userService.findOne(UNKNOWN_ID))
          .isInstanceOf(UserNotFoundException.class)
          .hasMessageContaining(UNKNOWN_ID.toString());

      /*
       * When not found, mapper should never be called.
       * There's nothing to map.
       * This verifies the early exit works correctly.
       */
      verify(userMapper, never()).toResponse(any());
    }
  }

  // ═══════════════════════════════════════════════════════════════
  // FIND ALL TESTS
  // ═══════════════════════════════════════════════════════════════

  @Nested
  @DisplayName("findAll()")
  class FindAllTests {

    @Test
    @DisplayName("should return paginated users")
    void shouldReturnPaginatedUsers() {
      // Arrange
      List<User> users = List.of(aPassenger(), aDriver());
      List<UserResponseDto> dtos = List.of(aPassengerResponse(), aDriverResponse());

      Page<User> userPage =
          new PageImpl<>(
              users,
              PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "createdAt")),
              2L // total elements
              );

      when(userRepository.findAll(any(Pageable.class))).thenReturn(userPage);
      when(userMapper.toResponseList(users)).thenReturn(dtos);

      // Act
      PageResponse<UserResponseDto> result = userService.findAll(0, 20);

      // Assert
      assertThat(result).isNotNull();
      assertThat(result.content()).hasSize(2);
      assertThat(result.totalElements()).isEqualTo(2L);
      assertThat(result.page()).isEqualTo(0);
      assertThat(result.last()).isTrue();
    }

    @Test
    @DisplayName("should cap page size at 100")
    void shouldCapPageSizeAt100() {
      // Arrange
      Page<User> emptyPage = Page.empty();
      when(userRepository.findAll(any(Pageable.class))).thenReturn(emptyPage);
      when(userMapper.toResponseList(any())).thenReturn(List.of());

      // Act
      userService.findAll(0, 999); // Requests 999 — should be capped at 100

      // Assert — capture what Pageable was actually passed to the repository
      var pageableCaptor = org.mockito.ArgumentCaptor.forClass(Pageable.class);
      verify(userRepository).findAll(pageableCaptor.capture());

      Pageable capturedPageable = pageableCaptor.getValue();
      assertThat(capturedPageable.getPageSize())
          .isEqualTo(100) // ← Capped, not 999
          .isLessThanOrEqualTo(100);
    }

    @Test
    @DisplayName("should return empty page when no users exist")
    void shouldReturnEmptyPageWhenNoUsers() {
      // Arrange
      when(userRepository.findAll(any(Pageable.class))).thenReturn(Page.empty());
      when(userMapper.toResponseList(any())).thenReturn(List.of());

      // Act
      PageResponse<UserResponseDto> result = userService.findAll(0, 20);

      // Assert
      assertThat(result.content()).isEmpty();
      assertThat(result.totalElements()).isZero();
    }
  }

  // ═══════════════════════════════════════════════════════════════
  // UPDATE TESTS
  // ═══════════════════════════════════════════════════════════════

  @Nested
  @DisplayName("update()")
  class UpdateTests {

    @Test
    @DisplayName("should update user successfully")
    void shouldUpdateUserSuccessfully() {
      // Arrange
      UpdateUserRequestDto updateRequest = anUpdateRequest();
      User existingUser = aPassenger();
      User savedUser = aPassenger();
      savedUser.setName("Jonathan"); // Simulate what applyUpdate does

      UserResponseDto updatedResponse =
          new UserResponseDto(
              PASSENGER_ID,
              "Jonathan",
              "Doe",
              existingUser.getBirthDate(),
              existingUser.getAge(),
              existingUser.getSex(),
              "789 Updated Ave",
              existingUser.getEmail(),
              "+21699999999",
              null,
              true,
              UserStatus.ACTIVE,
              existingUser.getRoles(),
              existingUser.getRating(),
              null,
              null,
              existingUser.getCreatedAt(),
              existingUser.getUpdatedAt());

      when(userRepository.findById(PASSENGER_ID)).thenReturn(Optional.of(existingUser));
      // applyUpdate mutates existingUser and calls validate() internally
      /*
       * WHY doNothing() and not when()?
       *
       * applyUpdate() returns void — you can't chain .thenReturn() on void.
       * doNothing() explicitly says: "when this is called, do nothing."
       * This is the correct Mockito pattern for void methods.
       *
       * The real applyUpdate() would mutate existingUser.
       * In this test we just verify the service CALLS it correctly.
       */
      when(userRepository.save(existingUser)).thenReturn(savedUser);
      when(userMapper.toResponse(savedUser)).thenReturn(updatedResponse);

      // Act
      UserResponseDto result = userService.update(PASSENGER_ID, updateRequest);

      // Assert
      assertThat(result.name()).isEqualTo("Jonathan");
      assertThat(result.address()).isEqualTo("789 Updated Ave");

      verify(userMapper).applyUpdate(existingUser, updateRequest);
      verify(userRepository).save(existingUser);
    }

    @Test
    @DisplayName("should throw UserNotFoundException when updating non-existent user")
    void shouldThrowWhenUpdatingNonExistentUser() {
      // Arrange
      when(userRepository.findById(UNKNOWN_ID)).thenReturn(Optional.empty());

      // Act + Assert
      assertThatThrownBy(() -> userService.update(UNKNOWN_ID, anUpdateRequest()))
          .isInstanceOf(UserNotFoundException.class)
          .hasMessageContaining(UNKNOWN_ID.toString());

      // If user doesn't exist, nothing else should run
      verify(userMapper, never()).applyUpdate(any(), any());
      verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("should throw BadRequestException when updating a deleted user")
    void shouldThrowWhenUpdatingDeletedUser() {
      // Arrange
      User deletedUser = aDeletedUser();
      when(userRepository.findById(PASSENGER_ID)).thenReturn(Optional.of(deletedUser));

      // Act + Assert
      /*
       * guardMutable() inside the service calls domain's guardNotDeleted().
       * The domain throws IllegalStateException.
       * The service catches it and throws BadRequestException.
       * This test verifies that entire chain works.
       */
      assertThatThrownBy(() -> userService.update(PASSENGER_ID, anUpdateRequest()))
          .isInstanceOf(BadRequestException.class)
          .hasMessageContaining("deleted");

      verify(userRepository, never()).save(any());
    }
  }

  // ═══════════════════════════════════════════════════════════════
  // DELETE TESTS
  // ═══════════════════════════════════════════════════════════════

  @Nested
  @DisplayName("delete()")
  class DeleteTests {

    @Test
    @DisplayName("should soft-delete user successfully")
    void shouldSoftDeleteSuccessfully() {
      // Arrange
      User activeUser = aPassenger(); // status = ACTIVE
      when(userRepository.findById(PASSENGER_ID)).thenReturn(Optional.of(activeUser));
      when(userRepository.save(activeUser)).thenReturn(activeUser);

      // Act
      userService.delete(PASSENGER_ID);

      // Assert — verify status was changed to DELETED
      assertThat(activeUser.getStatus()).isEqualTo(UserStatus.DELETED);
      assertThat(activeUser.isVerified()).isFalse();

      /*
       * WHY assert on activeUser directly?
       *
       * applyUpdate() mutates the entity in place (PATCH semantics).
       * delete() does the same — sets status on the loaded entity.
       * Since the mock returns the same instance we track,
       * we can assert on the instance's state directly.
       *
       * This is a precise test: not just "save was called",
       * but "save was called WITH the entity in DELETED state".
       */
      verify(userRepository).save(activeUser);
    }

    @Test
    @DisplayName("should throw UserNotFoundException when deleting non-existent user")
    void shouldThrowWhenDeletingNonExistentUser() {
      // Arrange
      when(userRepository.findById(UNKNOWN_ID)).thenReturn(Optional.empty());

      // Act + Assert
      assertThatThrownBy(() -> userService.delete(UNKNOWN_ID))
          .isInstanceOf(UserNotFoundException.class);

      verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("should throw BadRequestException when deleting already-deleted user")
    void shouldThrowWhenDeletingAlreadyDeletedUser() {
      // Arrange
      User alreadyDeleted = aDeletedUser(); // status = DELETED
      when(userRepository.findById(PASSENGER_ID)).thenReturn(Optional.of(alreadyDeleted));

      // Act + Assert
      assertThatThrownBy(() -> userService.delete(PASSENGER_ID))
          .isInstanceOf(BadRequestException.class)
          .hasMessageContaining("deleted");

      // The already-deleted user should not be saved again
      verify(userRepository, never()).save(any());
    }
  }

  // ═══════════════════════════════════════════════════════════════
  // FIND BY ROLE TESTS
  // ═══════════════════════════════════════════════════════════════

  @Nested
  @DisplayName("findAllByRole()")
  class FindAllByRoleTests {

    @Test
    @DisplayName("should return all drivers")
    void shouldReturnAllDrivers() {
      // Arrange
      List<User> drivers = List.of(aDriver());
      List<UserResponseDto> driverDtos = List.of(aDriverResponse());

      when(userRepository.findAllByRole(Role.ROLE_DRIVER)).thenReturn(drivers);
      when(userMapper.toResponseList(drivers)).thenReturn(driverDtos);

      // Act
      List<UserResponseDto> result = userService.findAllByRole(Role.ROLE_DRIVER);

      // Assert
      assertThat(result).hasSize(1);
      assertThat(result.get(0).roles()).contains(Role.ROLE_DRIVER);
    }

    @Test
    @DisplayName("should return empty list when no users have the role")
    void shouldReturnEmptyListWhenNoUsersWithRole() {
      // Arrange
      when(userRepository.findAllByRole(Role.ROLE_ADMIN)).thenReturn(List.of());
      when(userMapper.toResponseList(List.of())).thenReturn(List.of());

      // Act
      List<UserResponseDto> result = userService.findAllByRole(Role.ROLE_ADMIN);

      // Assert
      assertThat(result).isEmpty();
      // No exception — empty list is a valid successful response
    }
  }
}
