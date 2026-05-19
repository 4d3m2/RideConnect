import Link from 'next/link';
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from '@/components/ui/card';
import { RequestResetForm } from '@/components/auth/RequestResetPasswordForm';

export const metadata = {
  title: 'Forgot password - RideConnect',
  description: 'Enter your email to request a password reset',
};

export default function ForgotPasswordPage() {
  return (
    <div className="min-h-screen flex items-center justify-center bg-gradient-to-br from-background to-muted p-4">
      <Card className="w-full max-w-md">
        <CardHeader className="space-y-1">
          <CardTitle className="text-2xl font-bold">
            Forgot your Password ?
          </CardTitle>
          <CardDescription>
            Enter the email you address you used when you joined and we will
            send you a code to reset your password
          </CardDescription>
        </CardHeader>
        <CardContent className="space-y-6">
          <RequestResetForm />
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
