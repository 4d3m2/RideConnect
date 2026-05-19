'use client';

import React, { useState } from 'react';
import { useForm, useWatch } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { useAuth } from '@/lib/auth/hooks';
import { validatePassword } from '@/lib/utils/validation';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Checkbox } from '@/components/ui/checkbox';
import {
  Form,
  FormControl,
  FormField,
  FormItem,
  FormLabel,
  FormMessage,
} from '@/components/ui/form';
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select';
import { Alert, AlertDescription } from '@/components/ui/alert';
import { Spinner } from '@/components/ui/spinner';
import { AlertCircle, Check, CheckCircle2, X } from 'lucide-react';

// ----- Cleaned-up validation schema (no admin) -----
const extendedRegisterSchema = z
  .object({
    firstName: z.string().min(1, 'First name is required'),
    lastName: z.string().min(1, 'Last name is required'),
    birthDate: z.string().min(1, 'Birth date is required'),
    sex: z.enum(['MALE', 'FEMALE', 'OTHER']),
    cin: z.string().min(8, 'CIN must be 8 characters').max(8),
    address: z.string().min(1, 'Address is required'),
    email: z.string().email('Invalid email address'),
    phone: z.string().min(1, 'Phone number is required'),
    password: z.string().min(8, 'Password must be at least 8 characters'),
    confirmPassword: z.string(),
    photo: z.string().url('Must be a valid URL').optional().or(z.literal('')),
    // Roles limited to passenger and driver
    roles: z.array(z.enum(['ROLE_PASSENGER', 'ROLE_DRIVER'])),
    // Driver conditional field
    licenseNumber: z.string().optional(),
  })
  .refine((data) => data.password === data.confirmPassword, {
    message: 'Passwords do not match',
    path: ['confirmPassword'],
  })
  .refine(
    (data) => {
      if (data.roles.includes('ROLE_DRIVER')) {
        return data.licenseNumber && data.licenseNumber.length > 0;
      }
      return true;
    },
    {
      message: 'License number is required for drivers',
      path: ['licenseNumber'],
    },
  );

type RegisterFormData = z.infer<typeof extendedRegisterSchema>;

interface RegisterFormProps {
  onSuccess?: () => void;
}

