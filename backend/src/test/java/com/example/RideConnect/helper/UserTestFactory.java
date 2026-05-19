package com.example.RideConnect.helper;

import com.example.RideConnect.application.dto.request.CreateUserRequestDto;
import com.example.RideConnect.application.dto.request.UpdateUserRequestDto;
import com.example.RideConnect.application.dto.response.UserResponseDto;
import com.example.RideConnect.domain.entity.User;
import com.example.RideConnect.domain.enums.Role;
import com.example.RideConnect.domain.enums.Sex;
import com.example.RideConnect.domain.enums.UserStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

/**
 * UserTestFactory — the single source of truth for test data.
 *
 * <p>Design rules: 1. Every method returns a VALID object by default. Tests that need invalid data
 * start from a valid object and mutate only the specific field under test.
 *
 * <p>2. UUIDs are fixed constants — not random. Random UUIDs make test failures non-reproducible.
 * "Expected id=abc, got id=xyz" is meaningless with random UUIDs.
 *
 * <p>3. Factory methods are named after the scenario they support, not after the object type.
 * aPassenger() vs aDriver() vs anAdmin() — reads like a sentence.
 */
public final class UserTestFactory {

  private UserTestFactory() {}

  // ── Fixed UUIDs — deterministic, reproducible ──────────────────
  public static final UUID PASSENGER_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
  public static final UUID DRIVER_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");
  public static final UUID ADMIN_ID = UUID.fromString("00000000-0000-0000-0000-000000000003");
  public static final UUID UNKNOWN_ID = UUID.fromString("00000000-0000-0000-0000-000000000099");

  // ═══════════════════════════════════════════════════════════════
  // DOMAIN ENTITIES
  // ═══════════════════════════════════════════════════════════════

  public static User aPassenger() {
    return User.builder()
        .id(PASSENGER_ID)
        .name("John")
        .lastname("Doe")
        .birthDate(LocalDate.of(1990, 5, 15))
        .sex(Sex.MALE)
        .cin("12345678")
        .address("123 Main St")
        .email("john.doe@example.com")
        .phone("+21612345678")
        .password("$2a$10$hashedpassword") // Already hashed — never raw in tests
        .roles(Set.of(Role.ROLE_PASSENGER))
        .status(UserStatus.ACTIVE)
        .verified(true)
        .rating(BigDecimal.valueOf(4.8))
        .createdAt(LocalDateTime.of(2024, 1, 1, 10, 0))
        .updatedAt(LocalDateTime.of(2024, 1, 1, 10, 0))
        .build();
  }

  public static User aDriver() {
    return User.builder()
        .id(DRIVER_ID)
        .name("Jane")
        .lastname("Driver")
        .birthDate(LocalDate.of(1988, 3, 20))
        .sex(Sex.FEMALE)
        .cin("87654321")
        .address("456 Drive Ave")
        .email("jane.driver@example.com")
        .phone("+21698765432")
        .password("$2a$10$hashedpassword")
        .roles(Set.of(Role.ROLE_DRIVER))
        .licenseNumber("DRV-2024-001")
        .status(UserStatus.ACTIVE)
        .verified(true)
        .rating(BigDecimal.valueOf(4.9))
        .createdAt(LocalDateTime.of(2024, 1, 2, 10, 0))
        .updatedAt(LocalDateTime.of(2024, 1, 2, 10, 0))
        .build();
  }

  public static User aDriverPassenger() {
    /*
     * A user with BOTH Driver and Passenger roles.
     * Tests that multi-role logic works correctly.
     */
    return User.builder()
        .id(DRIVER_ID)
        .name("Alex")
        .lastname("Both")
        .birthDate(LocalDate.of(1992, 7, 10))
        .sex(Sex.MALE)
        .cin("11223344")
        .email("alex.both@example.com")
        .phone("+21611223344")
        .password("$2a$10$hashedpassword")
        .roles(Set.of(Role.ROLE_DRIVER, Role.ROLE_PASSENGER))
        .licenseNumber("DRV-2024-002")
        .status(UserStatus.ACTIVE)
        .verified(true)
        .rating(BigDecimal.valueOf(4.7))
        .createdAt(LocalDateTime.of(2024, 1, 3, 10, 0))
        .updatedAt(LocalDateTime.of(2024, 1, 3, 10, 0))
        .build();
  }

