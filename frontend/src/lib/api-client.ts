import { getAccessToken } from "@/modules/auth/store/auth-store";

export class ApiClient {
  private baseUrl = process.env.NEXT_PUBLIC_API_URL!;

  async request<T>(
    path: string,
    options: RequestInit = {},
  ): Promise<T> {
    const res = await fetch(`${this.baseUrl}${path}`, {
      ...options,
      headers: {
        'Content-Type': 'application/json',
        Authorization: getAccessToken()
          ? `Bearer ${getAccessToken()}`
          : '',
    },
      credentials: 'include',
    });

    if (!res.ok) {
      const error = await res.json().catch(() => ({}));
      throw error;
    }

    return res.json();
  }
}

export const apiClient = new ApiClient();
