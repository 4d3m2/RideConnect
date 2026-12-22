'use client';

import { useState } from 'react';
import { authApi } from '@/lib/api/auth';
import { Button } from '@/components/ui/button';
import { Separator } from '@/components/ui/separator';
import { Chrome } from 'lucide-react';
import { Spinner } from '@/components/ui/spinner';

interface OAuthButtonsProps {
  label?: string;
}

export function OAuthButtons({
  label = 'Or continue with',
}: OAuthButtonsProps) {
  const [loading, setLoading] = useState(false);
  if (process.env.NEXT_PUBLIC_GOOGLE_ENABLED === 'false') return null;

  return (
    <div className="space-y-4">
      <div className="relative">
        <div className="absolute inset-0 flex items-center">
          <Separator />
        </div>
        <div className="relative flex justify-center text-xs uppercase">
          <span className="bg-background px-2 text-muted-foreground">
            {label}
          </span>
        </div>
      </div>

      <Button
        variant="outline"
        className="w-full"
        onClick={() => {
          setLoading(true);
          authApi.loginWithGoogle();
        }}
        disabled={loading}
        type="button"
      >
        {loading ? (
          <Spinner className="mr-2 h-4 w-4" />
        ) : (
          <Chrome className="mr-2 h-4 w-4" />
        )}
        Google
      </Button>
    </div>
  );
}
