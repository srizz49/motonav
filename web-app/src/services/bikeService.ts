import { apiClient, unwrapApiResponse } from './apiClient';
import type { ApiResponse, Bike } from '../types/models';

export const bikeService = {
  async getBikes(userId: string): Promise<Bike[]> {
    const { data } = await apiClient.get<ApiResponse<Bike[]>>('/api/bikes/index.php', {
      params: { user_id: userId },
    });
    return unwrapApiResponse(data, 'Unable to load bikes.');
  },

  async addBike(
    userId: string,
    bike: Omit<Bike, 'id'>
  ): Promise<Bike> {
    const { data } = await apiClient.post<ApiResponse<Bike>>(
      '/api/bikes/index.php',
      { ...bike, userId },
      { params: { user_id: userId } }
    );
    return unwrapApiResponse(data, 'Unable to save bike.');
  },

  async deleteBike(userId: string, bikeId: string): Promise<void> {
    const { data } = await apiClient.delete<ApiResponse<null>>('/api/bikes/index.php', {
      params: { user_id: userId, id: bikeId },
    });
    if (!data.success) {
      throw new Error(data.message || 'Unable to delete bike.');
    }
  },
};
