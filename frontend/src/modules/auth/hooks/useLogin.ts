'use client';

import { useMutation } from '@tanstack/react-query';
import { login } from '../api/login';
import { setAuth } from '../store/auth-store';
import { useRouter } from 'next/navigation';

export const useLogin = () => {

  const router = useRouter()

  return useMutation({
    mutationFn: login,
    onSuccess: (data) => {
      setAuth({
        accessToken: data.accessToken,
        refreshToken: data.refreshToken,
      });
      router.push('/dashboard');
    },
  });
};
