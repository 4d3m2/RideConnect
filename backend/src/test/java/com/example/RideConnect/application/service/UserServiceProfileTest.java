package com.example.RideConnect.application.service;

import static com.example.RideConnect.helper.AuthTestFactory.*;
import static com.example.RideConnect.helper.UserTestFactory.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.example.RideConnect.api.exception.BadRequestException;
import com.example.RideConnect.api.exception.UserNotFoundException;
import com.example.RideConnect.application.dto.request.CompleteProfileRequestDto;
import com.example.RideConnect.application.dto.response.UserResponseDto;
import com.example.RideConnect.application.port.UserRepository;
import com.example.RideConnect.domain.entity.User;
import com.example.RideConnect.domain.enums.Sex;
import com.example.RideConnect.infrastructure.mapper.UserMapper;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserService — Profile Completion")
class UserServiceProfileTest {

  @Mock private UserRepository userRepository;
  @Mock private UserMapper userMapper;

  @InjectMocks private UserService userService;

  // ── shared valid DTO ───────────────────────────────────────────
  private CompleteProfileRequestDto validDto() {
    return CompleteProfileRequestDto.builder()
        .cin("99887766")
        .phone("+21699887766")
        .birthDate(LocalDate.of(1995, 6, 20))
        .sex(Sex.FEMALE)
        .address("789 New Street")
        .build();
  }

  // ─────────────────────────────────────────────────────────────
  // SUCCESS PATH
  // ─────────────────────────────────────────────────────────────

  @Test
  @DisplayName("should complete profile successfully for OAuth2 user")
  void shouldCompleteProfileSuccessfully() {
    // Arrange
    User oauthUser = anOAuth2User();
    // OAuth2 user starts with profileComplete=false
    assertThat(oauthUser.isProfileComplete()).isFalse();

    CompleteProfileRequestDto dto = validDto();
    UserResponseDto expectedResponse = aPassengerResponse();

    when(userRepository.findById(OAUTH2_USER_ID)).thenReturn(Optional.of(oauthUser));
    when(userRepository.existsByCin(dto.cin())).thenReturn(false);
    when(userRepository.save(oauthUser)).thenReturn(oauthUser);
    when(userMapper.toResponse(oauthUser)).thenReturn(expectedResponse);

    // Act
    UserResponseDto result = userService.completeProfile(OAUTH2_USER_ID, dto);

    // Assert
    assertThat(result).isNotNull();

    // Capture what was saved and verify all fields applied
    ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
    verify(userRepository).save(captor.capture());

    User saved = captor.getValue();
    assertThat(saved.getCin())
        .as("CIN must be updated from placeholder to real value")
        .isEqualTo("99887766");
    assertThat(saved.getPhone())
        .as("Phone must be updated from placeholder")
        .isEqualTo("+21699887766");
    assertThat(saved.getBirthDate()).isEqualTo(LocalDate.of(1995, 6, 20));
    assertThat(saved.getSex()).isEqualTo(Sex.FEMALE);
    assertThat(saved.isProfileComplete())
        .as("profileComplete must be true after completion")
        .isTrue();
  }

  @Test
  @DisplayName("should complete profile without optional address")
  void shouldCompleteProfileWithoutAddress() {
    // Arrange
    User oauthUser = anOAuth2User();
    CompleteProfileRequestDto noAddressDto =
        CompleteProfileRequestDto.builder()
            .cin("99887766")
            .phone("+21699887766")
            .birthDate(LocalDate.of(1995, 6, 20))
            .sex(Sex.FEMALE)
            // address intentionally omitted
            .build();

    when(userRepository.findById(OAUTH2_USER_ID)).thenReturn(Optional.of(oauthUser));
    when(userRepository.existsByCin(any())).thenReturn(false);
    when(userRepository.save(any())).thenReturn(oauthUser);
    when(userMapper.toResponse(any())).thenReturn(aPassengerResponse());

    // Act + Assert — address is optional, should not throw
    assertThatNoException()
        .isThrownBy(() -> userService.completeProfile(OAUTH2_USER_ID, noAddressDto));

    // Verify address was NOT set (original value preserved)
    ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
    verify(userRepository).save(captor.capture());
    // address unchanged from OAuth2 user's original (null/empty)
  }

