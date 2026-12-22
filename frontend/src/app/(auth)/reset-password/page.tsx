'use client';

import { Suspense } from 'react';
import Link from 'next/link';
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from '@/components/ui/card';
import { PasswordResetForm } from '@/components/auth/ResetPasswordForm';
import { useSearchParams } from 'next/navigation';

function ResetPasswordContent() {
  const params = useSearchParams();
  const token = params.get('token');

  if (!token) {
    return <div>Invalid reset token</div>;
  }

  return (
    <div className="min-h-screen flex items-center justify-center bg-gradient-to-br from-background to-muted p-4">
      <Card className="w-full max-w-md">
        <CardHeader className="space-y-1">
          <CardTitle className="text-2xl font-bold">
            Reset your Password
          </CardTitle>
          <CardDescription>Type in your new password</CardDescription>
        </CardHeader>
        <CardContent className="space-y-6">
          <PasswordResetForm token={token} />
          <div className="text-center text-sm">
            <Link
              href="/login"
              className="text-primary hover:underline font-semibold"
            >
              Return to Sign in
            </Link>
          </div>
        </CardContent>
      </Card>
    </div>
  );
}

export default function ResetPasswordPage() {
  return (
    <Suspense
      fallback={
        <div className="min-h-screen flex items-center justify-center">
          <span className="text-muted-foreground">Loading reset page…</span>
        </div>
      }
    >
      <ResetPasswordContent />
    </Suspense>
  );
}
