'use client';

import React, { useEffect, useRef, useState } from 'react';
import { useRouter } from 'next/navigation';
import { Button } from '@/components/ui/button';
import { Alert, AlertDescription } from '@/components/ui/alert';
import { Spinner } from '@/components/ui/spinner';
import { AlertCircle, CheckCircle2 } from 'lucide-react';
import { authApi } from '@/lib/api/auth';

interface EmailVerificationProps {
  token: string;
  onSuccess?: () => void;
}

export function EmailVerification({
  token,
  onSuccess,
}: EmailVerificationProps) {
  const router = useRouter();

  const [isVerifying, setIsVerifying] = useState(Boolean(token));
  const [successMessage, setSuccessMessage] = useState<string | null>(null);
  const [errorMessage, setErrorMessage] = useState<string | null>(
    token ? null : 'Missing verification token.',
  );

  const submitted = useRef<string | null>(null);
  useEffect(() => {
    if (!token || submitted.current === token) {
      return;
    }

    submitted.current = token;
    const verify = async () => {
      try {
        setErrorMessage(null);

        await authApi.verifyEmail(token);

        setSuccessMessage('Your email has been verified successfully!');
        onSuccess?.();
      } catch (err: unknown) {
        const message =
          err instanceof Error
            ? err.message
            : 'Email verification failed. The link may be invalid or expired.';

        setErrorMessage(message);
      } finally {
        setIsVerifying(false);
      }
    };

    void verify();
  }, [token, onSuccess]);

  const handleGoToLogin = () => {
    router.push('/login');
  };

  return (
    <div className="space-y-6">
      {errorMessage && (
        <Alert variant="destructive">
          <AlertCircle className="h-4 w-4" />
          <AlertDescription>{errorMessage}</AlertDescription>
        </Alert>
      )}

      {successMessage && (
        <Alert
          variant="default"
          className="border-green-500/50 bg-green-50 text-green-800 dark:bg-green-950/20 dark:text-green-400"
        >
          <CheckCircle2 className="h-4 w-4 text-green-600 dark:text-green-400" />
          <AlertDescription>{successMessage}</AlertDescription>
        </Alert>
      )}

      <Button
        type="button"
        className="w-full"
        disabled={isVerifying || !!errorMessage}
        onClick={successMessage ? handleGoToLogin : undefined}
      >
        {isVerifying ? (
          <>
            <Spinner className="mr-2 h-4 w-4" />
            Verifying your email…
          </>
        ) : successMessage ? (
          'Go to Login'
        ) : (
          'Verification failed'
        )}
      </Button>
    </div>
  );
}
