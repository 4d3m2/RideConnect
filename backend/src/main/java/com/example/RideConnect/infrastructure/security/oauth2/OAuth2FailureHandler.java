package com.example.RideConnect.infrastructure.security.oauth2;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * OAuth2FailureHandler — called when OAuth2 authentication fails.
 *
 * <p>Failure cases: 1. User denied consent on Google's screen 2. Email conflict (our
 * OAuth2UserService threw) 3. Unsupported provider 4. Network error calling provider's userinfo
 * endpoint 5. Provider returned invalid data
 *
 * <p>Strategy: redirect to frontend with an error parameter. The frontend reads it and shows an
 * appropriate message.
 *
 * <p>WHY redirect and not return JSON? OAuth2 is a browser flow — the browser followed a redirect
 * to Google, then Google redirected back to us. At this point we have a browser waiting for a
 * redirect response, not a fetch() call waiting for JSON. We must redirect.
 */
@Slf4j
@Component
public class OAuth2FailureHandler extends SimpleUrlAuthenticationFailureHandler {

  @Value("${app.oauth2.redirect-uri:http://localhost:3000/oauth2/callback}")
  private String frontendRedirectUri;

  @Override
  public void onAuthenticationFailure(
      HttpServletRequest request, HttpServletResponse response, AuthenticationException exception)
      throws IOException {

    String errorMessage =
        exception instanceof OAuth2AuthenticationException oauth
                && "email_conflict".equals(oauth.getError().getErrorCode())
            ? "email_conflict"
            : "oauth2_failed";
    log.warn("OAuth sign-in rejected");
    String redirectUrl =
        UriComponentsBuilder.fromUriString(frontendRedirectUri)
            .queryParam("error", errorMessage)
            .build()
            .toUriString();

    getRedirectStrategy().sendRedirect(request, response, redirectUrl);
  }
}
