import { apiClient, unwrapApiResponse } from './apiClient';
import type { ApiResponse, User } from '../types/models';

export const profileService = {
  async getProfile(userId: string): Promise<User> {
    const { data } = await apiClient.get<ApiResponse<User>>('/api/profile/get.php', {
      params: { user_id: userId },
    });
    return unwrapApiResponse(data, 'Unable to load profile.');
  },

  async updateProfile(id: string, payload: { bio?: string; name?: string }): Promise<void> {
    const { data } = await apiClient.post<ApiResponse<null>>('/api/profile/update.php', {
      id,
      ...payload,
    });
    if (!data.success) {
      throw new Error(data.message || 'Unable to update profile.');
    }
  },
};
