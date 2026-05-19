'use client';

import { useContext } from 'react';
import { AuthContext } from './context';
import { AuthContextType, User, UserRole } from '@/lib/types/auth';

/**
 * Primary hook — access all auth state and operations.
 * Must be used inside <AuthProvider>.
 */
export function useAuth(): AuthContextType {
  const context = useContext(AuthContext);

  if (context === undefined) {
    throw new Error(
      'useAuth must be used within an AuthProvider. ' +
      'Wrap your root layout with <AuthProvider>.'
    );
  }

  return context;
}

/**
 * Returns true if the current user has ALL of the specified roles.
 *
 * backend: user.roles is an array (serialized from Set<Role>)
 *
 * Usage:
 *   useHasRole('ROLE_DRIVER')                          → single role
 *   useHasRole(['ROLE_DRIVER', 'ROLE_PASSENGER'])      → must have both
 */
export function useHasRole(requiredRole: UserRole | UserRole[]): boolean {
  const { user } = useAuth();
  if (!user) return false;

  const userRoles = user.roles; // string[]

  if (Array.isArray(requiredRole)) {
    return requiredRole.every(role => userRoles.includes(role));
  }

  return userRoles.includes(requiredRole);
}

/**
 * Returns true if the current user has AT LEAST ONE of the specified roles.
 *
 * Usage:
 *   useHasAnyRole(['ROLE_DRIVER', 'ROLE_ADMIN'])  → driver OR admin
 */
export function useHasAnyRole(roles: UserRole[]): boolean {
  const { user } = useAuth();
  if (!user) return false;
  return roles.some(role => user.roles.includes(role));
}

/**
 * Returns true if the user is authenticated.
 */
export function useIsAuthenticated(): boolean {
  return useAuth().isAuthenticated;
}

/**
 * Returns the current user or null.
 */
export function useUser(): User | null {
  return useAuth().user;
}

/**
 * Returns true while auth state is initializing (first page load).
 * Use this to show a loading skeleton before rendering protected content.
 */
export function useAuthLoading(): boolean {
  return useAuth().isLoading;
}

/**
 * Returns true if the user's profile is complete.
 * OAuth2 users start with profileComplete=false until they fill
 * the required fields (CIN, phone, birthDate, sex).
 *
 * Usage:
 *   const isComplete = useProfileComplete();
 *   if (!isComplete) redirect('/complete-profile');
 */
export function useProfileComplete(): boolean {
  const { user } = useAuth();
  return user?.profileComplete ?? false;
}

/**
 * Returns true if the user's email is verified.
 * LOCAL users must verify before they can log in (PENDING state).
 * OAuth2 users are verified automatically by the provider.
 */
export function useIsVerified(): boolean {
  const { user } = useAuth();
  return user?.verified ?? false;
}
