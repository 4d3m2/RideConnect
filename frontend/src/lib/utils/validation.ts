import { z } from 'zod';

export const loginSchema = z.object({
  email: z.string().email('Invalid email address').min(1, 'Email is required'),
  password: z
    .string()
    .min(1, 'Password is required')
    .min(8, 'Password must be at least 8 characters'),
});

export const newPasswordSchema = z.string().refine((value) => {
  const size = Array.from(value).length;
  return (
    size >= 15 &&
    size <= 128 &&
    value.trim().length > 0 &&
    new Set(value).size > 1 &&
    !/ride ?connect/i.test(value)
  );
}, 'Use 15 to 128 characters. Avoid the service name and single-character repetitions.');

export type LoginFormData = z.infer<typeof loginSchema>;

export const validateEmail = (email: string): boolean => {
  const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
  return emailRegex.test(email);
};
