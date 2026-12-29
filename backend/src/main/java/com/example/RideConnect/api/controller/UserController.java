package com.example.RideConnect.api.controller;

import com.example.RideConnect.application.dto.request.CompleteProfileRequestDto;
import com.example.RideConnect.application.dto.request.UpdateUserRequestDto;
import com.example.RideConnect.application.dto.response.AdminUserDto;
import com.example.RideConnect.application.dto.response.PageResponse;
import com.example.RideConnect.application.dto.response.PublicUserDto;
import com.example.RideConnect.application.dto.response.UserResponseDto;
import com.example.RideConnect.application.service.UserService;
import com.example.RideConnect.common.ApiRoutes;
import com.example.RideConnect.infrastructure.security.jwt.AuthenticatedUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping(ApiRoutes.USERS_BASE)
@RequiredArgsConstructor
public class UserController {

  private final UserService userService;

  // get by id: GET /api/v1/users/{id}
  @GetMapping("/{id}")
  @PreAuthorize("isAuthenticated()")
  public ResponseEntity<PublicUserDto> findOne(@PathVariable UUID id) {
    return ResponseEntity.ok(userService.findPublic(id));
  }

  // get all: GET /api/v1/users?page=0&size=20
  @GetMapping
  @PreAuthorize("@userSecurity.isAdmin(authentication)")
  public ResponseEntity<PageResponse<AdminUserDto>> findAll(
      @RequestParam(defaultValue = "0") @Min(0) int page,
      @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
    return ResponseEntity.ok(userService.findAll(page, size));
  }

  @PutMapping("/{id}/complete-profile")
  @PreAuthorize("@userSecurity.isOwner(authentication, #id)")
  public ResponseEntity<UserResponseDto> completeProfile(
      @PathVariable UUID id, @Valid @RequestBody CompleteProfileRequestDto dto) {

    return ResponseEntity.ok(userService.completeProfile(id, dto));
  }

  @PutMapping("/{id}")
  @PreAuthorize("@userSecurity.isOwner(authentication, #id)")
  public ResponseEntity<UserResponseDto> update(
      @PathVariable UUID id, @Valid @RequestBody UpdateUserRequestDto dto) {
    return ResponseEntity.ok(userService.update(id, dto));
  }

  // delete: DELETE /api/v1/users/{id}
  @DeleteMapping("/{id}")
  @PreAuthorize("@userSecurity.isAdmin(authentication)")
  public ResponseEntity<Void> delete(@PathVariable UUID id) {
    userService.delete(id);
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/me")
  @PreAuthorize("isAuthenticated()")
  public ResponseEntity<UserResponseDto> getMe(
      @AuthenticationPrincipal AuthenticatedUser principal) {
    return ResponseEntity.ok(userService.findOwner(principal.getUserId()));
  }
}
