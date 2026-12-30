package com.example.RideConnect.infrastructure.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import org.springframework.web.filter.OncePerRequestFilter;

/** A cross-origin form cannot attach the custom header. Fetch needs a successful preflight. */
final class BrowserWriteFilter extends OncePerRequestFilter {
  private final String origin;

  BrowserWriteFilter(String origin) {
    if (!origin.matches(
        "https://[a-zA-Z0-9.-]+(:[0-9]+)?|http://(localhost|127[.]0[.]0[.]1)(:[0-9]+)?"))
      throw new IllegalArgumentException(
          "Configure one HTTPS frontend origin or loopback HTTP origin");
    this.origin = origin;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws IOException, ServletException {
    if (!Set.of("GET", "HEAD", "OPTIONS").contains(request.getMethod())
        && (!Collections.list(request.getHeaders("Origin")).equals(List.of(origin))
            || !Collections.list(request.getHeaders("X-RideConnect")).equals(List.of("1")))) {
      response.setStatus(403);
      return;
    }
    chain.doFilter(request, response);
  }
}
