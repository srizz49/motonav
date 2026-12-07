import axios, { AxiosError } from 'axios';
import type { ApiResponse } from '../types/models';

const baseURL = import.meta.env.DEV
  ? '/motonav_api'
  : import.meta.env.VITE_API_BASE_URL || 'http://localhost:3000/motonav_api';

export const apiClient = axios.create({
  baseURL,
  timeout: 10000,
  headers: {
    'Content-Type': 'application/json',
  },
});

let onSessionExpiredCallback: (() => void) | null = null;

export function registerSessionExpiredHandler(cb: () => void) {
  onSessionExpiredCallback = cb;
}

apiClient.interceptors.response.use(
  (response) => response,
  (error: AxiosError<ApiResponse<unknown>>) => {
    if (error.response?.status === 401 && onSessionExpiredCallback) {
      onSessionExpiredCallback();
    }
    const serverMsg = error.response?.data?.message;
    const message =
      serverMsg ||
      (error.code === 'ECONNABORTED'
        ? 'Request timed out. Please check your connection.'
        : error.message || 'Unable to reach MotoNav server.');
    return Promise.reject(new Error(message));
  }
);

export function unwrapApiResponse<T>(res: ApiResponse<T>, fallbackMsg = 'Request failed'): T {
  if (!res.success || res.data === null || res.data === undefined) {
    throw new Error(res.message || fallbackMsg);
  }
  return res.data;
}
