'use client';

import React, { useState, useEffect } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import {
  Form,
  FormControl,
  FormField,
  FormItem,
  FormLabel,
  FormMessage,
} from '@/components/ui/form';
import { Alert, AlertDescription } from '@/components/ui/alert';
import { Spinner } from '@/components/ui/spinner';
import { AlertCircle, CheckCircle2 } from 'lucide-react';
import { useAuth } from '@/lib/auth/hooks';

// Validation schema for password reset request
const requestResetSchema = z.object({
  email: z
    .string()
    .email('Please enter a valid email address')
    .min(1, 'Email is required'),
});

type RequestResetFormData = z.infer<typeof requestResetSchema>;

interface RequestResetFormProps {
  onSuccess?: () => void;
  onBackToLogin?: () => void;
  cooldownSeconds?: number; // configurable cooldown, default 60
}

export function RequestResetForm({
  onSuccess,
  onBackToLogin,
  cooldownSeconds = 60,
}: RequestResetFormProps) {
  const { requestReset, isLoading, error, clearError } = useAuth();
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [cooldown, setCooldown] = useState(0); // seconds left, 0 = no cooldown
  const [successMessage, setSuccessMessage] = useState<string | null>(null);

  const form = useForm<RequestResetFormData>({
    resolver: zodResolver(requestResetSchema),
    defaultValues: {
      email: '',
    },
  });

  // Timer effect for cooldown
  useEffect(() => {
    if (cooldown <= 0) return;

    const timer = setInterval(() => {
      setCooldown((prev) => {
        if (prev <= 1) {
          clearInterval(timer);
          return 0;
        }
        return prev - 1;
      });
    }, 1000);

    return () => clearInterval(timer);
  }, [cooldown]);

  const onSubmit = async (data: RequestResetFormData) => {
    // Prevent submission while cooldown is active or already submitting
    if (cooldown > 0 || isSubmitting) return;

    try {
      setIsSubmitting(true);
      clearError();
      setSuccessMessage(null);

      await requestReset(data.email);

      // Success – set cooldown and show message
      setCooldown(cooldownSeconds);
      setSuccessMessage(
        'If an account exists for that email, you will receive a password reset link shortly.',
      );
      onSuccess?.();
    } catch (err) {
      console.error('[RequestResetForm] Error:', err);
      // Error is already set in context
    } finally {
      setIsSubmitting(false);
    }
  };

  // Button is disabled during submission, loading, or cooldown
  const isButtonDisabled = isSubmitting || isLoading || cooldown > 0;
  // Email field is only disabled while submitting (not during cooldown)
  const isEmailDisabled = isSubmitting || isLoading;

  // Get button text
  const getButtonText = () => {
    if (isSubmitting) {
      return (
        <>
          <Spinner className="mr-2 h-4 w-4" />
          Sending reset link...
        </>
      );
    }
    if (cooldown > 0) {
      return `Resend available in ${cooldown}s`;
    }
    return 'Send reset link';
  };

  return (
    <Form {...form}>
      <form onSubmit={form.handleSubmit(onSubmit)} className="space-y-6">
        {/* Error Alert */}
        {error && !successMessage && (
          <Alert variant="destructive">
            <AlertCircle className="h-4 w-4" />
            <AlertDescription>{error}</AlertDescription>
          </Alert>
        )}

        {/* Success Alert */}
        {successMessage && (
          <Alert
            variant="default"
            className="border-green-500/50 bg-green-50 text-green-800 dark:bg-green-950/20 dark:text-green-400"
          >
            <CheckCircle2 className="h-4 w-4 text-green-600 dark:text-green-400" />
            <AlertDescription>{successMessage}</AlertDescription>
          </Alert>
        )}

        {/* Email Field – editable even during cooldown */}
        <FormField
          control={form.control}
          name="email"
          render={({ field }) => (
            <FormItem>
              <FormLabel>Email</FormLabel>
              <FormControl>
                <Input
                  type="email"
                  placeholder="you@example.com"
                  autoComplete="email"
                  disabled={isEmailDisabled}
                  {...field}
                />
              </FormControl>
              <FormMessage />
            </FormItem>
          )}
        />

        {/* Submit Button */}
        <Button type="submit" className="w-full" disabled={isButtonDisabled}>
          {getButtonText()}
        </Button>

        {/* Back to login link – hide during cooldown? optional, but we keep visible */}
        {onBackToLogin && (
          <div className="text-center text-sm">
            <button
              type="button"
              onClick={onBackToLogin}
              className="text-muted-foreground hover:text-primary underline-offset-4 hover:underline"
            >
              Back to login
            </button>
          </div>
        )}
      </form>
    </Form>
  );
}
