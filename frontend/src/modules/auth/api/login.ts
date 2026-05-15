import { apiClient } from '@/lib/api-client';
import { LoginRequest, AuthTokensResponse } from '../types';

export const login = (data: LoginRequest) =>
  apiClient.request<AuthTokensResponse>('/auth/login', {
    method: 'POST',
    body: JSON.stringify(data),
  });
