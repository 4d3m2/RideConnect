'use client';

import React, { useState } from 'react';
import { useForm, useWatch } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { useAuth } from '@/lib/auth/hooks';
import { validatePassword } from '@/lib/utils/validation';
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
import { AlertCircle, Check, CheckCircle2, X } from 'lucide-react';

// ----- Extended validation schema -----
const extendedPasswordResetSchema = z
  .object({
    password: z.string().min(8, 'Password must be at least 8 characters'),
    confirmPassword: z.string(),
  })
  .refine((data) => data.password === data.confirmPassword, {
    message: 'Passwords do not match',
    path: ['confirmPassword'],
  });

type PasswordResetFormData = z.infer<typeof extendedPasswordResetSchema>;

interface ResetPasswordFormProps {
  token: string;
  onSuccess?: () => void;
}

export function PasswordResetForm({
  token,
  onSuccess,
}: ResetPasswordFormProps) {
  const {
    resetPassword: resetPassword,
    isLoading,
    error,
    clearError,
  } = useAuth();
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [successMessage, setSuccessMessage] = useState<string | null>(null);

  const form = useForm<PasswordResetFormData>({
    resolver: zodResolver(extendedPasswordResetSchema),
    defaultValues: {
      password: '',
      confirmPassword: '',
    },
  });

  const password = useWatch({
    control: form.control,
    name: 'password',
  });

  const passwordRequirements = password
    ? validatePassword(password).requirements
    : {
        minLength: false,
        hasUppercase: false,
        hasLowercase: false,
        hasNumber: false,
        hasSpecialChar: false,
      };

  const onSubmit = async (data: PasswordResetFormData) => {
    try {
      setIsSubmitting(true);
      clearError();

      await resetPassword({
        token: token,
        newPassword: data.password,
      });

      setSuccessMessage(
        'Your password has been reset successfully, please login!',
      );
      onSuccess?.();
    } catch (err) {
      console.error('[ResetForm] Password reset error:', err);
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <Form {...form}>
      <form onSubmit={form.handleSubmit(onSubmit)} className="space-y-6">
        {/* Error Alert */}
        {error && (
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

        {/* Password and confirmation with requirements */}

        {/* Password requirements list */}
        <div className="bg-muted/50 p-3 rounded-md space-y-2">
          <p className="text-sm font-medium text-foreground/70">
            Password requirements:
          </p>
          <ul className="space-y-1">
            {[
              { key: 'minLength', label: 'At least 8 characters' },
              { key: 'hasUppercase', label: 'One uppercase letter (A-Z)' },
              { key: 'hasLowercase', label: 'One lowercase letter (a-z)' },
              { key: 'hasNumber', label: 'One number (0-9)' },
              {
                key: 'hasSpecialChar',
                label: 'One special character (!@#$%^&*)',
              },
            ].map((req) => {
              const isMet =
                passwordRequirements[
                  req.key as keyof typeof passwordRequirements
                ];
              return (
                <li key={req.key} className="flex items-center gap-2 text-sm">
                  {isMet ? (
                    <Check className="h-4 w-4 text-green-600" />
                  ) : (
                    <X className="h-4 w-4 text-red-600" />
                  )}
                  <span className={isMet ? 'text-green-700' : 'text-red-700'}>
                    {req.label}
                  </span>
                </li>
              );
            })}
          </ul>
        </div>

        <div className="space-y-3">
          <FormField
            control={form.control}
            name="password"
            render={({ field }) => (
              <FormItem>
                <FormLabel>New Password</FormLabel>
                <FormControl>
                  <Input
                    type="password"
                    placeholder="••••••••"
                    autoComplete="new-password"
                    disabled={isSubmitting || isLoading}
                    {...field}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />

          <FormField
            control={form.control}
            name="confirmPassword"
            render={({ field }) => (
              <FormItem>
                <FormLabel>Confirm Password</FormLabel>
                <FormControl>
                  <Input
                    type="password"
                    placeholder="••••••••"
                    autoComplete="new-password"
                    disabled={isSubmitting || isLoading}
                    {...field}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
        </div>

        <Button
          type="submit"
          className="w-full"
          disabled={isSubmitting || isLoading}
        >
          {isSubmitting || isLoading ? (
            <>
              <Spinner className="mr-2 h-4 w-4" />
              Changing Password...
            </>
          ) : (
            'Submit'
          )}
        </Button>
      </form>
    </Form>
  );
}
