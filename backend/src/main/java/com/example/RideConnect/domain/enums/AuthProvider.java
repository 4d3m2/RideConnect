package com.example.RideConnect.domain.enums;

/**
 * Identifies HOW a user account was created and how they authenticate.
 *
 * <p>This field drives several critical behaviors:
 *
 * <p>1. Password nullability: LOCAL users MUST have a password. GOOGLE/GITHUB users MUST NOT — they
 * authenticate via their provider.
 *
 * <p>2. Login routing: POST /auth/login only works for LOCAL users. OAuth2 users attempting
 * credential login get a clear error: "This account uses Google sign-in. Please continue with
 * Google."
 *
 * <p>3. Password reset eligibility: Only LOCAL users can request a password reset. Makes no sense
 * for OAuth2 users — they have no password here.
 */
public enum AuthProvider {
  LOCAL, // Registered with email + password through our system
  GOOGLE, // Authenticated via Google OAuth2
  GITHUB; // Authenticated via GitHub OAuth2

  public boolean isOAuth2() {
    return this == GOOGLE || this == GITHUB;
  }

  public boolean isLocal() {
    return this == LOCAL;
  }
}