export function RegisterForm({ onSuccess }: RegisterFormProps) {
  const { register: registerUser, isLoading, error, clearError } = useAuth();
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [successMessage, setSuccessMessage] = useState<string | null>(null);

  const form = useForm<RegisterFormData>({
    resolver: zodResolver(extendedRegisterSchema),
    defaultValues: {
      firstName: '',
      lastName: '',
      birthDate: '',
      sex: 'MALE',
      cin: '',
      address: '',
      email: '',
      phone: '',
      password: '',
      confirmPassword: '',
      photo: '',
      roles: ['ROLE_PASSENGER'],
      licenseNumber: '',
    },
  });

  const password = useWatch({
    control: form.control,
    name: 'password',
  });

  const roles =
    useWatch({
      control: form.control,
      name: 'roles',
    }) ?? [];
  const isDriver = roles.includes('ROLE_DRIVER');
  // No more isAdmin

  const passwordRequirements = password
    ? validatePassword(password).requirements
    : {
        minLength: false,
        hasUppercase: false,
        hasLowercase: false,
        hasNumber: false,
        hasSpecialChar: false,
      };

  // Disable form when loading, submitting, or after success
  const isDisabled = isSubmitting || isLoading || !!successMessage;

  const onSubmit = async (data: RegisterFormData) => {
    try {
      setIsSubmitting(true);
      clearError();

      await registerUser({
        email: data.email,
        name: data.firstName,
        lastname: data.lastName,
        password: data.password,
        phone: data.phone,
        birthDate: data.birthDate,
        sex: data.sex,
        cin: data.cin,
        address: data.address,
        photo: data.photo,
        roles: data.roles,
        licenseNumber: data.licenseNumber,
        // salary removed – no longer needed
      });

      setSuccessMessage(
        'Success! Please check your email to activate your account',
      );

      onSuccess?.();
    } catch (err) {
      console.error('[RegisterForm] Registration error:', err);
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <Form {...form}>
      <form onSubmit={form.handleSubmit(onSubmit)} className="space-y-6">
        {/* Row: First Name + Last Name */}
        <div className="grid grid-cols-2 gap-4">
          <FormField
            control={form.control}
            name="firstName"
            render={({ field }) => (
              <FormItem>
                <FormLabel>First Name</FormLabel>
                <FormControl>
                  <Input placeholder="John" disabled={isDisabled} {...field} />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="lastName"
            render={({ field }) => (
              <FormItem>
                <FormLabel>Last Name</FormLabel>
                <FormControl>
                  <Input placeholder="Doe" disabled={isDisabled} {...field} />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
        </div>

        {/* Birth Date & Sex */}
        <div className="grid grid-cols-2 gap-4">
          <FormField
            control={form.control}
            name="birthDate"
            render={({ field }) => (
              <FormItem>
                <FormLabel>Birth Date</FormLabel>
                <FormControl>
                  <Input type="date" disabled={isDisabled} {...field} />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="sex"
            render={({ field }) => (
              <FormItem>
                <FormLabel>Sex</FormLabel>
                <Select
                  onValueChange={field.onChange}
                  defaultValue={field.value}
                  disabled={isDisabled}
                >
                  <FormControl>
                    <SelectTrigger>
                      <SelectValue placeholder="Select sex" />
                    </SelectTrigger>
                  </FormControl>
                  <SelectContent>
                    <SelectItem value="MALE">Male</SelectItem>
                    <SelectItem value="FEMALE">Female</SelectItem>
                    <SelectItem value="OTHER">Other</SelectItem>
                  </SelectContent>
                </Select>
                <FormMessage />
              </FormItem>
            )}
          />
        </div>

        {/* CIN & Address */}
        <div className="grid grid-cols-2 gap-4">
          <FormField
            control={form.control}
            name="cin"
            render={({ field }) => (
              <FormItem>
                <FormLabel>CIN</FormLabel>
                <FormControl>
                  <Input
                    placeholder="National ID"
                    disabled={isDisabled}
                    {...field}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="address"
            render={({ field }) => (
              <FormItem>
                <FormLabel>Address</FormLabel>
                <FormControl>
                  <Input
                    placeholder="Street, City, Zip"
                    disabled={isDisabled}
                    {...field}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
        </div>

        {/* Email & Phone */}
        <div className="grid grid-cols-2 gap-4">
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
                    disabled={isDisabled}
                    {...field}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="phone"
            render={({ field }) => (
              <FormItem>
                <FormLabel>Phone Number</FormLabel>
                <FormControl>
                  <Input
                    type="tel"
                    placeholder="+1 (555) 000-0000"
                    autoComplete="tel"
                    disabled={isDisabled}
                    {...field}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
        </div>

        {/* Photo URL */}
        <FormField
          control={form.control}
          name="photo"
          render={({ field }) => (
            <FormItem>
              <FormLabel>Photo URL (Optional)</FormLabel>
              <FormControl>
                <Input
                  placeholder="https://example.com/photo.jpg"
                  disabled={isDisabled}
                  {...field}
                />
              </FormControl>
              <FormMessage />
            </FormItem>
          )}
        />

        {/* Roles (only passenger & driver) */}
        <FormField
          control={form.control}
          name="roles"
          render={() => (
            <FormItem>
              <FormLabel>Roles</FormLabel>
              <div className="flex flex-wrap gap-4">
                {['ROLE_PASSENGER', 'ROLE_DRIVER'].map((role) => (
                  <FormField
                    key={role}
                    control={form.control}
                    name="roles"
                    render={({ field }) => {
                      const isChecked = field.value?.includes(
                        role as 'ROLE_PASSENGER' | 'ROLE_DRIVER',
                      );
                      return (
                        <FormItem className="flex items-center space-x-2 space-y-0">
                          <FormControl>
                            <Checkbox
                              checked={isChecked}
                              onCheckedChange={(checked) => {
                                const newValue = checked
                                  ? [...field.value, role]
                                  : field.value.filter((v) => v !== role);
                                field.onChange(newValue);
                              }}
                              disabled={isDisabled}
                            />
                          </FormControl>
                          <FormLabel className="font-normal">
                            {role === 'ROLE_PASSENGER' ? 'Passenger' : 'Driver'}
                          </FormLabel>
                        </FormItem>
                      );
                    }}
                  />
                ))}
              </div>
              <FormMessage />
            </FormItem>
          )}
        />

        {/* Conditional: License Number for Driver */}
        {isDriver && (
          <FormField
            control={form.control}
            name="licenseNumber"
            render={({ field }) => (
              <FormItem>
                <FormLabel>License Number</FormLabel>
                <FormControl>
                  <Input
                    placeholder="Driver's license number"
                    disabled={isDisabled}
                    {...field}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
        )}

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

        {/* Password and confirmation */}
        <div className="space-y-3">
          <FormField
            control={form.control}
            name="password"
            render={({ field }) => (
              <FormItem>
                <FormLabel>Password</FormLabel>
                <FormControl>
                  <Input
                    type="password"
                    placeholder="••••••••"
                    autoComplete="new-password"
                    disabled={isDisabled}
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
                    disabled={isDisabled}
                    {...field}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
        </div>

        {error && (
          <Alert variant="destructive">
            <AlertCircle className="h-4 w-4" />
            <AlertDescription>{error}</AlertDescription>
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

        <Button type="submit" className="w-full" disabled={isDisabled}>
          {isSubmitting || isLoading ? (
            <>
              <Spinner className="mr-2 h-4 w-4" />
              Creating account...
            </>
          ) : successMessage ? (
            'Account Created'
          ) : (
            'Create Account'
          )}
        </Button>
      </form>
    </Form>
  );
}
