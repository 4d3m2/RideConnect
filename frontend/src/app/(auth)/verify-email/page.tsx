'use client';

import { Suspense } from 'react';
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from '@/components/ui/card';
import { useMailToken } from '@/lib/auth/useMailToken';
import { EmailVerification } from '@/components/auth/EmailVerification';

function VerifyEmailContent() {
  const token = useMailToken();

  if (!token) {
    return <div>Invalid verification token</div>;
  }

  return (
    <div className="min-h-screen flex items-center justify-center bg-gradient-to-br from-background to-muted p-4">
      <Card className="w-full max-w-md">
        <CardHeader className="space-y-1">
          <CardTitle className="text-2xl font-bold">
            Verifying your email...
          </CardTitle>
          <CardDescription>Hold tight we are almost done</CardDescription>
        </CardHeader>
        <CardContent className="space-y-6">
          <EmailVerification token={token} />
          <div className="text-center text-sm"></div>
        </CardContent>
      </Card>
    </div>
  );
}

export default function VerifyEmailPage() {
  return (
    <Suspense
      fallback={
        <div className="min-h-screen flex items-center justify-center">
          <span className="text-muted-foreground">Verifying email…</span>
        </div>
      }
    >
      <VerifyEmailContent />
    </Suspense>
  );
}
