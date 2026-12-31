import { newPasswordSchema } from '@/lib/utils/validation';
import {
  act,
  cleanup,
  fireEvent,
  render,
  renderHook,
  screen,
  waitFor,
} from '@testing-library/react';
import { afterEach, expect, it, vi } from 'vitest';
import { RegisterForm } from '@/components/auth/RegisterForm';
import { DriverLicensePrompt } from '@/components/auth/DriverLicensePrompt';
import DashboardPage from '@/app/dashboard/page';
import ResetPasswordPage from '@/app/(auth)/reset-password/page';
import { OAuthButtons } from '@/components/auth/OAuthButtons';
import { OAuthCallbackHandler } from '@/components/auth/OAuthCallbackHandler';
import { authApi } from '@/lib/api/auth';
import { AuthProvider } from './context';
import { useAuth } from './hooks';
import { safeAvatar } from './avatar';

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
      profileComplete: true,
    }),
    register: vi.fn(),
    completeProfile: vi.fn(),
    logout: vi.fn(),
    verifyEmail: vi.fn(),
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
  ['error=other&detail=Try+later', 'Authentication failed. Please try again.'],
])('shows an error for "%s" without navigating', (query, message) => {
  params = new URLSearchParams(query);
  render(<OAuthCallbackHandler />);
  expect(screen.getByText(message)).toBeTruthy();
  expect(router.replace).not.toHaveBeenCalled();
});

it('falls back to initials and N/A for a null photo and birth date', async () => {
  render(<DashboardPage />, { wrapper: AuthProvider });
  expect(await screen.findByText('SU')).toBeTruthy();
  expect(
    screen.queryByText(/account type|salary|license|roles|passenger|driver/i),
  ).toBeNull();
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
  render(<ResetPasswordPage />, { wrapper: AuthProvider });
  expect(screen.getByText('Invalid reset token')).toBeTruthy();
  expect(authApi.resetPassword).not.toHaveBeenCalled();
});

it('submits registration without role or license fields', async () => {
  vi.mocked(authApi.register).mockResolvedValue({ message: 'Check mail' });
  render(<RegisterForm />, { wrapper: AuthProvider });
  const button = await screen.findByRole('button', { name: 'Create Account' });
  await waitFor(() => expect(button.textContent).toContain('Create Account'));
  expect(screen.queryByText(/roles|passenger|driver|license/i)).toBeNull();
  expect(screen.queryByRole('checkbox')).toBeNull();

  const fields = {
    'First Name': 'Sample',
    'Last Name': 'User',
    'Birth Date': '1990-01-01',
    CIN: '12345678',
    Address: 'Example',
    Email: 'sample@example.invalid',
    'Phone Number': '12345678',
    Password: 'synthetic sample phrase',
    'Confirm Password': 'synthetic sample phrase',
  };
  for (const [label, value] of Object.entries(fields)) {
    fireEvent.change(screen.getByLabelText(label), { target: { value } });
  }
  fireEvent.click(button);
  await waitFor(() =>
    expect(authApi.register).toHaveBeenCalledWith({
      name: 'Sample',
      lastname: 'User',
      birthDate: '1990-01-01',
      sex: 'MALE',
      cin: '12345678',
      address: 'Example',
      email: 'sample@example.invalid',
      phone: '12345678',
      password: 'synthetic sample phrase',
      photo: '',
    }),
  );
});

it('requests a license only at publication and lets the user cancel or retry', async () => {
  const publish = vi.fn().mockRejectedValueOnce(new Error('offline'));
  const cancel = vi.fn();
  render(<DriverLicensePrompt onPublish={publish} onCancel={cancel} />);
  const input = screen.getByLabelText('Driving license number');
  const submit = screen.getByRole('button', { name: 'Publish ride' });
  fireEvent.change(input, { target: { value: '  ' } });
  fireEvent.click(submit);
  expect(publish).not.toHaveBeenCalled();
  fireEvent.change(input, { target: { value: ' TEST-01 ' } });
  fireEvent.click(submit);
  expect(await screen.findByText(/could not publish/i)).toBeTruthy();
  expect(publish).toHaveBeenCalledWith('TEST-01');
  fireEvent.click(screen.getByRole('button', { name: 'Cancel' }));
  expect(cancel).toHaveBeenCalledOnce();
});

