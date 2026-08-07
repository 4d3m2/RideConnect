package com.example.RideConnect.api.controller;

import com.example.RideConnect.application.service.TokenCleanupService;
import com.example.RideConnect.common.ApiRoutes;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AdminController — admin-only operational endpoints.
 *
 * <p>All endpoints here require ROLE_ADMIN. This is where operational tooling lives — things an ops
 * team might need to trigger manually without a DB console.
 *
 * <p>We'll add more endpoints here as the system grows: - User suspension/unsuspension - Force
 * logout for a specific user (revokeAll) - System health summary
 */
@RestController
@RequestMapping(ApiRoutes.ADMIN_BASE)
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('ROLE_ADMIN')")
/*
 * Class-level @PreAuthorize — every method in this controller
 * requires ROLE_ADMIN. No individual method needs to repeat it.
 * If a new method needs different access, it overrides at method level.
 */
public class AdminController {

  private final TokenCleanupService tokenCleanupService;

  @PostMapping("/cleanup")
  public ResponseEntity<TokenCleanupService.CleanupSummary> runCleanup() {
    return ResponseEntity.ok(tokenCleanupService.runAllCleanupNow());
  }
}
