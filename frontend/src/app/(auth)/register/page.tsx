import Link from 'next/link';
import { Suspense } from 'react';
import { RegisterForm } from '@/components/auth/RegisterForm';
import { OAuthButtons } from '@/components/auth/OAuthButtons';
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from '@/components/ui/card';
import { Spinner } from '@/components/ui/spinner';

export const metadata = {
  title: 'Register - RideConnect',
  description: 'Create a new RideConnect account',
};

function OAuthButtonsFallback() {
  return (
    <div className="flex justify-center">
      <Spinner className="h-4 w-4" />
    </div>
  );
}

export default function RegisterPage() {
  return (
    <div className="min-h-screen flex items-center justify-center bg-gradient-to-br from-background to-muted p-4">
      <Card className="w-full max-w-md">
        <CardHeader className="space-y-1">
          <CardTitle className="text-2xl font-bold">Create Account</CardTitle>
          <CardDescription>
            Join RideConnect and start your journey with us
          </CardDescription>
        </CardHeader>

        <CardContent className="space-y-6 max-h-[85vh] overflow-y-auto">
          <RegisterForm />

          <Suspense fallback={<OAuthButtonsFallback />}>
            <OAuthButtons />
          </Suspense>

          <div className="text-center text-sm">
            <span className="text-muted-foreground">
              Already have an account?{' '}
            </span>
            <Link
              href="/login"
              className="text-primary hover:underline font-semibold"
            >
              Sign in
            </Link>
          </div>
        </CardContent>
      </Card>
    </div>
  );
}
