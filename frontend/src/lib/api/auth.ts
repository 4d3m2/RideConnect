import { apiClient } from './client';
import {
  User,
  LoginRequest,
  RegisterRequest,
  MessageResponse,
  CompleteProfileRequest,
  ChangePasswordRequest,
  ResetPasswordRequest,
} from '@/lib/types/auth';
import { AUTH_ENDPOINTS, USER_ENDPOINTS, OAUTH_ENDPOINTS, API_BASE_URL } from '@/lib/constants/auth';

/**
 * authApi — all authentication and user identity operations.
 *
 * Token management: NONE.
 * Tokens are in httpOnly cookies — apiClient sends them automatically.
 * This module only knows about business operations, not token mechanics.
 */
export const authApi = {

  /**
   * Authenticates with email + password.
   * Backend sets accessToken + refreshToken cookies on success.
   * Returns the authenticated User to populate frontend state.
   */
  login: (credentials: LoginRequest): Promise<User> =>
    apiClient.post<User>(AUTH_ENDPOINTS.LOGIN, credentials),

  /**
   * Registers a new account.
   * No session is created — user must verify email then login.
   * Returns a message instructing the user to check their email.
   */
  register: (data: RegisterRequest): Promise<MessageResponse> =>
    apiClient.post<MessageResponse>(AUTH_ENDPOINTS.REGISTER, data),

  /**
   * Ends the current session.
   * Backend revokes the refresh token and clears both cookies.
   */
  logout: (): Promise<void> =>
    apiClient.post<void>(AUTH_ENDPOINTS.LOGOUT),

  /**
   * Verifies email address using the token from the verification link.
   * Token is sent as a query parameter — matches backend @RequestParam.
   */
  verifyEmail: (token: string): Promise<MessageResponse> =>
    apiClient.post<MessageResponse>(
      `${AUTH_ENDPOINTS.VERIFY_EMAIL}?token=${encodeURIComponent(token)}`
    ),

  /**
   * Gets the currently authenticated user's profile.
   *
   * Called on every page load to restore session state from the cookie.
   * If the cookie is missing or expired → throws ApiError (401).
   * The AuthProvider catches this and leaves the user as unauthenticated.
   */
  getMe: (): Promise<User> =>
    apiClient.get<User>(USER_ENDPOINTS.ME),

  /**
   * Rotates the session — new cookies replace the old ones.
   * Called automatically by apiClient interceptor on 401.
   * Can also be called manually to get a fresh user object.
   *
   * No request body needed — refreshToken cookie is sent by the browser.
   */
  refreshSession: (): Promise<User> =>
    apiClient.post<User>(AUTH_ENDPOINTS.REFRESH),

  /**
   * Sends a password reset email if the address is registered.
   * Always returns the same message regardless of whether the email exists
   * (prevents email enumeration — backend enforces this).
   */
  requestPasswordReset: (email: string): Promise<MessageResponse> =>
    apiClient.post<MessageResponse>(
      `${AUTH_ENDPOINTS.REQUEST_RESET}?email=${encodeURIComponent(email)}`
    ),

  /**
   * Resets the password using the token from the reset email.
   * Backend clears all active sessions after reset.
   */
  resetPassword: (data: ResetPasswordRequest): Promise<MessageResponse> =>
    apiClient.post<MessageResponse>(AUTH_ENDPOINTS.RESET_PASSWORD, data),

  /**
   * Changes the password for the currently authenticated user.
   * Requires the current password as confirmation.
   * Backend clears all sessions after change.
   */
  changePassword: (data: ChangePasswordRequest): Promise<MessageResponse> =>
    apiClient.post<MessageResponse>(AUTH_ENDPOINTS.CHANGE_PASSWORD, data),

  /**
   * Completes the profile for an OAuth2 user.
   * Fills in fields Google/GitHub don't provide (CIN, phone, birthDate, sex).
   * Returns the updated User with profileComplete=true.
   */
  completeProfile: (userId: string, data: CompleteProfileRequest): Promise<User> =>
    apiClient.put<User>(USER_ENDPOINTS.COMPLETE_PROFILE(userId), data),

  /**
   * Initiates OAuth2 login with Google.
   * Redirects the browser to Spring Security's OAuth2 authorization endpoint.
   * Spring handles the entire OAuth2 flow — frontend is just the initiator.
   *
   * After success: Spring redirects to OAUTH_ENDPOINTS.CALLBACK?oauth2=success
   * The callback page calls authApi.getMe() to retrieve the user.
   */
  loginWithGoogle: (): void => {
    window.location.href = API_BASE_URL + OAUTH_ENDPOINTS.GOOGLE;
  },

  loginWithGithub: (): void => {
    window.location.href = API_BASE_URL + OAUTH_ENDPOINTS.GITHUB;
  },
};
