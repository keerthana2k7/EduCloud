import axios from 'axios';
import { readCookie } from '../utils/format';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api/v1';

// Access token lives strictly in JS memory (never localStorage/sessionStorage).
let accessToken = null;
let refreshPromise = null;
let authFailureHandler = null;

export function setAccessToken(token) {
  accessToken = token || null;
}

export function getAccessToken() {
  return accessToken;
}

export function registerAuthFailureHandler(handler) {
  authFailureHandler = handler;
}

export const api = axios.create({
  baseURL: API_BASE_URL,
  withCredentials: true,
  headers: {
    'Content-Type': 'application/json',
  },
  timeout: 15000,
});

// Separate raw client for CSRF & refresh calls to avoid interceptor recursion.
const rawClient = axios.create({
  baseURL: API_BASE_URL,
  withCredentials: true,
  headers: {
    'Content-Type': 'application/json',
  },
  timeout: 15000,
});

export async function ensureCsrfToken() {
  const existing = readCookie('XSRF-TOKEN');
  if (existing) return existing;
  const response = await rawClient.get('/auth/csrf');
  return response?.data?.token || readCookie('XSRF-TOKEN') || '';
}

/**
 * Performs a single-flight refresh token rotation using the HttpOnly refresh cookie
 * and double-submit CSRF header. Concurrent 401 callers share the same promise so
 * the rotating token is never replayed (preventing false TOKEN_REUSE_DETECTED).
 */
export async function performSilentRefresh() {
  if (!refreshPromise) {
    refreshPromise = (async () => {
      const csrfToken = await ensureCsrfToken();
      const response = await rawClient.post(
        '/auth/refresh',
        {},
        {
          headers: csrfToken ? { 'X-XSRF-TOKEN': csrfToken } : {},
        }
      );
      const data = response.data;
      setAccessToken(data.accessToken);
      return data;
    })().finally(() => {
      refreshPromise = null;
    });
  }
  return refreshPromise;
}

api.interceptors.request.use((config) => {
  if (accessToken && !config.headers.Authorization) {
    config.headers.Authorization = `Bearer ${accessToken}`;
  }
  return config;
});

const NO_REFRESH_PATHS = ['/auth/login', '/auth/refresh', '/auth/logout', '/auth/csrf'];

api.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error?.config;
    const status = error?.response?.status;
    const url = originalRequest?.url || '';
    const isAuthEndpoint = NO_REFRESH_PATHS.some((path) => url.includes(path));

    if (status === 401 && originalRequest && !originalRequest._retry && !isAuthEndpoint) {
      originalRequest._retry = true;
      try {
        const refreshed = await performSilentRefresh();
        originalRequest.headers = originalRequest.headers || {};
        originalRequest.headers.Authorization = `Bearer ${refreshed.accessToken}`;
        return api(originalRequest);
      } catch (refreshError) {
        setAccessToken(null);
        authFailureHandler?.();
        return Promise.reject(refreshError);
      }
    }

    return Promise.reject(error);
  }
);
