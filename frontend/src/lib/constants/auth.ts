export const API_BASE_URL =
  process.env.NEXT_PUBLIC_API_URL || 'http://localhost:8080';

// ─────────────────────────────────────────────────────────────────
// AUTH ENDPOINTS
// All under /api/v1/auth — unauthenticated except where noted
// ─────────────────────────────────────────────────────────────────
export const AUTH_ENDPOINTS = {
  LOGIN:          '/api/v1/auth/login',
  REGISTER:       '/api/v1/auth/register',
  LOGOUT:         '/api/v1/auth/logout',        // requires auth
  REFRESH:        '/api/v1/auth/refresh',
  VERIFY_EMAIL:   '/api/v1/auth/verify-email',
  REQUEST_RESET:  '/api/v1/auth/request-reset',
  RESET_PASSWORD: '/api/v1/auth/reset-password',
  CHANGE_PASSWORD:'/api/v1/auth/change-password', // requires auth
} as const;

// ─────────────────────────────────────────────────────────────────
// USER ENDPOINTS
// All require authentication
// ─────────────────────────────────────────────────────────────────
export const USER_ENDPOINTS = {
  ME:               '/api/v1/users/me',
  BY_ID:            (id: string) => `/api/v1/users/${id}`,
  COMPLETE_PROFILE: (id: string) => `/api/v1/users/${id}/complete-profile`,
  ALL:              '/api/v1/users',
  BY_ROLE:          (role: string) => `/api/v1/users/role/${role}`,
} as const;

// ─────────────────────────────────────────────────────────────────
// OAUTH2 ENDPOINTS
// Spring Security handles OAuth2 server-side.
// Frontend redirects to these URLs — Spring takes over from there.
// No client_id or client_secret needed on the frontend.
// ─────────────────────────────────────────────────────────────────
export const OAUTH_ENDPOINTS = {
  GOOGLE:   '/oauth2/authorize/google',
  GITHUB:   '/oauth2/authorize/github',

  CALLBACK: `${typeof window !== 'undefined' ? window.location.origin : ''}/oauth2/callback`,
} as const;

// ─────────────────────────────────────────────────────────────────
// ROLES
// ─────────────────────────────────────────────────────────────────
export const USER_ROLES = {
  PASSENGER: 'ROLE_PASSENGER',
  DRIVER:    'ROLE_DRIVER',
  ADMIN:     'ROLE_ADMIN',
} as const;

export const ROLE_DISPLAY_NAMES: Record<string, string> = {
  ROLE_PASSENGER: 'Passenger',
  ROLE_DRIVER:    'Driver',
  ROLE_ADMIN:     'Admin',
} as const;

// ─────────────────────────────────────────────────────────────────
// ERROR MESSAGES
// Match backend ErrorResponse.error codes where applicable
// ─────────────────────────────────────────────────────────────────
export const AUTH_ERRORS = {
  INVALID_CREDENTIALS: 'Invalid email or password',
  EMAIL_ALREADY_EXISTS: 'Email already registered',
  ACCOUNT_NOT_VERIFIED: 'Please verify your email before logging in',
  ACCOUNT_SUSPENDED:    'Your account has been suspended',
  PROFILE_INCOMPLETE:   'Please complete your profile to continue',
  SESSION_EXPIRED:      'Session expired. Please log in again',
  UNAUTHORIZED:         'Unauthorized access',
  FORBIDDEN:            'You do not have permission to access this resource',
  NOT_FOUND:            'Resource not found',
  SERVER_ERROR:         'Server error. Please try again later',
  NETWORK_ERROR:        'Network error. Please check your connection',
} as const;
