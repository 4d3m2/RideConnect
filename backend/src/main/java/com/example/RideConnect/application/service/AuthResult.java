package com.example.RideConnect.application.service;

import com.example.RideConnect.domain.entity.User;

/**
 * AuthResult — internal record passing auth data from service to controller.
 *
 * <p>NOT a DTO — never serialized to JSON. The controller extracts tokens for cookies and returns
 * only the user.
 *
 * <p>WHY not return AuthTokensResponseDto? AuthTokensResponseDto was designed as an API response
 * shape. We're moving tokens to cookies — they should never appear in the response body. Keeping
 * them in a service→controller record is the right boundary. The controller decides what to do with
 * them.
 */
public record AuthResult(User user, String accessToken, String refreshToken) {}
