import { apiClient, unwrapApiResponse } from './apiClient';
import type { ApiResponse, User } from '../types/models';

export const authService = {
  async login(email: string, password: string): Promise<User> {
    const { data } = await apiClient.post<ApiResponse<User>>('/api/auth/login.php', {
      email: email.trim(),
      password,
    });
    return unwrapApiResponse(data, 'Invalid email or password.');
  },

  async register(name: string, email: string, password: string): Promise<User> {
    const { data } = await apiClient.post<ApiResponse<User>>('/api/auth/register.php', {
      name: name.trim(),
      email: email.trim(),
      password,
    });
    return unwrapApiResponse(data, 'Unable to create account.');
  },
};
