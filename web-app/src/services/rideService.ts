import { apiClient, unwrapApiResponse } from './apiClient';
import type {
  ApiResponse,
  EmergencyContact,
  FuelDataResponse,
  GroupRide,
  MaintenanceRecord,
  RideHistory,
} from '../types/models';

export const rideService = {
  async getRides(userId: string): Promise<RideHistory[]> {
    const { data } = await apiClient.get<ApiResponse<RideHistory[]>>('/api/rides/index.php', {
      params: { user_id: userId },
    });
    return unwrapApiResponse(data, 'Unable to load ride history.');
  },

  async recordRide(
    userId: string,
    ride: {
      title: string;
      distanceKm: number;
      durationMinutes: number;
      fuelCostInr: number;
      routeType: 'SCENIC' | 'FASTEST';
      bikeModel: string;
    }
  ): Promise<RideHistory> {
    const { data } = await apiClient.post<ApiResponse<RideHistory>>(
      '/api/rides/index.php',
      { ...ride, userId },
      { params: { user_id: userId } }
    );
    return unwrapApiResponse(data, 'Unable to record ride.');
  },
};

export const fuelService = {
  async getFuelData(): Promise<FuelDataResponse> {
    const { data } = await apiClient.get<ApiResponse<FuelDataResponse>>(
      '/api/fuel/stations.php'
    );
    return unwrapApiResponse(data, 'Unable to load fuel stations.');
  },
};

export const extrasService = {
  async getGroupRides(): Promise<GroupRide[]> {
    const { data } = await apiClient.get<ApiResponse<GroupRide[]>>('/api/groups/index.php');
    return unwrapApiResponse(data, 'Unable to load group rides.');
  },

  async createGroupRide(payload: {
    creatorId: string;
    title: string;
    destination: string;
    rideDate: string;
    maxRiders: number;
    description: string;
  }): Promise<{ id: string }> {
    const { data } = await apiClient.post<ApiResponse<{ id: string }>>(
      '/api/groups/index.php',
      payload
    );
    return unwrapApiResponse(data, 'Unable to create group ride.');
  },

  async getEmergencyContacts(userId: string): Promise<EmergencyContact[]> {
    const { data } = await apiClient.get<ApiResponse<EmergencyContact[]>>(
      '/api/emergency/contacts.php',
      { params: { user_id: userId } }
    );
    return unwrapApiResponse(data, 'Unable to load emergency contacts.');
  },

  async addEmergencyContact(
    userId: string,
    payload: { contactName: string; phoneNumber: string; relationship: string }
  ): Promise<{ id: string }> {
    const { data } = await apiClient.post<ApiResponse<{ id: string }>>(
      '/api/emergency/contacts.php',
      { ...payload, userId },
      { params: { user_id: userId } }
    );
    return unwrapApiResponse(data, 'Unable to add emergency contact.');
  },

  async getMaintenance(bikeId: string): Promise<MaintenanceRecord[]> {
    const { data } = await apiClient.get<ApiResponse<MaintenanceRecord[]>>(
      '/api/maintenance/index.php',
      { params: { bike_id: bikeId } }
    );
    return unwrapApiResponse(data, 'Unable to load maintenance logs.');
  },

  async addMaintenance(payload: {
    bikeId: string;
    serviceType: string;
    odometerKm: number;
    serviceDate: string;
    costInr: number;
    notes: string;
  }): Promise<{ id: string }> {
    const { data } = await apiClient.post<ApiResponse<{ id: string }>>(
      '/api/maintenance/index.php',
      payload
    );
    return unwrapApiResponse(data, 'Unable to save maintenance record.');
  },
};
