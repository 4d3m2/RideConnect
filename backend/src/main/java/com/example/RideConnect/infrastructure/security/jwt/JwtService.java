package com.example.RideConnect.infrastructure.security.jwt;

import com.example.RideConnect.common.logging.LogMessages;
import com.example.RideConnect.domain.entity.User;
import com.example.RideConnect.domain.enums.Role;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.stream.Collectors;
import javax.crypto.SecretKey;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * JwtService — the cryptographic core of the auth system.
 *
 * <p>Responsibilities: Generate access tokens (short-lived, carries identity + roles) Generate
 * refresh tokens (long-lived, minimal claims) Verify token signatures and expiration Extract typed
 * claims from verified tokens Hash tokens for safe DB storage (SHA-256)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class JwtService {

  private final JwtProperties jwtProperties;

  // TOKEN GENERATION

  /**
   * Generates a signed access token for the given user.
   *
   * <p>Access token payload: { "sub": "550e8400-...", ← userId (standard JWT claim) "email":
   * "john@example.com", ← for UserDetails loading "roles": ["ROLE_DRIVER"], ← for authorization
   * checks "tokenId": "a3f8c2d1-...", ← links to refresh token family "iat": 1714000000, ← issued
   * at (auto by JJWT) "exp": 1714000900 ← expires at (iat + ttl) }
   *
   * <p>WHY include email in the access token? JwtAuthFilter needs to load UserDetails to populate
   * SecurityContext. Loading by email is one DB call. Without email in the token, we'd load by
   * userId — also one DB call, but email is the natural identity key in our system and avoids UUID
   * → email lookup.
   *
   * <p>WHY include roles? @PreAuthorize checks happen on every request. If roles weren't in the
   * token, every request would require a DB call to load the user's current roles. With roles in
   * the token: Zero DB calls for authorization on every API request.
   */
  public String generateAccessToken(User user, String tokenId) {
    Date now = new Date();
    Date expiry = new Date(now.getTime() + jwtProperties.getAccessTokenTtl());

    List<String> roleNames = user.getRoles().stream().map(Role::name).collect(Collectors.toList());

    return Jwts.builder()
        .subject(user.getId().toString())
        .claim("email", user.getEmail())
        .claim("roles", roleNames)
        .claim("tokenId", tokenId)
        .claim("profileComplete", user.isProfileComplete())
        .issuedAt(now)
        .expiration(expiry)
        .signWith(getAccessSigningKey())
        /*
         * signWith(key) — JJWT 0.12.x auto-selects HS256 for
         * SecretKey instances derived from HMAC secrets.
         * Explicit algorithm: signWith(key, Jwts.SIG.HS256)
         */
        .compact();
  }

  /**
   * Generates a signed refresh token.
   *
   * <p>Refresh token payload (INTENTIONALLY MINIMAL): { "sub": "550e8400-...", ← userId only
   * "tokenId": "a3f8c2d1-...", ← for DB lookup + family linking "iat": 1714000000, "exp":
   * 1714604800 }
   *
   * <p>No email. No roles. No sensitive data.
   *
   * <p>WHY minimal claims? 1. Long-lived (7 days) — less data exposed if intercepted 2. Roles
   * shouldn't be cached for 7 days — always fresh on re-auth 3. The refresh endpoint always loads
   * fresh user data anyway
   *
   * @param userId the user this refresh token belongs to
   * @param tokenId UUID linking this to the access token family
   */
  public String generateRefreshToken(UUID userId, String tokenId) {
    Date now = new Date();
    Date expiry = new Date(now.getTime() + jwtProperties.getRefreshTokenTtl());

    return Jwts.builder()
        .subject(userId.toString())
        .claim("tokenId", tokenId)
        .issuedAt(now)
        .expiration(expiry)
        .signWith(getRefreshSigningKey())
        .compact();
  }

  // TOKEN VERIFICATION

  /**
   * Verifies an access token's signature and expiration, then extracts and returns typed claims.
   *
   * <p>Verification checks (in order by JJWT): 1. Signature valid (signed with our access secret)?
   * 2. Token not expired (exp > now)? 3. Malformed (can be parsed as a JWT)?
   *
   * <p>Throws JwtException subclasses for each failure type. JwtAuthFilter catches these and
   * returns 401.
   *
   * @throws ExpiredJwtException token is structurally valid but expired
   * @throws SignatureException signature verification failed (tampered?)
   * @throws MalformedJwtException not a valid JWT structure
   * @throws UnsupportedJwtException unexpected JWT type
   * @throws IllegalArgumentException empty or null token
   */
  public TokenClaims verifyAccessToken(String token) {
    Claims claims = parseClaims(token, getAccessSigningKey());
    return extractAccessClaims(claims);
  }

  /**
   * Verifies a refresh token's signature and expiration.
   *
   * <p>Uses the REFRESH secret — a different key than access tokens. An access token cannot be used
   * as a refresh token and vice versa.
   *
   * @throws ExpiredJwtException refresh token has expired — user must re-login
   * @throws SignatureException tampered token
   */
  public TokenClaims verifyRefreshToken(String token) {
    Claims claims = parseClaims(token, getRefreshSigningKey());
    return extractRefreshClaims(claims);
  }

  /**
   * Extracts claims from an access token WITHOUT verifying signature.
   *
   * <p>WHY would we ever skip verification?
   *
   * <p>In JwtAuthFilter, we verify first and only parse if valid. This method is for cases where
   * you have a token that you KNOW is valid (e.g., you just verified it) but need to re-parse
   * claims without a second verification round trip.
   *
   * <p>CAUTION:!! NEVER use this on untrusted tokens. Always verify first. Clearly named to prevent
   * accidental misuse.
   */
  public TokenClaims extractClaimsWithoutVerification(String token) {
    /*
     * parseSignedClaims() with a key = verify + parse (normal path)
     * UnsecuredHandler approach = parse without verification
     *
     * We use the JwtParserBuilder without a key for this purpose.
     * In JJWT 0.12.x, use the unsecuredJwts() approach:
     */
    Claims claims =
        Jwts.parser()
            .unsecured()
            .build()
            .parseUnsecuredClaims(
                // Strip signature for unsigned parsing
                // Access: header.payload.signature → header.payload.
                token.substring(0, token.lastIndexOf('.') + 1))
            .getPayload();

    return extractAccessClaims(claims);
  }

  // TOKEN HASHING

  /**
   * Produces a SHA-256 hash of a raw token for safe DB storage.
   *
   * <p>WHY hash before storing? The refresh_tokens table is a high-value target. If an attacker
   * reads the DB (SQL injection, backup exposure), they find hashes — not usable tokens.
   * SHA-256(token) cannot be reversed to get the original token.
   *
   * <p>WHY SHA-256 and not BCrypt? BCrypt is slow by design (~100ms) — perfect for passwords
   * because attackers must spend ~100ms per guess.
   *
   * <p>Refresh tokens are long random strings (256+ bits of entropy from JWT). An attacker can't
   * guess them — brute force is computationally impossible. We hash for confidentiality (DB
   * breach), not for brute-force resistance. SHA-256 is fast, deterministic, and sufficient here.
   *
   * <p>Format: lowercase hex string, 64 characters (256 bits → 32 bytes → 64 hex)
   */
  public String hashToken(String rawToken) {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      byte[] hashBytes = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
      return bytesToHex(hashBytes);
    } catch (NoSuchAlgorithmException ex) {
      /*
       * SHA-256 is guaranteed to be available in any JVM
       * (required by the Java Security spec).
       * If this throws, something is deeply wrong with the runtime.
       * Wrap in RuntimeException — this is unrecoverable.
       */
      throw new IllegalStateException("SHA-256 algorithm not available — JVM is misconfigured", ex);
    }
  }

  /**
   * Calculates the DB-stored expiration date for a refresh token. Matches the JWT's own expiration
   * — single source of truth in JwtProperties.
   */
  public java.time.LocalDateTime calculateRefreshTokenExpiry() {
    return java.time.LocalDateTime.now().plusSeconds(jwtProperties.getRefreshTokenTtl() / 1000);
    /*
     * TTL is in milliseconds (from yml). Divide by 1000 for seconds.
     * LocalDateTime.plusSeconds() for clean arithmetic.
     *
     * This expiry is stored in the DB as a server-side truth.
     * Even if a JWT somehow passes signature verification,
     * the DB expiry check is an independent second gate.
     */
  }

  // PRIVATE HELPERS

  /**
   * Parses and verifies a JWT using the given signing key.
   *
   * <p>This is the single point where JJWT parsing happens. All verification exceptions propagate
   * up naturally — callers decide how to handle each type.
   */
  private Claims parseClaims(String token, SecretKey key) {
    return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    /*
     * parseSignedClaims() does everything:
     *   1. Parse header + payload + signature
     *   2. Verify signature using the provided key
     *   3. Verify expiration (exp claim)
     *   4. Return Claims if all checks pass
     *   5. Throw specific JwtException subclass on any failure
     */
  }

  /**
   * Extracts strongly-typed access token claims from raw Claims map.
   *
   * <p>All type conversion happens here — nowhere else. Consumers of TokenClaims get clean typed
   * values.
   */
  @SuppressWarnings("unchecked")
  private TokenClaims extractAccessClaims(Claims claims) {
    UUID userId = UUID.fromString(claims.getSubject());
    String tokenId = claims.get("tokenId", String.class);
    String email = claims.get("email", String.class);

    /*
     * Roles are stored as List<String> in the JWT payload.
     * JJWT deserializes JSON arrays as List<String>.
     * We convert back to Set<Role> here.
     *
     * Defensive: unknown role values are silently dropped
     * rather than crashing the request. An unrecognized role
     * in a token is suspicious — log it but don't crash.
     */
    List<String> roleStrings = (List<String>) claims.get("roles");
    Set<Role> roles =
        roleStrings == null
            ? Set.of()
            : roleStrings.stream()
                .map(
                    roleName -> {
                      try {
                        return Role.valueOf(roleName);
                      } catch (IllegalArgumentException ex) {
                        log.warn(LogMessages.JWT.UNKNOWN_ROLE(roleName));
                        return null;
                      }
                    })
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

    Boolean profileComplete = claims.get("profileComplete", Boolean.class);
    // Default to true for safety - claim shouldn't lock out existing users
    // e.g. tokens issued before this clam was added
    boolean isProfileComplete = profileComplete != null ? profileComplete : true;

    return TokenClaims.ofAccessToken(userId, tokenId, email, roles, isProfileComplete);
  }

  /** Extracts minimal refresh token claims. Only userId and tokenId — no email, no roles. */
  private TokenClaims extractRefreshClaims(Claims claims) {
    UUID userId = UUID.fromString(claims.getSubject());
    String tokenId = claims.get("tokenId", String.class);
    return TokenClaims.ofRefreshToken(userId, tokenId);
  }

  /**
   * Builds the signing key for access tokens.
   *
   * <p>Keys.hmacShaKeyFor() takes the secret bytes and returns a SecretKey suitable for
   * HS256/HS384/HS512.
   *
   * <p>WHY build the key on every call instead of caching it? The key object is lightweight.
   * Building it is microseconds. Caching it as a field would require handling key rotation — for
   * now, building each time is simpler and fast enough.
   */
  private SecretKey getAccessSigningKey() {
    return Keys.hmacShaKeyFor(jwtProperties.getAccessSecret().getBytes(StandardCharsets.UTF_8));
    /*
     * Requirement: secret must be ≥ 32 characters (256 bits) for HS256.
     * Keys.hmacShaKeyFor() throws WeakKeyException if shorter.
     * This is intentional — weak keys refuse to sign at startup.
     */
  }

  /**
   * Builds the signing key for refresh tokens. Uses a completely different secret from the access
   * key.
   */
  private SecretKey getRefreshSigningKey() {
    return Keys.hmacShaKeyFor(jwtProperties.getRefreshSecret().getBytes(StandardCharsets.UTF_8));
  }

  /**
   * Converts a byte array to a lowercase hex string. Used by hashToken() to produce a DB-storable
   * string from SHA-256 bytes.
   */
  private String bytesToHex(byte[] bytes) {
    StringBuilder hex = new StringBuilder(bytes.length * 2);
    for (byte b : bytes) {
      hex.append(String.format("%02x", b));
    }
    return hex.toString();
  }
}
