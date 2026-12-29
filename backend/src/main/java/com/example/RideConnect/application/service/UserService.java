package com.example.RideConnect.application.service;

import com.example.RideConnect.api.exception.BadRequestException;
import com.example.RideConnect.api.exception.UserNotFoundException;
import com.example.RideConnect.application.dto.request.AdminUpdateRequestDto;
import com.example.RideConnect.application.dto.request.CompleteProfileRequestDto;
import com.example.RideConnect.application.dto.request.UpdateUserRequestDto;
import com.example.RideConnect.application.dto.response.AdminUserDto;
import com.example.RideConnect.application.dto.response.PageResponse;
import com.example.RideConnect.application.dto.response.PublicUserDto;
import com.example.RideConnect.application.dto.response.UserResponseDto;
import com.example.RideConnect.application.port.UserRepository;
import com.example.RideConnect.common.config.CacheConfig;
import com.example.RideConnect.common.logging.ErrorMessages;
import com.example.RideConnect.common.logging.LogMessages;
import com.example.RideConnect.domain.entity.User;
import com.example.RideConnect.domain.enums.Role;
import com.example.RideConnect.domain.enums.UserStatus;
import com.example.RideConnect.infrastructure.mapper.UserMapper;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

  private final UserRepository userRepository;
  private final UserMapper userMapper;

  @Cacheable(value = CacheConfig.CACHE_USERS, key = "#id")
  public PublicUserDto findPublic(UUID id) {
    User user = requireActive(id);
    return new PublicUserDto(id, user.getName(), user.getPhoto(), user.getRating());
  }

  public UserResponseDto findOwner(UUID id) {
    return userMapper.toResponse(requireActive(id));
  }

  private User requireActive(UUID id) {
    return userRepository
        .findById(id)
        .filter(User::isActive)
        .orElseThrow(() -> new UserNotFoundException(id));
  }

  public AdminUserDto findAdmin(UUID id) {
    return userMapper.toAdmin(
        userRepository.findById(id).orElseThrow(() -> new UserNotFoundException(id)));
  }

  @Transactional
  @CacheEvict(value = CacheConfig.CACHE_USERS, key = "#id")
  public AdminUserDto updateAsAdmin(UUID id, AdminUpdateRequestDto dto) {
    User user = userRepository.findById(id).orElseThrow(() -> new UserNotFoundException(id));
    if (!user.getRoles().contains(Role.ROLE_DRIVER)) {
      throw new BadRequestException("A license can only be corrected for an existing driver");
    }
    try {
      user.guardMutable();
      user.setLicenseNumber(dto.licenseNumber().strip());
      user.validate();
    } catch (IllegalStateException ex) {
      throw new BadRequestException(ex.getMessage());
    }
    return userMapper.toAdmin(userRepository.save(user));
  }

  // ═══════════════════════════════════════════════════════════════
  // FIND ALL (Paginated)
  // ═══════════════════════════════════════════════════════════════

  public PageResponse<AdminUserDto> findAll(int page, int size) {
    int safeSize = Math.min(size, 100);
    log.info(LogMessages.USER.FETCH_ALL_START(page, safeSize));

    Pageable pageable = PageRequest.of(page, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));

    Page<User> userPage = userRepository.findAll(pageable);
    List<AdminUserDto> content = userMapper.toAdminList(userPage.getContent());

    log.info(LogMessages.USER.FETCH_ALL_SUCCESS(content.size(), page, userPage.getTotalElements()));

    return new PageResponse<>(
        content,
        userPage.getNumber(),
        userPage.getSize(),
        userPage.getTotalElements(),
        userPage.getTotalPages(),
        userPage.isLast());
  }

  // ═══════════════════════════════════════════════════════════════
  // UPDATE
  // ═══════════════════════════════════════════════════════════════

  @Transactional
  @CacheEvict(value = CacheConfig.CACHE_USERS, key = "#id")
  public UserResponseDto update(UUID id, UpdateUserRequestDto dto) {
    log.info(LogMessages.USER.UPDATE_START(id));

    User existingUser =
        userRepository
            .findById(id)
            .orElseThrow(
                () -> {
                  log.warn(LogMessages.USER.NOT_FOUND(id));
                  return new UserNotFoundException(id);
                });

    try {
      existingUser.guardMutable();
      userMapper.applyUpdate(existingUser, dto);
    } catch (IllegalStateException ex) {
      log.warn(LogMessages.USER.VALIDATION_FAILED("update", ex.getMessage()));
      throw new BadRequestException(ex.getMessage());
    }

    User savedUser = userRepository.save(existingUser);

    log.info(LogMessages.USER.UPDATE_SUCCESS(id));
    return userMapper.toResponse(savedUser);
  }

  // ═══════════════════════════════════════════════════════════════
  // DELETE (Soft)
  // ═══════════════════════════════════════════════════════════════

  @Transactional
  @CacheEvict(value = CacheConfig.CACHE_USERS, key = "#id")
  public void delete(UUID id) {
    log.info(LogMessages.USER.DELETE_START(id));

    User user =
        userRepository
            .findById(id)
            .orElseThrow(
                () -> {
                  log.warn(LogMessages.USER.NOT_FOUND(id));
                  return new UserNotFoundException(id);
                });

    try {
      user.guardMutable();
    } catch (IllegalStateException ex) {
      log.warn(LogMessages.USER.VALIDATION_FAILED("delete", ex.getMessage()));
      throw new BadRequestException(ex.getMessage());
    }

    user.clearVerificationToken();
    user.setStatus(UserStatus.DELETED);
    user.setVerified(false);
    userRepository.save(user);

    log.info(LogMessages.USER.DELETE_SUCCESS(id));
  }

  // ═══════════════════════════════════════════════════════════════
  // COMPLETE PROFILE
  // ═══════════════════════════════════════════════════════════════
  @Transactional
  @CacheEvict(value = CacheConfig.CACHE_USERS, key = "#userId")
  public UserResponseDto completeProfile(UUID userId, CompleteProfileRequestDto dto) {
    User user = requireActive(userId);
    if (user.isProfileComplete()) {
      throw new BadRequestException(ErrorMessages.USER.PROFILE_COMPLETE(userId));
    }
    if (userRepository.existsByCin(dto.cin())) {
      throw new BadRequestException(ErrorMessages.VALIDATION.DUPLICATE_CIN());
    }

    // ── Apply profile fields ───────────────────────────────────
    user.setCin(dto.cin());
    user.setPhone(dto.phone());
    user.setBirthDate(dto.birthDate());
    user.setSex(dto.sex());

    if (dto.address() != null && !dto.address().isBlank()) {
      user.setAddress(dto.address());
    }

    // ── Domain marks profile complete ──────────────────────────
    try {
      user.markProfileComplete();
    } catch (IllegalStateException ex) {
      /*
       * This shouldn't be reachable given our check above,
       * but the domain is the final word.
       * Catch + translate defensively.
       */
      log.warn(LogMessages.USER.VALIDATION_FAILED("completeProfile", ex.getMessage()));
      throw new BadRequestException(ex.getMessage());
    }

    // ── Persist ────────────────────────────────────────────────
    User savedUser = userRepository.save(user);

    log.info(LogMessages.USER.COMPLETE_PROFILE_SUCCESS(userId));
    return userMapper.toResponse(savedUser);
  }
}
