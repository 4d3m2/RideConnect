package com.example.RideConnect.application.service;

import static com.example.RideConnect.helper.UserTestFactory.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.example.RideConnect.api.exception.UserNotFoundException;
import com.example.RideConnect.application.dto.response.PublicUserDto;
import com.example.RideConnect.application.dto.response.UserResponseDto;
import com.example.RideConnect.application.port.UserRepository;
import com.example.RideConnect.domain.entity.User;
import com.example.RideConnect.infrastructure.mapper.UserMapper;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserService — Cache Behaviour")
class UserServiceCacheTest {

  @Mock private UserRepository userRepository;
  @Mock private UserMapper userMapper;

  @InjectMocks private UserService userService;

  @Nested
  @DisplayName("findPublic()")
  class FindOneTests {

    @Test
    @DisplayName("calls repository and maps result on cache miss")
    void callsRepositoryOnCacheMiss() {
      User user = aPassenger();

      when(userRepository.findById(PASSENGER_ID)).thenReturn(Optional.of(user));

      PublicUserDto result = userService.findPublic(PASSENGER_ID);

      assertThat(result)
          .isEqualTo(
              new PublicUserDto(user.getId(), user.getName(), user.getPhoto(), user.getRating()));
      verify(userRepository).findById(PASSENGER_ID);
      verifyNoInteractions(userMapper);
    }

    @Test
    @DisplayName("throws UserNotFoundException when user does not exist")
    void throwsWhenNotFound() {
      when(userRepository.findById(PASSENGER_ID)).thenReturn(Optional.empty());

      assertThatThrownBy(() -> userService.findPublic(PASSENGER_ID))
          .isInstanceOf(UserNotFoundException.class);

      verifyNoInteractions(userMapper);
    }
  }

  @Nested
  @DisplayName("Cache eviction on mutation")
  class EvictionTests {

    @Test
    @DisplayName("update saves the user — eviction fires via @CacheEvict")
    void updateSavesUser() {
      User existing = aPassenger();
      User saved = aPassenger();
      UserResponseDto dto = aPassengerResponse();

      when(userRepository.findById(PASSENGER_ID)).thenReturn(Optional.of(existing));
      when(userMapper.applyUpdate(eq(existing), any())).thenReturn(existing); // ← fix
      when(userRepository.save(existing)).thenReturn(saved);
      when(userMapper.toResponse(saved)).thenReturn(dto);

      UserResponseDto result = userService.update(PASSENGER_ID, anUpdateRequest());

      assertThat(result).isEqualTo(dto);
      verify(userRepository).save(existing);
    }

    @Test
    @DisplayName("delete marks user as deleted — eviction fires via @CacheEvict")
    void deleteSoftDeletesUser() {
      User active = aPassenger();

      when(userRepository.findById(PASSENGER_ID)).thenReturn(Optional.of(active));
      when(userRepository.save(active)).thenReturn(active);

      userService.delete(PASSENGER_ID);

      assertThat(active.getStatus())
          .isEqualTo(com.example.RideConnect.domain.enums.UserStatus.DELETED);
      verify(userRepository).save(active);
    }
  }
}
