package com.example.RideConnect.api.controller;

import com.example.RideConnect.application.dto.request.AdminUpdateRequestDto;
import com.example.RideConnect.application.dto.response.AdminUserDto;
import com.example.RideConnect.application.service.TokenCleanupService;
import com.example.RideConnect.application.service.UserService;
import com.example.RideConnect.common.ApiRoutes;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiRoutes.ADMIN_BASE)
@RequiredArgsConstructor
@PreAuthorize("@userSecurity.isAdmin(authentication)")
public class AdminController {

  private final TokenCleanupService tokenCleanupService;

  private final UserService users;

  @GetMapping("/users/{id}")
  public AdminUserDto getUser(@PathVariable UUID id) {
    return users.findAdmin(id);
  }

  @PutMapping("/users/{id}")
  public AdminUserDto updateUser(
      @PathVariable UUID id, @Valid @RequestBody AdminUpdateRequestDto dto) {
    return users.updateAsAdmin(id, dto);
  }

  @PostMapping("/cleanup")
  public ResponseEntity<TokenCleanupService.CleanupSummary> runCleanup() {
    return ResponseEntity.ok(tokenCleanupService.runAllCleanupNow());
  }
}
