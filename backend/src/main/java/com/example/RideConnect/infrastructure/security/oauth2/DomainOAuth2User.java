package com.example.RideConnect.infrastructure.security.oauth2;

import com.example.RideConnect.domain.entity.User;
import java.util.Collection;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.user.OAuth2User;

/**
 * DomainOAuth2User — wraps Spring's OAuth2User with our domain User.
 *
 * <p>WHY this wrapper?
 *
 * <p>After OAuth2UserService.loadUser() returns, Spring passes the OAuth2User to
 * OAuth2SuccessHandler.onAuthenticationSuccess().
 *
 * <p>The handler needs our domain User to call issueTokenPair(). Without this wrapper, the handler
 * would need to do another DB lookup to get the User from the OAuth2User's email.
 *
 * <p>With this wrapper: one DB call in OAuth2UserService, domain User carried through to the
 * handler — zero extra queries.
 */
public class DomainOAuth2User implements OAuth2User {

  private final OAuth2User delegate;
  private final User domainUser;

  public DomainOAuth2User(OAuth2User delegate, User domainUser) {
    this.delegate = delegate;
    this.domainUser = domainUser;
  }

  public User getDomainUser() {
    return domainUser;
  }

  // ── OAuth2User delegation ──────────────────────────────────────

  @Override
  public Map<String, Object> getAttributes() {
    return delegate.getAttributes();
  }

  @Override
  public Collection<? extends GrantedAuthority> getAuthorities() {
    /*
     * Use our domain user's roles for authorities —
     * not Spring's default OAuth2 authority (ROLE_USER).
     *
     * This ensures @PreAuthorize works correctly for OAuth2 users
     * using the same ROLE_PASSENGER, ROLE_DRIVER, ROLE_ADMIN
     * authority strings as credential-authenticated users.
     */
    return domainUser.getRoles().stream()
        .map(role -> new SimpleGrantedAuthority(role.name()))
        .collect(Collectors.toSet());
  }

  @Override
  public String getName() {
    return domainUser.getId().toString();
  }
}
