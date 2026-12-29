import axios, {
  AxiosInstance,
  AxiosError,
  InternalAxiosRequestConfig,
} from 'axios';
import {
  API_BASE_URL,
  AUTH_ENDPOINTS,
  USER_ENDPOINTS,
} from '@/lib/constants/auth';
import { ApiError } from '@/lib/types/auth';

/**
 * Augment Axios config type to track retry state per request.
 * Prevents infinite retry loops: a retried request won't retry again.
 */
interface RetryableConfig extends InternalAxiosRequestConfig {
  _retry?: boolean;
}

/**
 * ApiClient — centralized HTTP client for all backend communication.
 *
 * Responsibilities:
 *    Attach cookies automatically (withCredentials)
 *    Transparent session refresh on 401
 *    Normalize all errors to ApiError shape
 *    Signal session expiry to the AuthProvider via custom event
 *
 * Token management: NONE.
 * Tokens live in httpOnly cookies — the browser sends them automatically.
 * This class never reads, stores, or passes tokens.
 */
class ApiClient {
  private readonly client: AxiosInstance;

  private refreshPromise: Promise<void> | null = null;

  constructor() {
    this.client = axios.create({
      baseURL: API_BASE_URL,
      withCredentials: true,
      timeout: 10000,
      headers: {
        'Content-Type': 'application/json',
        'X-RideConnect': '1',
        Accept: 'application/json',
      },
    });

    this.setupInterceptors();
  }

  private setupInterceptors(): void {
    this.client.interceptors.response.use(
      (response) => response,
      async (error: AxiosError<ApiError>) => {
        const original = error.config as RetryableConfig;

        if (this.shouldAttemptRefresh(error, original)) {
          return this.handleUnauthorized(original);
        }

        return Promise.reject(this.normalizeError(error));
      },
    );
  }

  /**
   * Determines whether a 401 warrants a token refresh attempt.
   *
   * We skip refresh when:
   *   - Status is not 401
   *   - Request already retried (prevents infinite loop)
   *   - The failing request IS the refresh endpoint
   *     (refresh failure = fully expired session → must re-login)
   */
  private shouldAttemptRefresh(
    error: AxiosError,
    config: RetryableConfig,
  ): boolean {
    return (
      error.response?.status === 401 &&
      !config?._retry &&
      !!config?.url &&
      (config.url.startsWith('/api/v1/users') ||
        config.url === AUTH_ENDPOINTS.LOGOUT ||
        config.url === AUTH_ENDPOINTS.CHANGE_PASSWORD)
    );
  }

  private async handleUnauthorized(
    original: RetryableConfig,
  ): Promise<unknown> {
    original._retry = true;

    this.refreshPromise ??= this.restore().finally(() => {
      this.refreshPromise = null;
    });
    await this.refreshPromise;
    return this.client(original);
  }

  private async restore(): Promise<void> {
    const rotate = async () => {
      // Another request or tab may have rotated while this one waited.
      try {
        await this.client.get(USER_ENDPOINTS.ME, {
          _retry: true,
        } as RetryableConfig);
        return;
      } catch (problem) {
        if ((problem as ApiError).status !== 401) throw problem;
      }
      await this.client.post(AUTH_ENDPOINTS.REFRESH);
    };
    try {
      if (typeof navigator !== 'undefined' && navigator.locks) {
        await navigator.locks.request('rideconnect-session', rotate);
      } else {
        await rotate();
      }
    } catch (failure) {
      if ((failure as ApiError).status === 401) this.dispatchSessionExpired();
      throw failure;
    }
  }

  private dispatchSessionExpired(): void {
    if (typeof window !== 'undefined') {
      window.dispatchEvent(new CustomEvent('auth:sessionExpired'));
    }
  }

  /**
   * Normalizes any Axios error into our ApiError shape.
   *
   * Guarantees that all thrown errors from this client have a consistent
   * structure — callers never need to check if it's an AxiosError first.
   *
   * Backend ErrorResponse shape:
   *   { status, error, message, path, timestamp, fieldErrors? }
   *
   * Network errors (no response) use sensible defaults.
   */
  private normalizeError(error: AxiosError<ApiError>): ApiError {
    if (error.response?.data?.message) {
      // Backend returned a structured ErrorResponse
      return { ...error.response.data, status: error.response.status };
    }

    // Network failure, timeout, or non-JSON response
    return {
      status: error.response?.status ?? 0,
      error: 'NETWORK_ERROR',
      message: error.message || 'Network error. Please check your connection.',
      path: error.config?.url ?? '',
      timestamp: new Date().toISOString(),
    };
  }

  // ─────────────────────────────────────────────────────────────
  // PUBLIC HTTP METHODS
  // ─────────────────────────────────────────────────────────────

  async get<T>(url: string, config?: object): Promise<T> {
    const response = await this.client.get<T>(url, config);
    return response.data;
  }

  async post<T>(url: string, data?: unknown, config?: object): Promise<T> {
    const response = await this.client.post<T>(url, data, config);
    return response.data;
  }

  async put<T>(url: string, data?: unknown, config?: object): Promise<T> {
    const response = await this.client.put<T>(url, data, config);
    return response.data;
  }

  async patch<T>(url: string, data?: unknown, config?: object): Promise<T> {
    const response = await this.client.patch<T>(url, data, config);
    return response.data;
  }

  async delete<T>(url: string, config?: object): Promise<T> {
    const response = await this.client.delete<T>(url, config);
    return response.data;
  }
}

// Singleton — one client instance for the entire application
export const apiClient = new ApiClient();
