import axios, { AxiosError, type AxiosInstance } from 'axios';

/**
 * Axios client for the UnitedAir backend.
 *
 * Security note on token storage:
 *  - The JWT is held in memory (module scope) as the primary source of truth and
 *    mirrored to sessionStorage so a full page refresh keeps the session without
 *    persisting across browser restarts. This is a deliberate tradeoff: it is
 *    more XSS-exposed than an HttpOnly cookie but avoids requiring backend cookie
 *    support. For production, prefer HttpOnly + SameSite refresh cookies.
 */

export const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL as string) || 'http://localhost:8080';

const TOKEN_KEY = 'unitedair.token';

let inMemoryToken: string | null = sessionStorage.getItem(TOKEN_KEY);

export function setAuthToken(token: string | null) {
  inMemoryToken = token;
  if (token) sessionStorage.setItem(TOKEN_KEY, token);
  else sessionStorage.removeItem(TOKEN_KEY);
}

export function getAuthToken() {
  return inMemoryToken;
}

export const apiClient: AxiosInstance = axios.create({
  baseURL: API_BASE_URL,
  timeout: 120000,
  headers: { 'Content-Type': 'application/json' },
});

apiClient.interceptors.request.use((config) => {
  if (inMemoryToken) {
    config.headers = config.headers ?? {};
    config.headers.Authorization = `Bearer ${inMemoryToken}`;
  }
  return config;
});

apiClient.interceptors.response.use(
  (response) => response,
  (error: AxiosError) => {
    const status = error.response?.status;
    if (status === 401) {
      window.dispatchEvent(new CustomEvent('auth:401'));
    } else if (status === 403) {
      window.dispatchEvent(new CustomEvent('auth:403'));
    }
    return Promise.reject(error);
  },
);

/**
 * True when the error indicates the backend was unreachable (no HTTP response).
 * Used to transparently fall back to the in-browser mock backend so the app is
 * fully demoable without a running server.
 */
export function isNetworkError(error: unknown): boolean {
  if (axios.isAxiosError(error)) {
    return !error.response;
  }
  return true;
}

export function extractErrorMessage(error: unknown, fallback = 'Something went wrong.'): string {
  if (axios.isAxiosError(error)) {
    const data = error.response?.data as { message?: string; error?: string } | undefined;
    return data?.message || data?.error || error.message || fallback;
  }
  if (error instanceof Error) return error.message;
  return fallback;
}
