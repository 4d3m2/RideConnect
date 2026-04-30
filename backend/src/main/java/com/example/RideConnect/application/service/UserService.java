package com.example.RideConnect.application.service;

import com.example.RideConnect.api.exception.BadRequestException;
import com.example.RideConnect.api.exception.UserNotFoundException;
import com.example.RideConnect.application.dto.request.CreateUserRequestDto;
import com.example.RideConnect.application.dto.request.UpdateUserRequestDto;
import com.example.RideConnect.application.dto.response.PageResponse;
import com.example.RideConnect.application.dto.response.UserResponseDto;
import com.example.RideConnect.application.port.UserRepository;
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
}
