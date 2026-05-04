package com.example.RideConnect.infrastructure.security.oauth2;

import java.util.Map;

/**
 * OAuth2UserInfo — normalizes provider-specific user attribute maps into a single consistent
 * interface.
 *
 * <p>WHY this abstraction?
 *
 * <p>Google returns: { "sub": "109284756...", "email": "john@gmail.com", "given_name": "John",
 * "family_name": "Doe", "picture": "..." }
 *
 * <p>GitHub returns: { "id": 12345, "email": "john@users.noreply.github.com", "name": "John Doe",
 * "avatar_url": "..." }
 *
 * <p>Without this class, OAuth2UserService would be full of: if (provider == GOOGLE) { ... } else
 * if (provider == GITHUB) { ... }
 *
 * <p>With this class: userInfo.getId() → works for both userInfo.getEmail() → works for both
 * userInfo.getName() → works for both
 *
 * <p>Adding GitHub (or any new provider) = add one static factory method here. OAuth2UserService
 * stays unchanged.
 */
public abstract class OAuth2UserInfo {

  protected final Map<String, Object> attributes;

  protected OAuth2UserInfo(Map<String, Object> attributes) {
    this.attributes = attributes;
  }

  /**
   * The provider's unique identifier for this user. Google: 'sub' claim (stable numeric string)
   * GitHub: 'id' field (integer, we convert to String)
   *
   * <p>This is stored as User.providerId — the primary lookup key for returning OAuth2 users. More
   * stable than email.
   */
  public abstract String getId();

  /**
   * The user's email address from the provider. Google guarantees email_verified=true for the
   * returned email. GitHub: primary email — may require a separate API call if the user has a
   * private email setting (we handle this below).
   */
  public abstract String getEmail();

  /** First name — used to populate User.name on first OAuth2 login. */
  public abstract String getFirstName();

  /** Last name — used to populate User.lastname. */
  public abstract String getLastName();

  /** Profile photo URL — stored as User.photo. Optional — providers may not always return this. */
  public abstract String getPhotoUrl();

  // ─────────────────────────────────────────────────────────────
  // FACTORY METHODS — one per provider
  // ─────────────────────────────────────────────────────────────

  public static OAuth2UserInfo ofGoogle(Map<String, Object> attributes) {
    return new GoogleOAuth2UserInfo(attributes);
  }

  public static OAuth2UserInfo ofGithub(Map<String, Object> attributes) {
    return new GithubOAuth2UserInfo(attributes);
  }

  // ─────────────────────────────────────────────────────────────
  // GOOGLE IMPLEMENTATION
  // ─────────────────────────────────────────────────────────────

  private static class GoogleOAuth2UserInfo extends OAuth2UserInfo {

    GoogleOAuth2UserInfo(Map<String, Object> attributes) {
      super(attributes);
    }

    @Override
    public String getId() {
      // 'sub' is Google's stable user identifier
      return (String) attributes.get("sub");
    }

    @Override
    public String getEmail() {
      return (String) attributes.get("email");
    }

    @Override
    public String getFirstName() {
      return (String) attributes.get("given_name");
    }

    @Override
    public String getLastName() {
      return (String) attributes.get("family_name");
    }

    @Override
    public String getPhotoUrl() {
      return (String) attributes.get("picture");
    }
  }

  // ─────────────────────────────────────────────────────────────
  // GITHUB IMPLEMENTATION
  // ─────────────────────────────────────────────────────────────

  private static class GithubOAuth2UserInfo extends OAuth2UserInfo {

    GithubOAuth2UserInfo(Map<String, Object> attributes) {
      super(attributes);
    }

    @Override
    public String getId() {
      /*
       * GitHub returns 'id' as an Integer, not a String.
       * Convert explicitly — storing as String in our domain
       * is consistent with Google's string sub.
       */
      return String.valueOf(attributes.get("id"));
    }

    @Override
    public String getEmail() {
      /*
       * GitHub users can set their email to private.
       * In that case, GitHub returns null for email in the
       * basic user scope.
       *
       * Two options:
       * A) Request 'user:email' scope → GitHub returns
       *    a separate emails array, need another API call.
       * B) Generate a synthetic email from their username:
       *    "{login}@users.noreply.github.com"
       *
       * We use the noreply email if real email is null.
       * It's unique per user and stable — good enough for
       * our uniqueness requirement. The user can update
       * their email later through account settings.
       */
      String email = (String) attributes.get("email");
      if (email == null) {
        String login = (String) attributes.get("login");
        email = login + "@users.noreply.github.com";
      }
      return email;
    }

    @Override
    public String getFirstName() {
      /*
       * GitHub has a single 'name' field, not first/last split.
       * We take everything before the first space as first name.
       * Edge cases handled: null name, single word name.
       */
      String name = (String) attributes.get("name");
      if (name == null || name.isBlank()) {
        return (String) attributes.get("login"); // fallback to username
      }
      int spaceIndex = name.indexOf(' ');
      return spaceIndex > 0 ? name.substring(0, spaceIndex) : name;
    }

    @Override
    public String getLastName() {
      String name = (String) attributes.get("name");
      if (name == null || name.isBlank()) return "";
      int spaceIndex = name.indexOf(' ');
      return spaceIndex > 0 ? name.substring(spaceIndex + 1) : "";
    }

    @Override
    public String getPhotoUrl() {
      return (String) attributes.get("avatar_url");
    }
  }
}