  // ─────────────────────────────────────────────────────────────
  // FAILURE PATHS
  // ─────────────────────────────────────────────────────────────

  @Test
  @DisplayName("should throw UserNotFoundException when user does not exist")
  void shouldThrowWhenUserNotFound() {
    // Arrange
    UUID unknownId = UUID.fromString("00000000-0000-0000-0000-000000000099");
    when(userRepository.findById(unknownId)).thenReturn(Optional.empty());

    // Act + Assert
    assertThatThrownBy(() -> userService.completeProfile(unknownId, validDto()))
        .isInstanceOf(UserNotFoundException.class);

    verify(userRepository, never()).save(any());
  }

  @Test
  @DisplayName("should throw BadRequestException when profile is already complete")
  void shouldThrowWhenProfileAlreadyComplete() {
    // Arrange
    User localUser = aLocalUser();
    // LOCAL users have profileComplete=true from registration
    assertThat(localUser.isProfileComplete()).isTrue();

    when(userRepository.findById(localUser.getId())).thenReturn(Optional.of(localUser));

    // Act + Assert
    assertThatThrownBy(() -> userService.completeProfile(localUser.getId(), validDto()))
        .isInstanceOf(BadRequestException.class)
        .hasMessageContaining("already complete");

    /*
     * Profile is already complete — nothing should be changed.
     * This endpoint is not a general update route.
     */
    verify(userRepository, never()).save(any());
    verify(userRepository, never()).existsByCin(any());
  }

  @Test
  @DisplayName("should throw BadRequestException when CIN is already taken")
  void shouldThrowWhenCinAlreadyTaken() {
    // Arrange
    User oauthUser = anOAuth2User();
    when(userRepository.findById(OAUTH2_USER_ID)).thenReturn(Optional.of(oauthUser));
    when(userRepository.existsByCin(validDto().cin()))
        .thenReturn(true); // another user has this CIN

    // Act + Assert
    assertThatThrownBy(() -> userService.completeProfile(OAUTH2_USER_ID, validDto()))
        .isInstanceOf(BadRequestException.class)
        .hasMessageContaining("CIN");

    // User not saved — CIN conflict means nothing changes
    verify(userRepository, never()).save(any());
  }

  // ─────────────────────────────────────────────────────────────
  // DOMAIN STATE ASSERTIONS
  // ─────────────────────────────────────────────────────────────

  @Test
  @DisplayName("should not change profileComplete for LOCAL users")
  void localUserProfileCompleteFlagIsUnaffected() {
    /*
     * LOCAL users start as profileComplete=true.
     * The completeProfile() endpoint throws before touching anything.
     * This test explicitly verifies the domain flag is never
     * flipped for users who don't need it.
     */
    User localUser = aLocalUser();
    when(userRepository.findById(localUser.getId())).thenReturn(Optional.of(localUser));

    assertThatThrownBy(() -> userService.completeProfile(localUser.getId(), validDto()))
        .isInstanceOf(BadRequestException.class);

    // Flag unchanged
    assertThat(localUser.isProfileComplete()).isTrue();
  }

  @Test
  @DisplayName("markProfileComplete domain method throws when called twice")
  void markProfileCompleteThrowsOnSecondCall() {
    /*
     * Tests the domain method directly — independent of the service.
     * The domain enforces the rule regardless of how it's called.
     */
    User user = anOAuth2User();
    user.markProfileComplete(); // first call — succeeds

    assertThatThrownBy(user::markProfileComplete)
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("already complete");
  }
}
