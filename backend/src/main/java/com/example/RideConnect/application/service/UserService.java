package com.example.RideConnect.application.service;

import com.example.RideConnect.api.exception.BadRequestException;
import com.example.RideConnect.api.exception.UserNotFoundException;
import com.example.RideConnect.application.dto.request.CompleteProfileRequestDto;
import com.example.RideConnect.application.dto.request.CreateUserRequestDto;
import com.example.RideConnect.application.dto.request.UpdateUserRequestDto;
import com.example.RideConnect.application.dto.response.PageResponse;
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

  // ═══════════════════════════════════════════════════════════════
  // CREATE
  // ═══════════════════════════════════════════════════════════════

  @Transactional
  public UserResponseDto create(CreateUserRequestDto dto) {
    log.info(LogMessages.USER.CREATE_START(dto.email()));

    if (userRepository.existsByEmail(dto.email())) {
      log.warn(LogMessages.USER.CREATE_DUPLICATE_EMAIL(dto.email()));
      throw new BadRequestException(ErrorMessages.VALIDATION.DUPLICATE_EMAIL(dto.email()));
    }

    if (userRepository.existsByCin(dto.cin())) {
      log.warn(LogMessages.USER.CREATE_DUPLICATE_CIN(dto.cin()));
      throw new BadRequestException(ErrorMessages.VALIDATION.DUPLICATE_CIN(dto.cin()));
    }

    User user = userMapper.toDomain(dto);

    try {
      user.validate();
    } catch (IllegalStateException ex) {
      log.warn(LogMessages.USER.VALIDATION_FAILED("create", ex.getMessage()));
      throw new BadRequestException(ex.getMessage());
    }

    User savedUser = userRepository.save(user);

    log.info(LogMessages.USER.CREATE_SUCCESS(dto.email(), savedUser.getId()));
    return userMapper.toResponse(savedUser);
  }

  // ═══════════════════════════════════════════════════════════════
  // FIND ONE
  // ═══════════════════════════════════════════════════════════════

  @Cacheable(value = CacheConfig.CACHE_USERS, key = "#id")
  public UserResponseDto findOne(UUID id) {
    log.info(LogMessages.USER.FETCH_ONE_START(id));

    User user =
        userRepository
            .findById(id)
            .orElseThrow(
                () -> {
                  log.warn(LogMessages.USER.NOT_FOUND(id));
                  return new UserNotFoundException(id);
                });

    log.info(LogMessages.USER.FETCH_ONE_SUCCESS(id));
    return userMapper.toResponse(user);
  }

  // ═══════════════════════════════════════════════════════════════
  // FIND ALL (Paginated)
  // ═══════════════════════════════════════════════════════════════

  public PageResponse<UserResponseDto> findAll(int page, int size) {
    int safeSize = Math.min(size, 100);
    log.info(LogMessages.USER.FETCH_ALL_START(page, safeSize));

    Pageable pageable = PageRequest.of(page, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));

    Page<User> userPage = userRepository.findAll(pageable);
    List<UserResponseDto> content = userMapper.toResponseList(userPage.getContent());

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

    user.setStatus(UserStatus.DELETED);
    user.setVerified(false);
    userRepository.save(user);

    log.info(LogMessages.USER.DELETE_SUCCESS(id));
  }

  // ═══════════════════════════════════════════════════════════════
  // FIND BY ROLE
  // ═══════════════════════════════════════════════════════════════

  public List<UserResponseDto> findAllByRole(Role role) {
    log.info(LogMessages.USER.FETCH_BY_ROLE_START(role.displayName()));

    List<User> users = userRepository.findAllByRole(role);
    List<UserResponseDto> response = userMapper.toResponseList(users);

    log.info(LogMessages.USER.FETCH_BY_ROLE_FINISH(role.displayName(), response.size()));

    return response;
  }

  // ═══════════════════════════════════════════════════════════════
  // COMPLETE PROFILE
  // ═══════════════════════════════════════════════════════════════
  /**
   * Completes an OAuth2 user's profile by filling required fields.
   *
   * <p>Flow: 1. Load user — 404 if not found 2. Guard: already complete? → 400, nothing to do 3.
   * Validate CIN uniqueness — can't steal another user's CIN 4. Apply fields to the entity 5. Call
   * domain markProfileComplete() 6. Save
   *
   * <p>WHY in UserService and not AuthService? Profile completion is a USER MANAGEMENT concern — it
   * modifies user data fields. AuthService owns the authentication flow. The same endpoint could
   * logically be used by an admin to force-complete a profile — UserService is the right home.
   *
   * <p>Called by: PUT /api/v1/users/{id}/complete-profile Protected by: @PreAuthorize isOwner OR
   * ROLE_ADMIN (same as update)
   *
   * @param userId the user whose profile to complete
   * @param dto the required fields
   */
  @Transactional
  @CacheEvict(value = CacheConfig.CACHE_USERS, key = "#id")
  public UserResponseDto completeProfile(UUID userId, CompleteProfileRequestDto dto) {
    log.info(LogMessages.USER.COMPLETE_PROFILE_START(userId));

    // ── Load user ──────────────────────────────────────────────
    User user =
        userRepository
            .findById(userId)
            .orElseThrow(
                () -> {
                  log.warn(LogMessages.USER.NOT_FOUND(userId));
                  return new UserNotFoundException(userId);
                });

    // ── Already complete? ──────────────────────────────────────
    if (user.isProfileComplete()) {
      log.warn(LogMessages.USER.COMPLETE_PROFILE_ALREADY_DONE(userId));
      throw new BadRequestException(ErrorMessages.USER.PROFILE_COMPLETE(userId));
      /*
       * WHY reject if already complete?
       * Prevents this endpoint from being used as a general
       * profile update route — that's PUT /users/{id}.
       * Each endpoint has one clear purpose.
       */
    }

    // ── CIN uniqueness check ───────────────────────────────────
    if (userRepository.existsByCin(dto.cin())) {
      /*
       * Check that the submitted CIN isn't already taken
       * by another real user.
       *
       * The current user has cin = "OAUTH2-{providerId}" (placeholder).
       * existsByCin() would NOT match their own placeholder
       * because it doesn't look like a real 8-digit CIN.
       *
       * If another real user already has this CIN → reject.
       */
      log.warn(LogMessages.USER.COMPLETE_PROFILE_CIN_TAKEN(dto.cin()));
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
    /*
     * Return the updated UserResponseDto.
     * The frontend uses this to update its local state.
     *
     * NOTE: the JWT still carries profileComplete=false until
     * the user's next token refresh. The frontend should:
     *   1. Call completeProfile()
     *   2. Immediately call POST /auth/refresh
     *   3. Store the new access token (now has profileComplete=true)
     * Or: frontend reads profileComplete from the API response
     * and updates local state, ignoring the JWT value until refresh.
     */
  }
}
