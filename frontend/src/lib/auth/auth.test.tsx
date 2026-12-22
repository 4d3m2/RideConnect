import {
  act,
  cleanup,
  render,
  renderHook,
  screen,
  waitFor,
} from '@testing-library/react';
import { afterEach, expect, it, vi } from 'vitest';
import DashboardPage from '@/app/dashboard/page';
import ResetPasswordPage from '@/app/(auth)/reset-password/page';
import { OAuthButtons } from '@/components/auth/OAuthButtons';
import { OAuthCallbackHandler } from '@/components/auth/OAuthCallbackHandler';
import { authApi } from '@/lib/api/auth';
import { AuthProvider } from './context';
import { useAuth } from './hooks';

const router = { replace: vi.fn(), push: vi.fn() };
let params = new URLSearchParams();
vi.mock('next/navigation', () => ({
  useRouter: () => router,
  useSearchParams: () => params,
}));
vi.mock('@/lib/api/auth', () => ({
  authApi: {
    getMe: vi.fn().mockResolvedValue({
      name: 'Sample',
      lastname: 'User',
      birthDate: null,
      photo: null,
      roles: [],
    }),
    requestPasswordReset: vi.fn(),
    resetPassword: vi.fn(),
  },
}));

afterEach(() => {
  cleanup();
  vi.clearAllMocks();
  vi.unstubAllEnvs();
});

it('hides the provider section when Google is disabled locally', () => {
  vi.stubEnv('NEXT_PUBLIC_GOOGLE_ENABLED', 'false');
  const { container } = render(<OAuthButtons />);
  expect(container.childElementCount).toBe(0);
});

it('offers only the configured Google provider', () => {
  vi.stubEnv('NEXT_PUBLIC_GOOGLE_ENABLED', 'true');
  render(<OAuthButtons />);
  expect(screen.getByRole('button', { name: 'Google' })).toBeTruthy();
  expect(screen.queryByRole('button', { name: 'GitHub' })).toBeNull();
});

it.each([
  ['oauth2=success', '/dashboard'],
  ['', '/login'],
  ['oauth2=unknown', '/login'],
  ['oauth2=success&oauth2=failure', '/login'],
  ['oauth2=success&error=', '/login'],
])('routes callback "%s" to %s', (query, path) => {
  params = new URLSearchParams(query);
  render(<OAuthCallbackHandler />);
  expect(router.replace).toHaveBeenCalledWith(path);
});

it.each([
  [
    'oauth2=success&error=access_denied',
    'Sign in was denied by the OAuth provider.',
  ],
  ['error=invalid_scope', 'The requested permissions are invalid.'],
  ['error=unknown&detail=%20', 'Authentication failed. Please try again.'],
  ['error=other&detail=Try+later', 'Try later'],
])('shows an error for "%s" without navigating', (query, message) => {
  params = new URLSearchParams(query);
  render(<OAuthCallbackHandler />);
  expect(screen.getByText(message)).toBeTruthy();
  expect(router.replace).not.toHaveBeenCalled();
});

it('falls back to initials and N/A for a null photo and birth date', async () => {
  render(<DashboardPage />, { wrapper: AuthProvider });
  expect(await screen.findByText('SU')).toBeTruthy();
  expect(screen.getByText('Birth Date').nextElementSibling?.textContent).toBe(
    'N/A',
  );
});

it('returns the API messages for both password reset steps', async () => {
  const { result } = renderHook(useAuth, { wrapper: AuthProvider });
  await waitFor(() => expect(result.current.isLoading).toBe(false));
  vi.mocked(authApi.requestPasswordReset).mockResolvedValue({
    message: 'Requested',
  });
  vi.mocked(authApi.resetPassword).mockResolvedValue({ message: 'Changed' });
  const data = { token: 'fixture', newPassword: 'synthetic' };
  await act(async () => {
    const requested = await result.current.requestReset('test@example.invalid');
    expect(requested.message).toBe('Requested');
    expect((await result.current.resetPassword(data)).message).toBe('Changed');
  });
  expect(authApi.requestPasswordReset).toHaveBeenCalledWith(
    'test@example.invalid',
  );
  expect(authApi.resetPassword).toHaveBeenCalledWith(data);
});

it('rejects a missing token before rendering the password form', () => {
  params = new URLSearchParams('token=');
  render(<ResetPasswordPage />);
  expect(screen.getByText('Invalid reset token')).toBeTruthy();
  expect(authApi.resetPassword).not.toHaveBeenCalled();
});
