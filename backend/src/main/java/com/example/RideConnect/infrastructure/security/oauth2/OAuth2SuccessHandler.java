package com.example.RideConnect.infrastructure.security.oauth2;

import com.example.RideConnect.domain.entity.User;
import com.example.RideConnect.infrastructure.security.CookieService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

@Component
@RequiredArgsConstructor
public class OAuth2SuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

  private final com.example.RideConnect.application.service.AuthService auth;
  private final CookieService cookieService;

  @org.springframework.beans.factory.annotation.Value(
      "${app.oauth2.redirect-uri:http://localhost:3000/oauth2/callback}")
  private String frontendRedirectUri;

  @Override
  public void onAuthenticationSuccess(
      HttpServletRequest request, HttpServletResponse response, Authentication authentication)
      throws IOException {

    DomainOAuth2User oAuth2User = (DomainOAuth2User) authentication.getPrincipal();
    User user = oAuth2User.getDomainUser();

    try {
      var pair = auth.loginWithProvider(user.getId(), user.getAuthProvider(), user.getProviderId());
      cookieService.setTokenCookies(response, pair.accessToken(), pair.refreshToken());
    } catch (com.example.RideConnect.api.exception.UnauthorizedException denied) {
      response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
      return;
    }
    String redirectUrl =
        UriComponentsBuilder.fromUriString(frontendRedirectUri)
            .queryParam("oauth2", "success")
            /*
             * Simple signal to the frontend: OAuth2 worked.
             * Frontend calls GET /api/v1/users/me to get the user.
             * No tokens in the URL — zero exposure.
             */
            .build()
            .toUriString();

    getRedirectStrategy().sendRedirect(request, response, redirectUrl);
  }
}
