package com.example.RideConnect.common.logging;

import com.example.RideConnect.domain.enums.Role;
import com.example.RideConnect.infrastructure.email.EmailJobType;
import java.util.Set;
import java.util.UUID;
import tools.jackson.core.JacksonException;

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

    // ── PROFILE ─────────────────────────────────────

    public static String COMPLETE_PROFILE_START(UUID userId) {
      return "USER_COMPLETE_PROFILE_START userId=" + userId;
    }

    public static String COMPLETE_PROFILE_SUCCESS(UUID userId) {
      return "USER_COMPLETE_PROFILE_SUCCESS userId=" + userId;
    }

    public static String COMPLETE_PROFILE_ALREADY_DONE(UUID userId) {
      return "USER_COMPLETE_PROFILE_REJECTED reason=ALREADY_COMPLETE userId=" + userId;
    }

    public static String COMPLETE_PROFILE_CIN_TAKEN(String cin) {
      return "USER_COMPLETE_PROFILE_REJECTED reason=DUPLICATE_CIN cin=" + cin;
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

  // Add to LogMessages.java — alongside the USER class:

  public static final class AUTH {

    private AUTH() {}

    // ── REGISTER ──────────────────────────────────────────────────
    public static String REGISTER_START(String email) {
      return "AUTH_REGISTER_START email=" + email;
    }

    public static String REGISTER_SUCCESS(UUID userId) {
      return "AUTH_REGISTER_SUCCESS userId=" + userId;
    }

    public static String REGISTER_FAILED(String email, String error) {
      return "AUTH_REGISTER_FAILED email=" + email + " error=" + error;
    }

    public static String REGISTER_DUPLICATE_EMAIL(String email) {
      return "AUTH_REGISTER_REJECTED reason=DUPLICATE_EMAIL email=" + email;
    }

    // ── LOGIN ─────────────────────────────────────────────────────
    public static String LOGIN_START(String email) {
      return "AUTH_LOGIN_START email=" + email;
    }

    public static String LOGIN_SUCCESS(UUID userId) {
      return "AUTH_LOGIN_SUCCESS userId=" + userId;
    }

    public static String LOGIN_INVALID_CREDENTIALS(String email) {
      return "AUTH_LOGIN_REJECTED reason=INVALID_CREDENTIALS email=" + email;
    }

    public static String LOGIN_WRONG_PROVIDER(String email, String provider) {
      return "AUTH_LOGIN_REJECTED reason=WRONG_PROVIDER email=" + email + " provider=" + provider;
    }

    public static String LOGIN_ACCOUNT_NOT_ACTIVE(UUID userId) {
      return "AUTH_LOGIN_REJECTED reason=ACCOUNT_NOT_ACTIVE userId=" + userId;
    }

    // ── REFRESH ───────────────────────────────────────────────────
    public static String REFRESH_START() {
      return "AUTH_REFRESH_START";
    }

    public static String REFRESH_SUCCESS(UUID userId) {
      return "AUTH_REFRESH_SUCCESS userId=" + userId;
    }

    public static String REFRESH_TOKEN_INVALID(String reason) {
      return "AUTH_REFRESH_REJECTED reason=INVALID_TOKEN detail=" + reason;
    }

    public static String REFRESH_TOKEN_EXPIRED(String tokenId) {
      return "AUTH_REFRESH_REJECTED reason=EXPIRED tokenId=" + tokenId;
    }

    public static String REFRESH_TOKEN_NOT_FOUND(String tokenId) {
      return "AUTH_REFRESH_REJECTED reason=NOT_FOUND tokenId=" + tokenId;
    }

    public static String REFRESH_TOKEN_REUSE_DETECTED(UUID userId, String tokenId) {
      return "AUTH_SECURITY_EVENT event=TOKEN_REUSE_DETECTED userId="
          + userId
          + " tokenId="
          + tokenId;
    }

    public static String REFRESH_ALL_REVOKED(UUID userId, String reason) {
      return "AUTH_SECURITY_EVENT event=ALL_TOKENS_REVOKED userId=" + userId + " reason=" + reason;
    }

    // ── LOGOUT ────────────────────────────────────────────────────
    public static String LOGOUT_START(UUID userId) {
      return "AUTH_LOGOUT_START userId=" + userId;
    }

    public static String LOGOUT_SUCCESS(UUID userId) {
      return "AUTH_LOGOUT_SUCCESS userId=" + userId;
    }

    // ── OAUTH2 ────────────────────────────────────────────────────
    public static String OAUTH2_LOGIN_START(String provider, String email) {
      return "AUTH_OAUTH2_START provider=" + provider + " email=" + email;
    }

    public static String OAUTH2_USER_CREATED(String provider, UUID userId) {
      return "AUTH_OAUTH2_USER_CREATED provider=" + provider + " userId=" + userId;
    }

    public static String OAUTH2_USER_FOUND(String provider, UUID userId) {
      return "AUTH_OAUTH2_USER_FOUND provider=" + provider + " userId=" + userId;
    }

    public static String OAUTH2_SUCCESS(String provider, UUID userId) {
      return "AUTH_OAUTH2_SUCCESS provider=" + provider + " userId=" + userId;
    }

    public static String OAUTH2_EMAIL_CONFLICT(String email, String existingProvider) {
      return "AUTH_OAUTH2_REJECTED reason=EMAIL_CONFLICT email="
          + email
          + " existingProvider="
          + existingProvider;
    }

    // ── CHANGE PASSWORD ───────────────────────────────────────────
    public static String CHANGE_PASSWORD_START(UUID userId) {
      return "AUTH_CHANGE_PASSWORD_START userId=" + userId;
    }

    public static String CHANGE_PASSWORD_SUCCESS(UUID userId) {
      return "AUTH_CHANGE_PASSWORD_SUCCESS userId=" + userId;
    }

    public static String CHANGE_PASSWORD_REJECTED_NOT_LOCAL(UUID userId) {
      return "AUTH_CHANGE_PASSWORD_REJECTED reason=NOT_LOCAL userId=" + userId;
    }

    public static String CHANGE_PASSWORD_USER_NOT_FOUND(UUID userId) {
      return "CHANGE_PASSWORD_UESR_NOT_FOUND userId=" + userId;
    }

    public static String CHANGE_PASSWORD_WRONG_CURRENT(UUID userId) {
      return "AUTH_CHANGE_PASSWORD_REJECTED reason=WRONG_CURRENT_PASSWORD userId=" + userId;
    }

    // ── PASSWORD RESET ────────────────────────────────────────────
    public static String RESET_REQUEST_START(String email) {
      return "AUTH_RESET_REQUEST_START email=" + email;
    }

    public static String RESET_REQUEST_QUEUED(String email) {
      return "AUTH_RESET_REQUEST_QUEUED email=" + email;
    }

    public static String RESET_SKIPPED_NOT_LOCAL(String email, String provider) {
      return "AUTH_RESET_SKIPPED reason=NOT_LOCAL email=" + email + " provider=" + provider;
    }

    public static String RESET_RATE_LIMITED(UUID userId, long pendingCount) {
      return "AUTH_RESET_RATE_LIMITED userId=" + userId + " pendingCount=" + pendingCount;
    }

    public static String RESET_START(String tokenId) {
      return "AUTH_RESET_START tokenId=" + tokenId;
    }

    public static String RESET_SUCCESS(UUID userId) {
      return "AUTH_RESET_SUCCESS userId=" + userId;
    }

    public static String RESET_TOKEN_INVALID() {
      return "AUTH_RESET_REJECTED reason=INVALID_TOKEN";
    }

    public static String RESET_TOKEN_REUSE(UUID userId, UUID tokenId) {
      return "AUTH_SECURITY_EVENT event=RESET_TOKEN_REUSE userId=" + userId + " tokenId=" + tokenId;
    }

    public static String REFRESH_TOKEN_BULK_REVOKE(UUID userId, int count) {
      return "AUTH_SECURITY_EVENT event=REFRESH_TOKEN_BULK_REVOKE userId="
          + userId
          + " count="
          + count;
    }

    public static String TOKEN_PAIR_ISSUED(UUID userId, String tokenId) {
      return "AUTH_TOKEN_PAIR_ISSUED userId=" + userId + " tokenId=" + tokenId;
    }

    // ── EMAIL VERIFICATION ────────────────────────────────────────
    public static String VERIFICATION_EMAIL_SENT(UUID userId) {
      return "AUTH_VERIFICATION_EMAIL_SENT userId=" + userId;
    }

    public static String VERIFICATION_SUCCESS(UUID userId) {
      return "AUTH_VERIFICATION_SUCCESS userId=" + userId;
    }

    public static String VERIFICATION_TOKEN_INVALID() {
      return "AUTH_VERIFICATION_REJECTED reason=INVALID_TOKEN";
    }
  }

  public static final class JWT {

    private JWT() {}

    public static String VERIFY_SUCCESS(String userId) {
      return "JWT_VERIFY_SUCCESS userId=" + userId;
    }

    public static String VERIFY_EXPIRED(String tokenId) {
      return "JWT_VERIFY_REJECTED reason=EXPIRED tokenId=" + tokenId;
    }

    public static String VERIFY_INVALID_SIGNATURE() {
      return "JWT_VERIFY_REJECTED reason=INVALID_SIGNATURE";
    }

    public static String VERIFY_MALFORMED() {
      return "JWT_VERIFY_REJECTED reason=MALFORMED";
    }

    public static String FILTER_EMPTY_TOKEN(String path) {
      return "JWT_FILTER_EMPTY_TOKEN path=" + path;
    }

    public static String UNKNOWN_ROLE(String role) {
      return "JWT_UNKNOWN_ROLE role=" + role;
    }
  }

  public static final class CLEANUP {

    private CLEANUP() {}

    public static String JOB_START(String jobName) {
      return "CLEANUP_JOB_START job=" + jobName;
    }

    public static String MANUAL_START() {
      return "CLEANUP_MANUAL_TRIGGER_START";
    }

    public static String MANUAL_SUCCESS(int refreshDeleted, int resetDeleted, long durationMs) {
      return "CLEANUP_MANUAL_TRIGGER_SUCCESS refreshDeleted="
          + refreshDeleted
          + " resetTokensDeleted="
          + resetDeleted
          + " durationMs="
          + durationMs;
    }

    public static String JOB_SUCCESS(String jobName, int deleted, long durationMs) {
      return "CLEANUP_JOB_SUCCESS job="
          + jobName
          + " deleted="
          + deleted
          + " durationMs="
          + durationMs;
    }

    public static String JOB_SKIPPED(String jobName, String reason) {
      return "CLEANUP_JOB_SKIPPED job=" + jobName + " reason=" + reason;
    }

    public static String JOB_FAILED(String jobName, long duration, String error) {
      return "CLEANUP_JOB_FAILED job=" + jobName + " duration(ms)=" + duration + " error=" + error;
    }

    public static String NOTHING_TO_DELETE(String jobName) {
      return "CLEANUP_NOTHING_TO_DELETE job=" + jobName;
    }
  }

  public static final class EMAIL {

    private EMAIL() {}

    public static String VERIFICATION_START(UUID userId, String email) {
      return "EMAIL_VERIFICATION_START userId=" + userId + " email=" + email;
    }

    public static String VERIFICATION_STUB(UUID userId, String link) {
      return "EMAIL_VERIFICATION_STUB userId=" + userId + " link=" + link;
    }

    public static String VERIFICATION_SENT(UUID userId, String email) {
      return "EMAIL_VERIFICATION_SENT userId=" + userId + " email=" + email;
    }

    public static String SEND_FAILED(String type, String email, String error) {
      return "EMAIL_SEND_FAILED type=" + type + " email=" + email + " error=" + error;
    }

    public static String RESET_START(String email) {
      return "EMAIL_PASSWORD_RESET_START email=" + email;
    }

    public static String RESET_STUB(String link) {
      return "EMAIL_PASSWORD_RESET_STUB link=" + link;
    }

    public static String RESET_SENT(String email) {
      return "EMAIL_PASSWORD_RESET_SENT email=" + email;
    }
  }

  public static final class OAUTH2 {

    private OAUTH2() {}

    public static String FAILURE_EMAIL_CONFLICT(String existingProvider) {
      return "OAUTH2_FAILURE reason=email_conflict existingProvider=" + existingProvider;
    }

    public static String FAILURE_VALIDATION_FAILED() {
      return "OAUTH2_FAILURE reason=validation_failed";
    }

    public static String FAILURE_REASON(String detail) {
      return "OAUTH2_FAILURE reason=" + detail;
    }
  }

  public static final class SECURITY {

    private SECURITY() {}

    public static String OWNER_CHECK(String email, UUID targetUserId) {
      return "SECURITY_OWNER_CHECK email=" + email + " targetId=" + targetUserId;
    }
  }

  public static final class HANDLER {

    private HANDLER() {}

    public static String NOT_FOUND(String path, String message) {
      return "HANDLER_NOT_FOUND path=" + path + " message=" + message;
    }

    public static String BAD_REQUEST(String path, String message) {
      return "HANDLER_BAD_REQUEST path=" + path + " message=" + message;
    }

    public static String UNREADABLE_BODY(String path, String error) {
      return "HANDLER_UNREADABLE_BODY path=" + path + " error=" + error;
    }

    public static String TYPE_MISMATCH(String path, String message) {
      return "HANDLER_TYPE_MISMATCH path=" + path + " message=" + message;
    }

    public static String ACCESS_DENIED(String path, String error) {
      return "HANDLER_ACCESS_DENIED path=" + path + " error=" + error;
    }

    public static String ACCOUNT_DISABLED(String path) {
      return "HANDLER_ACCOUNT_DISABLED path=" + path;
    }

    public static String ACCOUNT_LOCKED(String path) {
      return "HANDLER_ACCOUNT_LOCKED path=" + path;
    }

    public static String UNAUTHORIZED(String path, String message) {
      return "HANDLER_UNAUTHORIZED path=" + path + " message=" + message;
    }

    public static String AUTH_FAILED(String path, String type) {
      return "HANDLER_AUTH_FAILED path=" + path + " type=" + type;
    }

    public static String UNEXPECTED_ERROR(String path, String message) {
      return "HANDLER_UNEXPECTED_ERROR path=" + path + " error=" + message;
    }

    public static String ROUTE_NOT_FOUND(String method, String path) {
      return "HANDLER_ROUTE_NOT_FOUND method=" + method + " path=" + path;
    }

    public static String RATE_LIMITED(String path, Long retryAfter) {
      return "HANDLER_RATE_LIMITED path=" + path + " retryAfter=" + retryAfter;
    }
  }

  public static final class RATE_LIMIT {
    private RATE_LIMIT() {}

    public static String EXCEEDED(String key) {
      return "RATE_LIMIT_EXCEEDED key=" + key;
    }

    public static String CHECKED(String operation, String identifier, long count, int max) {
      return "RATE_LIMIT_CHECK operation="
          + operation
          + " identifier="
          + identifier
          + " count="
          + count
          + "/"
          + max;
    }

    public static String UNAVAILABLE(String key, boolean failClosed, String error) {
      return "RATE_LIMITER_UNAVALABLE key=" + key + " failClosed=" + failClosed + " error=" + error;
    }
  }

  public static final class CACHE {
    private CACHE() {}

    public static String HIT(String cache, String key) {
      return "CACHE_HIT cache=" + cache + " key=" + key;
    }

    public static String EVICT(String cache, String key) {
      return "CACHE_EVICT cache=" + cache + " key=" + key;
    }

    public static String UNAVAILABLE(String reason) {
      return "CACHE_UNAVAILABLE reason=" + reason;
    }
  }

  // LogMessages.java — ADD:

  public static final class QUEUE {

    private QUEUE() {}

    public static String ENQUEUED(String type, String email) {
      return "EMAIL_QUEUE_ENQUEUED type=" + type + " email=" + email;
    }

    public static String PROCESSING(String type, String email) {
      return "EMAIL_QUEUE_PROCESSING type=" + type + " email=" + email;
    }

    public static String PROCESSED(String type, String email) {
      return "EMAIL_QUEUE_PROCESSED type=" + type + " email=" + email;
    }

    public static String FAILED(String type, String email, String error) {
      return "EMAIL_QUEUE_FAILED type=" + type + " email=" + email + " error=" + error;
    }

    public static String DEAD_LETTERED(String type, String email, int retries) {
      return "EMAIL_QUEUE_DEAD_LETTERED type=" + type + " email=" + email + " retries=" + retries;
    }

    public static String REQUEUED(String type, String email, int attempt, int max) {
      return "EMAIL_QUEUE_REQUEUED type="
          + type
          + " email="
          + email
          + " attempt="
          + attempt
          + "/"
          + max;
    }

    public static String EMAIL_SERIALIZE_FAIL(EmailJobType type, String email) {
      return "EMAIL_QUEUE_SERIALIZE_FAILED type=" + type + " email=" + email;
    }

    public static String EMAIL_QUEUE_UNAVAILABLE(EmailJobType type, String email, String error) {
      return "EMAIL_QUEUE_UNAVAILABLE type=" + type + " email=" + email + " error=" + error;
    }

    public static String EMAIL_POLL_UNAVAILABLE(String error) {
      return "EMAIL_QUEUE_POOL_UNAVAILABLE error= " + error;
    }

    public static String EMAIL_QUEUE_DESERIALIZE_FAILED(JacksonException ex) {
      return "EMAIL_QUEUE_DESERIALIZE_FAILED error= " + ex;
    }

    public static String EMAIL_DEAD_LETTER_FAILED(EmailJobType type, String email, Exception ex) {
      return "EMAIL_DEAD_LETTER_FAILED type=" + type + " email=" + email + ex;
    }
  }
}
