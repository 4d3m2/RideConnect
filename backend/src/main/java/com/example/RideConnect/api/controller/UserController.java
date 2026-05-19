package com.example.RideConnect.api.controller;

import com.example.RideConnect.application.dto.request.CompleteProfileRequestDto;
import com.example.RideConnect.application.dto.request.CreateUserRequestDto;
import com.example.RideConnect.application.dto.request.UpdateUserRequestDto;
import com.example.RideConnect.application.dto.response.PageResponse;
import com.example.RideConnect.application.dto.response.UserResponseDto;
import com.example.RideConnect.application.service.UserService;
import com.example.RideConnect.common.ApiRoutes;
import com.example.RideConnect.domain.enums.Role;
import com.example.RideConnect.infrastructure.security.jwt.AuthenticatedUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;

@Slf4j
@RestController
@RequestMapping(ApiRoutes.USERS_BASE)
@RequiredArgsConstructor
public class UserController {

  private final UserService userService;

  // create: POST /api/v1/users
  @PostMapping
  public ResponseEntity<UserResponseDto> create(
      @Valid @RequestBody CreateUserRequestDto dto, UriComponentsBuilder uriBuilder) {
    UserResponseDto response = userService.create(dto);
    URI location =
        uriBuilder.path(ApiRoutes.USERS_BASE + "/{id}").buildAndExpand(response.id()).toUri();

    return ResponseEntity.created(location).body(response);
  }

  // get by id: GET /api/v1/users/{id}
  @GetMapping("/{id}")
  @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_DRIVER', 'ROLE_PASSENGER')")
  public ResponseEntity<UserResponseDto> findOne(@PathVariable UUID id) {
    return ResponseEntity.ok(userService.findOne(id));
  }

  // get all: GET /api/v1/users?page=0&size=20
  @GetMapping
  @PreAuthorize("hasAuthority('ROLE_ADMIN')")
  public ResponseEntity<PageResponse<UserResponseDto>> findAll(
      @RequestParam(defaultValue = "0") @Min(0) int page,
      @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
    return ResponseEntity.ok(userService.findAll(page, size));
  }

  // ── PUT /api/v1/users/{id}/complete-profile ───────────────────
  /**
   * Completes an OAuth2 user's profile.
   *
   * <p>Access rules: - The user themselves (isOwner) - Any ADMIN (for support/admin use cases)
   *
   * <p>Same @PreAuthorize as update() — profile completion is a specific form of "updating your own
   * data".
   *
   * <p>HTTP 200 — returns the updated UserResponseDto. The frontend uses this to update local user
   * state and immediately triggers a token refresh.
   */
  @PutMapping("/{id}/complete-profile")
  @PreAuthorize(
      """
        hasAuthority('ROLE_ADMIN') or
        @userSecurity.isOwner(authentication, #id)
        """)
  public ResponseEntity<UserResponseDto> completeProfile(
      @PathVariable UUID id, @Valid @RequestBody CompleteProfileRequestDto dto) {

    return ResponseEntity.ok(userService.completeProfile(id, dto));
  }

  // update: PUT /api/v1/users/{id}
  // Busines rule: ADMIN can update anyone. users can only update themselves
  @PutMapping("/{id}")
  @PreAuthorize(
      """
          hasAuthority('ROLE_ADMIN') or
          @userSecurity.isOwner(authentication, #id)
          """)
  public ResponseEntity<UserResponseDto> update(
      @PathVariable UUID id, @Valid @RequestBody UpdateUserRequestDto dto) {
    return ResponseEntity.ok(userService.update(id, dto));
  }

  // delete: DELETE /api/v1/users/{id}
  @DeleteMapping("/{id}")
  @PreAuthorize("hasAuthority('ROLE_ADMIN')")
  public ResponseEntity<Void> delete(@PathVariable UUID id) {
    userService.delete(id);
    return ResponseEntity.noContent().build();
  }

  // get all by role: GET /api/v1/users/role/{role}
  @GetMapping("/role/{role}")
  @PreAuthorize("hasAuthority('ROLE_ADMIN')")
  public ResponseEntity<List<UserResponseDto>> findAllByRole(@PathVariable Role role) {
    return ResponseEntity.ok(userService.findAllByRole(role));
  }

  @GetMapping("/me")
  @PreAuthorize("isAuthenticated()")
  public ResponseEntity<UserResponseDto> getMe(
      @AuthenticationPrincipal AuthenticatedUser principal) {
    return ResponseEntity.ok(userService.findOne(principal.getUserId()));
  }
}
