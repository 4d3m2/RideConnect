'use client';

import { useEffect } from 'react';
import { useRouter, useSearchParams } from 'next/navigation';
import { Spinner } from '@/components/ui/spinner';
import { Alert, AlertDescription } from '@/components/ui/alert';
import { Button } from '@/components/ui/button';
import Link from 'next/link';

export function OAuthCallbackHandler() {
  const router = useRouter();
  const searchParams = useSearchParams();

  const oauth2Result = searchParams.get('oauth2');
  const error = searchParams.get('error');
  const detail = searchParams.get('detail');

  const errorMessage = error ? resolveErrorMessage(error, detail) : null;

  useEffect(() => {
    if (
      oauth2Result === 'success' &&
      searchParams.getAll('oauth2').length === 1 &&
      error === null
    ) {
      router.replace('/dashboard');
      return;
    }

    if (!error) {
      router.replace('/login');
    }
  }, [oauth2Result, error, router, searchParams]);

  // ── Error state ────────────────────────────────────────────────
  if (errorMessage) {
    return (
      <div className="w-full max-w-md space-y-4 p-6">
        <Alert variant="destructive">
          <AlertDescription>{errorMessage}</AlertDescription>
        </Alert>

        <Button asChild className="w-full">
          <Link href="/login">Back to Login</Link>
        </Button>
      </div>
    );
  }

  // ── Loading state ──────────────────────────────────────────────
  return (
    <div className="flex flex-col items-center gap-4">
      <Spinner className="h-8 w-8" />
      <p className="text-sm text-muted-foreground">Completing sign in…</p>
    </div>
  );
}

function resolveErrorMessage(error: string, detail: string | null): string {
  if (detail?.trim()) {
    return detail;
  }

  switch (error) {
    case 'access_denied':
      return 'Sign in was denied by the OAuth provider.';
    case 'invalid_scope':
      return 'The requested permissions are invalid.';
    default:
      return 'Authentication failed. Please try again.';
  }
}
