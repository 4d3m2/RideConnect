'use client';

import { Suspense } from 'react';
import { Spinner } from '@/components/ui/spinner';

import { OAuthCallbackHandler } from '@/components/auth/OAuthCallbackHandler';

/**
 * OAuth2 callback page.
 *
 * Spring Security redirects here after OAuth2 completes:
 *   Success: /oauth2/callback?oauth2=success
 *   Failure: /oauth2/callback?error=email_conflict&detail=LOCAL
 *
 * Must match app.oauth2.redirect-uri in application.yml:
 *   app.oauth2.redirect-uri: http://localhost:3000/oauth2/callback
 *
 * OAuthCallbackHandler uses useSearchParams() → requires Suspense.
 */
export default function OAuth2CallbackPage() {
  return (
    <div className="min-h-screen flex items-center justify-center bg-gradient-to-br from-background to-muted p-4">
      <Suspense
        fallback={
          <div className="flex flex-col items-center gap-4">
            <Spinner className="h-8 w-8" />
            <p className="text-sm text-muted-foreground">Completing sign in…</p>
          </div>
        }
      >
        <OAuthCallbackHandler />
      </Suspense>
    </div>
  );
}
