package com.example.RideConnect.infrastructure.security;

import com.example.RideConnect.api.exception.ErrorResponse;
import com.example.RideConnect.common.response.ResponseMessages;
import com.example.RideConnect.infrastructure.security.jwt.JwtAuthFilter;
import com.example.RideConnect.infrastructure.security.oauth2.OAuth2FailureHandler;
import com.example.RideConnect.infrastructure.security.oauth2.OAuth2SuccessHandler;
import com.example.RideConnect.infrastructure.security.oauth2.OAuth2UserService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import tools.jackson.databind.ObjectMapper;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity // ← CRITICAL: activates @PreAuthorize
@RequiredArgsConstructor
public class SecurityConfig {

  private final UserDetailsServiceImpl userDetailsService;
  private final JwtAuthFilter jwtAuthFilter;
  private final ObjectMapper objectMapper; // Spring Boot auto-configures this

  // OAuth2
  private final OAuth2UserService oAuth2UserService;

  private final OAuth2FailureHandler oAuth2FailureHandler;

  // ═══════════════════════════════════════════════════════════════
  // SECURITY FILTER CHAIN — The HTTP security rules
  // ═══════════════════════════════════════════════════════════════

  @Bean
  public SecurityFilterChain securityFilterChain(
      HttpSecurity http,
      Environment environment,
      OAuth2SuccessHandler oAuth2SuccessHandler,
      @org.springframework.beans.factory.annotation.Value("${app.browser-origin}") String origin)
      throws Exception {
    http.csrf(AbstractHttpConfigurer::disable)
        .cors(cors -> {})
        .addFilterAfter(
            new BrowserWriteFilter(origin), org.springframework.web.filter.CorsFilter.class)
        .logout(AbstractHttpConfigurer::disable)
        .sessionManagement(
            session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(
            auth ->
                auth.requestMatchers(
                        HttpMethod.POST,
                        "/api/v1/auth/register",
                        "/api/v1/auth/login",
                        "/api/v1/auth/refresh",
                        "/api/v1/auth/verify-email",
                        "/api/v1/auth/request-reset",
                        "/api/v1/auth/reset-password")
                    .permitAll()
                    .requestMatchers("/oauth2/**", "/login/oauth2/**")
                    .permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/v1/users")
                    .denyAll()
                    .anyRequest()
                    .authenticated())
        .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

    if (!environment.matchesProfiles("local-no-google")) {
      http.oauth2Login(
          oauth2 ->
              oauth2
                  .authorizationEndpoint(endpoint -> endpoint.baseUri("/oauth2/authorize"))
                  .redirectionEndpoint(endpoint -> endpoint.baseUri("/login/oauth2/code/*"))
                  .userInfoEndpoint(endpoint -> endpoint.userService(oAuth2UserService))
                  .successHandler(oAuth2SuccessHandler)
                  .failureHandler(oAuth2FailureHandler));
    }

    http.exceptionHandling(
        ex ->
            ex.authenticationEntryPoint(authenticationEntryPoint())
                .accessDeniedHandler(accessDeniedHandler()));

    return http.build();
  }

  // ═══════════════════════════════════════════════════════════════
  // AUTHENTICATION PROVIDER
  // ═══════════════════════════════════════════════════════════════

  /**
   * DaoAuthenticationProvider wires together: - HOW to load a user (UserDetailsService) - HOW to
   * verify the password (PasswordEncoder)
   *
   * <p>Spring Security calls this during authentication to: 1. Load the user via
   * UserDetailsService.loadUserByUsername() 2. Verify the submitted password against the stored
   * BCrypt hash 3. Check account state flags (isEnabled, isAccountNonLocked, etc.)
   */
  @Bean
  public AuthenticationProvider authenticationProvider() {
    DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
    provider.setPasswordEncoder(passwordEncoder());
    return provider;
  }

  /**
   * AuthenticationManager — used later by the login endpoint.
   *
   * <p>When we build register() and login() in the auth phase, the login service will call:
   * authenticationManager.authenticate( new UsernamePasswordAuthenticationToken(email, password) )
   * This triggers the full authentication flow and returns the authenticated principal — from which
   * we generate a JWT.
   *
   * <p>We expose it as a bean now so it's ready when needed.
   */
  @Bean
  public AuthenticationManager authenticationManager(AuthenticationConfiguration config)
      throws Exception {
    return config.getAuthenticationManager();
  }

  // ═══════════════════════════════════════════════════════════════
  // PASSWORD ENCODER
  // ═══════════════════════════════════════════════════════════════

  @Bean
  public PasswordEncoder passwordEncoder() {
    // Version the cost and format. Continue reading unprefixed Phase 3 hashes.
    var current =
        new org.springframework.security.crypto.password.Pbkdf2PasswordEncoder(
            "",
            16,
            600000,
            org.springframework.security.crypto.password.Pbkdf2PasswordEncoder
                .SecretKeyFactoryAlgorithm.PBKDF2WithHmacSHA256);
    String id = "pbkdf2-sha256-600k";
    var encoder =
        new org.springframework.security.crypto.password.DelegatingPasswordEncoder(
            id, java.util.Map.of(id, current));
    encoder.setDefaultPasswordEncoderForMatches(new BCryptPasswordEncoder());
    return encoder;
  }

  // ═══════════════════════════════════════════════════════════════
  // CUSTOM ERROR RESPONSES FOR SECURITY FAILURES
  // ═══════════════════════════════════════════════════════════════

  /**
   * AuthenticationEntryPoint — handles UNAUTHENTICATED requests.
   *
   * <p>Fired when: a request reaches a protected endpoint with no credentials or invalid
   * credentials.
   *
   * <p>WHY a lambda instead of a separate class? The logic is two lines — a full class would be
   * over-engineering. When JWT is added, this becomes slightly more complex (distinguish "no token"
   * from "expired token") and may warrant its own class at that point.
   */
  @Bean
  public AuthenticationEntryPoint authenticationEntryPoint() {
    return (request, response, authException) -> {
      response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
      response.setContentType("application/json");

      ErrorResponse errorResponse =
          ErrorResponse.of(
              HttpStatus.UNAUTHORIZED,
              "UNAUTHORIZED",
              ResponseMessages.AUTHENTICATION.REQUIRED(),
              request.getRequestURI());

      response.getWriter().write(objectMapper.writeValueAsString(errorResponse));
    };
  }

  /**
   * AccessDeniedHandler — handles UNAUTHORIZED requests.
   *
   * <p>Fired when: an authenticated user tries to access a resource their roles don't permit.
   */
  @Bean
  public AccessDeniedHandler accessDeniedHandler() {
    return (request, response, accessDeniedException) -> {
      response.setStatus(HttpServletResponse.SC_FORBIDDEN);
      response.setContentType("application/json");

      ErrorResponse errorResponse =
          ErrorResponse.of(
              HttpStatus.FORBIDDEN,
              "FORBIDDEN",
              ResponseMessages.AUTHORIZATION.FORBIDDEN(),
              request.getRequestURI());

      response.getWriter().write(objectMapper.writeValueAsString(errorResponse));
    };
  }
}