it('shows no provider by default', () => {
  vi.stubEnv('NEXT_PUBLIC_GOOGLE_ENABLED', undefined);
  const { container } = render(<OAuthButtons />);
  expect(container.childElementCount).toBe(0);
});

it('allows only approved HTTPS photo origins without credentials', () => {
  for (const value of [
    'javascript:alert(1)',
    'data:image/svg+xml,invalid',
    'https://lh3.googleusercontent.com.invalid/avatar',
    '//lh3.googleusercontent.com/avatar',
    'https://user@lh3.googleusercontent.com/avatar',
  ]) {
    expect(safeAvatar(value)).toBeUndefined();
  }
  expect(safeAvatar('https://lh3.googleusercontent.com/avatar')).toBe(
    'https://lh3.googleusercontent.com/avatar',
  );
});

it('completes only the current profile and recovers from a rejected submission', async () => {
  const account = await authApi.getMe();
  vi.mocked(authApi.getMe).mockResolvedValueOnce({
    ...account,
    id: 'owner',
    profileComplete: false,
  });
  vi.mocked(authApi.completeProfile)
    .mockRejectedValueOnce(new Error('invalid'))
    .mockResolvedValueOnce({ ...account, id: 'owner', profileComplete: true });
  render(<DashboardPage />, { wrapper: AuthProvider });
  const submit = await screen.findByRole('button', { name: 'Save profile' });
  fireEvent.change(screen.getByLabelText('CIN (8 digits)'), {
    target: { value: '12345678' },
  });
  fireEvent.change(screen.getByLabelText('Phone number'), {
    target: { value: '12345678' },
  });
  fireEvent.change(screen.getByLabelText('Birth date'), {
    target: { value: '1999-01-01' },
  });
  fireEvent.click(submit);
  expect(await screen.findByRole('alert')).toBeTruthy();
  expect(authApi.completeProfile).toHaveBeenCalledWith('owner', {
    cin: '12345678',
    phone: '12345678',
    birthDate: '1999-01-01',
    sex: 'NOT_SPECIFIED',
  });
  fireEvent.click(submit);
  await waitFor(() =>
    expect(screen.queryByRole('form', { name: 'Complete profile' })).toBeNull(),
  );
});

it('reads recovery links from the fragment', () => {
  window.history.replaceState(null, '', '/reset-password#token=synthetic');
  try {
    render(<ResetPasswordPage />, { wrapper: AuthProvider });
    expect(screen.queryByText('Invalid reset token')).toBeNull();
    expect(screen.getByText('Reset your Password')).toBeTruthy();
  } finally {
    window.history.replaceState(null, '', '/');
  }
});

it('keeps the current session visible until the server confirms logout', async () => {
  vi.mocked(authApi.logout)
    .mockRejectedValueOnce(new Error('offline'))
    .mockResolvedValueOnce(undefined);
  render(<DashboardPage />, { wrapper: AuthProvider });
  const button = await screen.findByRole('button', { name: 'Logout' });
  fireEvent.click(button);
  expect(
    await screen.findByText('Sign out failed. Please try again.'),
  ).toBeTruthy();
  expect(screen.getByRole('heading', { name: 'Dashboard' })).toBeTruthy();
  fireEvent.click(button);
  await waitFor(() => expect(router.push).toHaveBeenCalledWith('/login'));
});

it('counts code points at the password length boundaries', () => {
  expect(newPasswordSchema.safeParse('😀'.repeat(13) + 'x').success).toBe(
    false,
  );
  expect(newPasswordSchema.safeParse('😀'.repeat(127) + 'x').success).toBe(
    true,
  );
});

it('accepts long passphrases without composition rules', () => {
  expect(newPasswordSchema.safeParse('é'.repeat(70) + ' end').success).toBe(
    true,
  );
  for (const password of [
    'too short',
    'RideConnect example',
    'a'.repeat(15),
    'x'.repeat(128) + 'y',
  ]) {
    expect(newPasswordSchema.safeParse(password).success).toBe(false);
  }
});
