'use client';

import React, { createContext, useCallback, useEffect, useState } from 'react';
import { authApi } from '@/lib/api/auth';
import {
  AuthContextType,
  MessageResponse,
  RegisterRequest,
  ResetPasswordRequest,
  User,
} from '@/lib/types/auth';

export const AuthContext = createContext<AuthContextType | undefined>(
  undefined,
);

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [isAuthenticated, setIsAuthenticated] = useState(false);
  const [error, setError] = useState<string | null>(null);

  // ── Session restoration on mount ──────────────────────────────
  useEffect(() => {
    const restoreSession = async () => {
      try {
        setIsLoading(true);
        /*
         * getMe() uses the accessToken cookie (sent automatically).
         * Success → user was previously logged in, session still valid.
         * Failure → no valid session, user stays as unauthenticated.
         *
         * The apiClient interceptor does NOT retry /users/me on 401
         * during init — if the cookie is missing, we just show the
         * login page. We don't want a refresh loop on initial load.
         */
        const currentUser = await authApi.getMe();
        setUser(currentUser);
        setIsAuthenticated(true);
      } catch {
        // No valid session — normal state for unauthenticated visitors
        setUser(null);
        setIsAuthenticated(false);
      } finally {
        setIsLoading(false);
      }
    };

    restoreSession();
  }, []);

  // ── Session expiry event from apiClient interceptor ───────────
  useEffect(() => {
    const onSessionExpired = () => {
      setUser(null);
      setIsAuthenticated(false);
      // setError('Your session has expired. Please log in again.');
    };

    window.addEventListener('auth:sessionExpired', onSessionExpired);
    return () =>
      window.removeEventListener('auth:sessionExpired', onSessionExpired);
  }, []);

  const clearError = useCallback(() => setError(null), []);

  const login = useCallback(async (email: string, password: string) => {
    try {
      setIsLoading(true);
      setError(null);
      const user = await authApi.login({ email, password });
      setUser(user);
      setIsAuthenticated(true);
    } catch (err) {
      const message = extractMessage(err, 'Login failed');
      setError(message);
      setIsAuthenticated(false);
      throw err; // re-throw so the form can handle it
    } finally {
      setIsLoading(false);
    }
  }, []);

  const register = useCallback(
    async (data: RegisterRequest): Promise<MessageResponse> => {
      try {
        setIsLoading(true);
        setError(null);
        /*
         * register() does NOT log the user in.
         * It returns a message asking them to verify their email.
         * isAuthenticated stays false — user must verify then login.
         */
        return await authApi.register(data);
      } catch (err) {
        const message = extractMessage(err, 'Registration failed');
        setError(message);
        throw err;
      } finally {
        setIsLoading(false);
      }
    },
    [],
  );

  const requestReset = useCallback(async (email: string) => {
    try {
      setIsLoading(true);
      setError(null);

      return await authApi.requestPasswordReset(email);
    } catch (err) {
      const message = extractMessage(err, 'Request failed');
      setError(message);
      throw err;
    } finally {
      setIsLoading(false);
    }
  }, []);

  const resetPassword = useCallback(async (data: ResetPasswordRequest) => {
    try {
      setIsLoading(true);
      setError(null);

      return await authApi.resetPassword(data);
    } catch (err) {
      const message = extractMessage(err, 'Request failed');
      setError(message);
      throw err;
    } finally {
      setIsLoading(false);
    }
  }, []);

  const logout = useCallback(async () => {
    try {
      setIsLoading(true);
      setError(null);
      await authApi.logout();
    } catch {
      /*
       * Logout failed — backend might be unreachable.
       * We still clear local state — the user is effectively logged out
       * on the frontend even if the server couldn't revoke the token.
       * The token will expire naturally.
       */
    } finally {
      setUser(null);
      setIsAuthenticated(false);
      setIsLoading(false);
    }
  }, []);

  const refreshSession = useCallback(async () => {
    try {
      const updatedUser = await authApi.refreshSession();
      setUser(updatedUser);
      setIsAuthenticated(true);
    } catch {
      setUser(null);
      setIsAuthenticated(false);
      throw new Error('Session refresh failed. Please log in again.');
    }
  }, []);

  const value: AuthContextType = {
    user,
    isLoading,
    isAuthenticated,
    error,
    login,
    register,
    logout,
    resetPassword,
    requestReset,
    refreshSession,
    clearError,
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

// ─────────────────────────────────────────────────────────────────
// PRIVATE UTILITY
// ─────────────────────────────────────────────────────────────────

/**
 * Extracts a human-readable message from any thrown value.
 * Handles: ApiError (from backend), Error (standard), unknown.
 */
function extractMessage(err: unknown, fallback: string): string {
  if (err && typeof err === 'object') {
    // ApiError shape from our normalized client
    if ('message' in err && typeof err.message === 'string') {
      return err.message;
    }
  }
  return fallback;
}
