package com.example.RideConnect.common.logging;

import com.example.RideConnect.domain.enums.Role;
import java.util.Set;
import java.util.UUID;

/**
 * Centralized log message constants
 *
 * <p>Design Rules: 1. Every message has a consistent prefix: OPERATION_STAGE Examples:
 * USER_CREATE_START, USER_FETCH_ALL_SUCCESS 2. Always include the key identifier (email, id) for
 * traceability 3. FAILURE messages are at ERROR level and include the error 4. NOT_FOUND warnings
 * are WARN level — expected, not crashes
 *
 * <p>This is the foundation of observability.
 */
public final class LogMessages {

  // Prevent instantiation — this is a constants class
  private LogMessages() {}

  // ═══════════════════════════════════════════════════════════════
  // USER OPERATIONS
  // ═══════════════════════════════════════════════════════════════
  public static final class USER {

    private USER() {}

    // ── CREATE ────────────────────────────────────────────────
    public static String CREATE_START(String email) {
      return "USER_CREATE_START email=" + email;
    }

    public static String CREATE_SUCCESS(String email, UUID userId) {
      return "USER_CREATE_SUCCESS email=" + email + " userId=" + userId;
    }

    public static String CREATE_FAILED(String email, String error) {
      return "USER_CREATE_FAILED email=" + email + " error=" + error;
    }

    public static String CREATE_DUPLICATE_EMAIL(String email) {
      return "USER_CREATE_REJECTED reason=DUPLICATE_EMAIL email=" + email;
    }

    public static String CREATE_DUPLICATE_CIN(String cin) {
      return "USER_CREATE_REJECTED reason=DUPLICATE_CIN cin=" + cin;
    }

    // ── FETCH ONE ─────────────────────────────────────────────
    public static String FETCH_ONE_START(UUID id) {
      return "USER_FETCH_ONE_START id=" + id;
    }

    public static String FETCH_ONE_SUCCESS(UUID id) {
      return "USER_FETCH_ONE_SUCCESS id=" + id;
    }

    public static String NOT_FOUND(UUID id) {
      return "USER_NOT_FOUND id=" + id;
    }

    public static String NOT_FOUND_EMAIL(String email) {
      return "USER_NOT_FOUND email=" + email;
    }

    // ── FETCH ALL ─────────────────────────────────────────────
    public static String FETCH_ALL_START(int page, int size) {
      return "USER_FETCH_ALL_START page=" + page + " size=" + size;
    }

    public static String FETCH_ALL_SUCCESS(int count, int page, long total) {
      return "USER_FETCH_ALL_SUCCESS count=" + count + " page=" + page + " total=" + total;
    }

    public static String FETCH_BY_ROLE_START(String role) {
      return "USER_FETCH_BY_ROLE_START role= " + role;
    }

    public static String FETCH_BY_ROLE_FINISH(String role, int count) {
      return "USER_FETCH_BY_ROLE_START role= " + role + ", count= " + count;
    }

    // ── UPDATE ────────────────────────────────────────────────
    public static String UPDATE_START(UUID id) {
      return "USER_UPDATE_START id=" + id;
    }

    public static String UPDATE_SUCCESS(UUID id) {
      return "USER_UPDATE_SUCCESS id=" + id;
    }

    public static String UPDATE_FAILED(UUID id, String error) {
      return "USER_UPDATE_FAILED id=" + id + " error=" + error;
    }

    // ── DELETE ────────────────────────────────────────────────
    public static String DELETE_START(UUID id) {
      return "USER_DELETE_START id=" + id;
    }

    public static String DELETE_SUCCESS(UUID id) {
      return "USER_DELETE_SUCCESS id=" + id;
    }

    public static String DELETE_FAILED(UUID id, String error) {
      return "USER_DELETE_FAILED id=" + id + " error=" + error;
    }

    // ── DOMAIN VALIDATION ─────────────────────────────────────
    public static String VALIDATION_FAILED(String context, String error) {
      return "USER_DOMAIN_VALIDATION_FAILED context=" + context + " error=" + error;
    }

    // ── SECURITY ─────────────────────────────────────
    public static String SECURITY_LOAD_USER_START(String email) {
      return "SECURITY_LOAD_USER_START email=" + email;
    }

    public static String SECURITY_LOAD_USER_NOT_FOUND(String email) {
      return "SECURITY_LOAD_USER_NOT_FOUND email=" + email;
    }

    public static String SECURITY_LOAD_USER_SUCCESS(String email, Set<Role> roles) {
      return "SECURITY_LOAD_USER_SUCCESS email=" + email + ", roles= " + roles;
    }
  }

  public static final class VALIDATION {

    private VALIDATION() {}

    public static String INVALID_FIELD(String field, String reason) {
      return "VALIDATION_FAILED field=" + field + " reason=" + reason;
    }

    public static String INVALID_REQUEST(int errorCount) {
      return "VALIDATION_FAILED errorCount=" + errorCount;
    }
  }
}