  public static User anAdmin() {
    return User.builder()
        .id(ADMIN_ID)
        .name("Super")
        .lastname("Admin")
        .birthDate(LocalDate.of(1980, 1, 1))
        .sex(Sex.MALE)
        .cin("00000001")
        .email("admin@example.com")
        .phone("+21600000001")
        .password("$2a$10$hashedpassword")
        .roles(Set.of(Role.ROLE_ADMIN))
        .salary(BigDecimal.valueOf(5000.00))
        .status(UserStatus.ACTIVE)
        .verified(true)
        .createdAt(LocalDateTime.of(2024, 1, 4, 10, 0))
        .updatedAt(LocalDateTime.of(2024, 1, 4, 10, 0))
        .build();
  }

  public static User aDeletedUser() {
    User user = aPassenger();
    user.setStatus(UserStatus.DELETED);
    user.setVerified(false);
    return user;
  }

  public static User aPendingUser() {
    User user = aPassenger();
    user.setStatus(UserStatus.PENDING);
    user.setVerified(false);
    return user;
  }

  // ═══════════════════════════════════════════════════════════════
  // REQUEST DTOs
  // ═══════════════════════════════════════════════════════════════

  public static CreateUserRequestDto aCreatePassengerRequest() {
    return CreateUserRequestDto.builder()
        .name("John")
        .lastname("Doe")
        .birthDate(LocalDate.of(1990, 5, 15))
        .sex(Sex.MALE)
        .cin("12345678")
        .address("123 Main St")
        .email("john.doe@example.com")
        .phone("+21612345678")
        .password("SecureP@ss1")
        .roles(Set.of(Role.ROLE_PASSENGER))
        .build();
  }

  public static CreateUserRequestDto aCreateDriverRequest() {
    return CreateUserRequestDto.builder()
        .name("Jane")
        .lastname("Driver")
        .birthDate(LocalDate.of(1988, 3, 20))
        .sex(Sex.FEMALE)
        .cin("87654321")
        .email("jane.driver@example.com")
        .phone("+21698765432")
        .password("SecureP@ss1")
        .roles(Set.of(Role.ROLE_DRIVER))
        .licenseNumber("DRV-2024-001")
        .build();
  }

  public static CreateUserRequestDto aCreateDriverRequestWithoutLicense() {
    return CreateUserRequestDto.builder()
        .name("Jane")
        .lastname("Driver")
        .birthDate(LocalDate.of(1988, 3, 20))
        .sex(Sex.FEMALE)
        .cin("87654321")
        .email("jane.driver@example.com")
        .phone("+21698765432")
        .password("SecureP@ss1")
        .roles(Set.of(Role.ROLE_DRIVER))
        // licenseNumber intentionally omitted
        .build();
  }

  public static CreateUserRequestDto aCreateAdminRequest() {
    return CreateUserRequestDto.builder()
        .name("Super")
        .lastname("Admin")
        .birthDate(LocalDate.of(1980, 1, 1))
        .sex(Sex.MALE)
        .cin("00000001")
        .email("admin@example.com")
        .phone("+21600000001")
        .password("SecureP@ss1")
        .roles(Set.of(Role.ROLE_ADMIN))
        .salary(BigDecimal.valueOf(5000.00))
        .build();
  }

  public static UpdateUserRequestDto anUpdateRequest() {
    return UpdateUserRequestDto.builder()
        .name("Jonathan")
        .address("789 Updated Ave")
        .phone("+21699999999")
        .build();
  }

  // ═══════════════════════════════════════════════════════════════
  // RESPONSE DTOs
  // ═══════════════════════════════════════════════════════════════

  public static UserResponseDto aPassengerResponse() {
    User user = aPassenger();
    return new UserResponseDto(
        user.getId(),
        user.getName(),
        user.getLastname(),
        user.getBirthDate(),
        user.getAge(),
        user.getSex(),
        user.getAddress(),
        user.getEmail(),
        user.getPhone(),
        user.getPhoto(),
        user.isVerified(),
        user.isProfileComplete(),
        user.getCin(),
        user.getStatus(),
        user.getRoles(),
        user.getRating(),
        user.getLicenseNumber(),
        user.getSalary(),
        user.getCreatedAt(),
        user.getUpdatedAt());
  }

  public static UserResponseDto aDriverResponse() {
    User user = aDriver();
    return new UserResponseDto(
        user.getId(),
        user.getName(),
        user.getLastname(),
        user.getBirthDate(),
        user.getAge(),
        user.getSex(),
        user.getAddress(),
        user.getEmail(),
        user.getPhone(),
        user.getPhoto(),
        user.isVerified(),
        user.isProfileComplete(),
        user.getCin(),
        user.getStatus(),
        user.getRoles(),
        user.getRating(),
        user.getLicenseNumber(),
        user.getSalary(),
        user.getCreatedAt(),
        user.getUpdatedAt());
  }
}
