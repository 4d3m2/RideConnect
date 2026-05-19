# Authentication Module Documentation

This directory contains the complete authentication system for the RideConnect frontend application. It's built with security and scalability in mind, using React Context for state management and httpOnly cookies for session management.

## Architecture Overview

### Core Components

1. **Context (`context.tsx`)**
   - `AuthProvider`: Wraps the entire app and provides auth state
   - `AuthContext`: React Context containing all auth operations and state

2. **Hooks (`hooks.ts`)**
   - `useAuth()`: Main hook to access auth context
   - `useHasRole()`: Check if user has specific role(s)
   - `useIsAuthenticated()`: Check if user is logged in
   - `useUser()`: Get current user object
   - `useAuthLoading()`: Check if auth is initializing

3. **API (`../api/`)**
   - `client.ts`: Axios instance with interceptors for session management
   - `auth.ts`: Auth-specific API methods

## Security Features

### Session Management
- **httpOnly Cookies**: Session tokens stored in httpOnly cookies (not accessible to JavaScript)
- **Automatic Refresh**: API client automatically refreshes expired sessions
- **CSRF Protection**: OAuth uses state parameter for CSRF protection
- **Secure Transport**: All requests use credentials mode for cookie inclusion

### Authentication Flow
1. User logs in with email/password or OAuth
2. Backend returns httpOnly session cookie
3. Subsequent requests automatically include cookie
4. On token expiration (401), client automatically refreshes
5. If refresh fails, user is logged out and redirected to login

### Password Requirements
- Minimum 8 characters
- At least one uppercase letter
- At least one lowercase letter
- At least one number
- At least one special character

## Usage Examples

### Protected Route
```tsx
'use client';
import { AuthGuard } from '@/components/guards/AuthGuard';

export default function ProtectedPage() {
  return (
    <AuthGuard>
      <YourContent />
    </AuthGuard>
  );
}
```

### Role-Based Access
```tsx
'use client';
import { RoleGuard } from '@/components/guards/RoleGuard';

export default function DriverOnlyPage() {
  return (
    <RoleGuard requiredRole="ROLE_DRIVER">
      <DriverContent />
    </RoleGuard>
  );
}
```

### Access Auth State
```tsx
'use client';
import { useAuth, useUser, useHasRole } from '@/lib/auth/hooks';

function MyComponent() {
  const { user, isAuthenticated, logout } = useAuth();
  const isDriver = useHasRole('ROLE_DRIVER');
  const currentUser = useUser();

  return (
    <div>
      {isAuthenticated && <p>Hello {user?.firstName}</p>}
      {isDriver && <p>You are a driver</p>}
    </div>
  );
}
```

### Manual Login
```tsx
const { login } = useAuth();

try {
  await login('user@example.com', 'password');
  // User is now logged in
} catch (error) {
  console.error('Login failed:', error);
}
```

## Environment Configuration

Create a `.env.local` file in the project root:

```env
# Backend API URL (required)
NEXT_PUBLIC_API_URL=http://localhost:8080

# Google OAuth (optional)
NEXT_PUBLIC_GOOGLE_CLIENT_ID=your_client_id

# GitHub OAuth (optional)
NEXT_PUBLIC_GITHUB_CLIENT_ID=your_client_id
```

## API Integration

All auth endpoints are configured in `../constants/auth.ts`. Adjust the endpoints to match your backend API:

```typescript
export const AUTH_ENDPOINTS = {
  LOGIN: '/api/v1/auth/login',
  REGISTER: '/api/v1/auth/register',
  REFRESH_TOKEN: '/api/v1/auth/refresh-token',
  LOGOUT: '/api/v1/auth/logout',
  // ... more endpoints
}
```

## Error Handling

The auth system provides comprehensive error handling:

1. **Network Errors**: Caught by API client
2. **API Errors**: Returned with error message and details
3. **Session Expiration**: Automatic retry with token refresh
4. **OAuth Errors**: Validated and user-friendly error messages

Access errors through:
```tsx
const { error, clearError } = useAuth();

if (error) {
  <Alert>{error}</Alert>
}

clearError(); // Clear error message
```

## Extending the Auth Module

### Adding a New Auth Endpoint

1. Add to `../constants/auth.ts`:
```typescript
export const AUTH_ENDPOINTS = {
  // ... existing endpoints
  NEW_ENDPOINT: '/api/v1/auth/new-endpoint',
}
```

2. Add API method in `../api/auth.ts`:
```typescript
export const authApi = {
  // ... existing methods
  newMethod: async (data) => {
    return apiClient.post(AUTH_ENDPOINTS.NEW_ENDPOINT, data);
  }
}
```

3. Add context method in `context.tsx`:
```typescript
const newMethod = useCallback(async (data) => {
  try {
    const response = await authApi.newMethod(data);
    // Handle response
  } catch (err) {
    // Handle error
  }
}, []);
```

4. Export from hooks if needed:
```typescript
export function useNewMethod() {
  const { newMethod } = useAuth();
  return newMethod;
}
```

### Adding a New OAuth Provider

1. Add configuration in `../constants/auth.ts`:
```typescript
OAUTH_CONFIG = {
  // ... existing providers
  PROVIDER_NAME: {
    clientId: process.env.NEXT_PUBLIC_PROVIDER_CLIENT_ID,
    redirectUri: `...`,
  }
}
```

2. Add OAuth handler in `components/auth/OAuthButtons.tsx`
3. Add API method in `../api/auth.ts`

## Testing

The auth system can be tested with:

1. **Login Flow**: Email/password or OAuth
2. **Protected Routes**: Verify AuthGuard redirects unauthenticated users
3. **Role-Based Access**: Verify RoleGuard restricts access appropriately
4. **Session Refresh**: Manually expire token and verify automatic refresh
5. **Logout**: Verify session is cleared and user is redirected

## Best Practices

1. **Always use `useAuth()` inside AuthProvider**: Place AuthProvider in root layout
2. **Protect sensitive routes**: Wrap with `AuthGuard` and/or `RoleGuard`
3. **Clear errors**: Call `clearError()` after displaying error to user
4. **Handle async state**: Check `isLoading` before rendering content
5. **Validate on backend**: Never trust client-side validation alone
6. **Store secrets server-side**: OAuth client secrets should only be on backend

## Troubleshooting

### "useAuth must be used within AuthProvider"
- Ensure `AuthProvider` wraps the component using `useAuth()`
- Check that `AuthProvider` is in the root layout

### 401 Errors after token refresh
- Verify refresh endpoint works on backend
- Check that refresh token is valid
- Ensure cookies are being sent with requests

### OAuth not working
- Verify `NEXT_PUBLIC_*_CLIENT_ID` environment variables are set
- Check that redirect URI matches OAuth provider configuration
- Verify backend OAuth endpoint implementation

### Session not persisting
- Ensure `withCredentials: true` in API client (already configured)
- Check browser cookie settings (allow httpOnly cookies)
- Verify backend sends cookies with `Set-Cookie` header
