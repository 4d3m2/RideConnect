'use client';

import { useState } from 'react';
import { authApi } from '@/lib/api/auth';
import { Button } from '@/components/ui/button';
import { Separator } from '@/components/ui/separator';
import { Github, Chrome } from 'lucide-react';
import { Spinner } from '@/components/ui/spinner';

interface OAuthButtonsProps {
  label?: string;
}

export function OAuthButtons({
  label = 'Or continue with',
}: OAuthButtonsProps) {
  const [loadingProvider, setLoadingProvider] = useState<
    'google' | 'github' | null
  >(null);

  const handleGoogleLogin = () => {
    setLoadingProvider('google');
    /*
     * authApi.loginWithGoogle() does:
     *   window.location.href = 'http://localhost:8080/oauth2/authorize/google'
     *
     * Spring Security intercepts that URL, builds Google's consent URL,
     * and redirects the browser. We never touch client IDs or secrets.
     * Spring handles the entire OAuth2 dance.
     *
     * The loading spinner will show briefly before the browser navigates away.
     * We don't reset loading state because the page is navigating away.
     */
    authApi.loginWithGoogle();
  };

  const handleGithubLogin = () => {
    setLoadingProvider('github');
    authApi.loginWithGithub();
  };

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

      <div className="grid grid-cols-2 gap-4">
        <Button
          variant="outline"
          onClick={handleGoogleLogin}
          disabled={loadingProvider !== null}
          type="button"
        >
          {loadingProvider === 'google' ? (
            <Spinner className="mr-2 h-4 w-4" />
          ) : (
            <Chrome className="mr-2 h-4 w-4" />
          )}
          Google
        </Button>

        <Button
          variant="outline"
          onClick={handleGithubLogin}
          disabled={loadingProvider !== null}
          type="button"
        >
          {loadingProvider === 'github' ? (
            <Spinner className="mr-2 h-4 w-4" />
          ) : (
            <Github className="mr-2 h-4 w-4" />
          )}
          GitHub
        </Button>
      </div>
    </div>
  );
}
