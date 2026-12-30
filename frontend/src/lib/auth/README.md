# Authentication Module Documentation

This directory contains the complete authentication system for the RideConnect frontend application. It's built with security and scalability in mind, using React Context for state management and httpOnly cookies for session management.

## Architecture Overview

### Core Components

1. **Context (`context.tsx`)**
   - `AuthProvider`: Wraps the entire app and provides auth state
   - `AuthContext`: React Context containing all auth operations and state

2. **Hooks (`hooks.ts`)**
   - `useAuth()`: Main hook to access auth context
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
- The shared HTTP client sends X-RideConnect on writes. The backend checks the frontend origin. Google sign-in uses OAuth state. See [browser rules](../../../../backend/src/main/java/com/example/RideConnect/docs/AUTH.md#browser-writes-and-proxies).
- **Secure Transport**: All requests use credentials mode for cookie inclusion

### Authentication Flow
1. User logs in with email/password or OAuth
2. Backend returns httpOnly session cookie
3. Subsequent requests automatically include cookie
4. A protected request receiving 401 waits on one refresh promise. Web Locks coordinate tabs where supported. Recheck the owner endpoint after acquiring the lock and rotate only on 401. Retry the original request once. Public forms handle their own failures.
5. A rejected refresh clears the account. The dashboard guard returns signed-out visitors to login. Other failures allow a retry.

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

### Account permissions

The [account contract](../../../../backend/src/main/java/com/example/RideConnect/docs/users.md) defines the owner view used by login, refresh and the dashboard. Never request, display or store role assignments. Signup always creates a passenger. Administrative grants require a server operator.

At first publication the trip client will show `DriverLicensePrompt` only when the server requires a license. Supply the number to the same publication request. Cancel without submitting. The component is tested in isolation while the trip route is pending.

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

Use the [local launcher](../../../../LOCAL_DEVELOPMENT.md#isolated-development-services). Only public settings belong in Next.js. OAuth credentials stay on the server.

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

## Testing

The auth system can be tested with:

1. **Login Flow**: Email/password or OAuth
2. **Protected Routes**: Verify AuthGuard redirects unauthenticated users
3. **Account privacy** Check signup payloads and the dashboard for omitted permissions and sensitive fields
4. **Session Refresh**: Manually expire token and verify automatic refresh
5. **Logout**: Verify session is cleared and user is redirected

## Best Practices

1. **Always use `useAuth()` inside AuthProvider**: Place AuthProvider in root layout
2. **Protect sensitive routes**: Use `AuthGuard` for navigation. The backend enforces authorization.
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
- Check the public Google visibility flag and backend configuration
- Check that redirect URI matches OAuth provider configuration
- Verify backend OAuth endpoint implementation

### Session not persisting
- Ensure `withCredentials: true` in API client (already configured)
- Check browser cookie settings (allow httpOnly cookies)
- Verify backend sends cookies with `Set-Cookie` header

## Browser boundary

Google appears only when NEXT_PUBLIC_GOOGLE_ENABLED is true. Callback details are ignored. The owner session supplies the profile. An incomplete owner may submit missing fields on the dashboard. Render names as text and accept avatars only from the HTTPS Google photo origin. Other URLs fall back to initials. Verification and recovery use URL fragments and send JSON bodies. Keep browser analytics off authentication pages.

The Next.js proxy generates a fresh script nonce and a policy per request. Dynamic rendering supplies the nonce to Next scripts. Production JavaScript disallows eval and unapproved inline scripts. Styles retain inline support for UI primitives. Only the frontend and configured API are allowed to connect in production. Configure NEXT_PUBLIC_API_URL at build time and use the same site for both services. Rebuild if the API origin changes. See the [browser test](../../../../LOCAL_DEVELOPMENT.md#browser-journey).
