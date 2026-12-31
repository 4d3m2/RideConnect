package com.example.RideConnect.infrastructure.security.jwt;

import com.example.RideConnect.domain.entity.User;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import javax.crypto.SecretKey;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * JwtService — the cryptographic core of the auth system.
 *
 * <p>Responsibilities: Generate access tokens (short-lived, session identifiers) Generate refresh
 * tokens (long-lived, minimal claims) Verify token signatures and expiration Extract typed claims
 * from verified tokens Hash tokens for safe DB storage (SHA-256)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class JwtService {

  private final JwtProperties jwtProperties;

  public String generateAccessToken(User user, String tokenId) {
    Date now = new Date();
    Date expiry = new Date(now.getTime() + jwtProperties.getAccessTokenTtl());

    return Jwts.builder()
        .subject(user.getId().toString())
        .claim("tokenId", tokenId)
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
    return extractClaims(claims);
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
    return extractClaims(claims);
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
    // Accept only the compact signed format we issue. Never process JWE or compression.
    if (token == null || token.length() > 2048 || token.chars().filter(c -> c == '.').count() != 2)
      throw new MalformedJwtException("Expected compact signed token");
    var claims =
        Jwts.parser()
            .verifyWith(key)
            .sig()
            .clear()
            .add(Jwts.SIG.HS256)
            .add(Jwts.SIG.HS384)
            .add(Jwts.SIG.HS512)
            .and()
            .zip()
            .clear()
            .and()
            .build()
            .parseSignedClaims(token)
            .getPayload();
    if (claims.getExpiration() == null
        || claims.getSubject() == null
        || claims.get("tokenId") == null)
      throw new MalformedJwtException("Required claims missing");
    return claims;
  }

  private TokenClaims extractClaims(Claims claims) {
    UUID userId = UUID.fromString(claims.getSubject());
    String tokenId = claims.get("tokenId", String.class);
    return new TokenClaims(userId, tokenId);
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
