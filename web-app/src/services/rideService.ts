import {
  collection,
  getDocs,
  orderBy,
  query,
  doc,
  setDoc,
} from 'firebase/firestore';
import { db } from './firebase';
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
    const q = query(
      collection(db, 'users', userId, 'rides'),
      orderBy('createdAt', 'desc')
    );
    const snap = await getDocs(q);
    return snap.docs.map((d) => {
      const data = d.data();
      return {
        id: (data.id as string) || d.id,
        title: (data.title as string) || 'Ride',
        date: (data.date as string) || '',
        distanceKm: Number(data.distanceKm || 0),
        durationMinutes: Number(data.durationMinutes || 0),
        avgSpeedKmh: Number(data.avgSpeedKmh || 0),
        fuelCostInr: Number(data.fuelCostInr || 0),
        routeType: data.routeType === 'SCENIC' ? 'SCENIC' : 'FASTEST',
        bikeModel: (data.bikeModel as string) || 'Motorcycle',
      };
    });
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
    const nowMs = Date.now();
    const rideId = `ride_${nowMs}`;
    const todayStr = new Date().toLocaleDateString('en-US', {
      month: 'short',
      day: 'numeric',
      year: 'numeric',
    });
    const avgSpeed =
      ride.durationMinutes > 0
        ? Math.round((ride.distanceKm / (ride.durationMinutes / 60)) * 10) / 10
        : 0;

    const newRide: RideHistory = {
      id: rideId,
      title: ride.title,
      date: todayStr,
      distanceKm: Math.round(ride.distanceKm * 10) / 10,
      durationMinutes: ride.durationMinutes,
      avgSpeedKmh: avgSpeed,
      fuelCostInr: Math.round(ride.fuelCostInr * 10) / 10,
      routeType: ride.routeType,
      bikeModel: ride.bikeModel,
    };

    await setDoc(doc(db, 'users', userId, 'rides', rideId), {
      ...newRide,
      createdAt: nowMs,
    });

    return newRide;
  },
};

export const fuelService = {
  async getFuelData(): Promise<FuelDataResponse> {
    try {
      const { data } = await apiClient.get<ApiResponse<FuelDataResponse>>(
        '/api/fuel/stations.php'
      );
      return unwrapApiResponse(data, 'Unable to load fuel stations.');
    } catch {
      return {
        petrolPrice: 104.5,
        stations: [
          { id: 'fs_1', name: 'Shell Highway Station', brand: 'Shell', address: 'NH-48 Km 34', distanceKm: 3.2, isOpen24Hours: true, hasAirWater: true },
          { id: 'fs_2', name: 'HP Auto Energy Point', brand: 'HPCL', address: 'Highway Bypass Rd', distanceKm: 8.5, isOpen24Hours: true, hasAirWater: true },
        ],
      };
    }
  },
};

export const extrasService = {
  async getGroupRides(): Promise<GroupRide[]> {
    const snap = await getDocs(collection(db, 'group_rides'));
    return snap.docs.map((d) => d.data() as GroupRide);
  },

  async createGroupRide(payload: {
    creatorId: string;
    title: string;
    destination: string;
    rideDate: string;
    maxRiders: number;
    description: string;
  }): Promise<{ id: string }> {
    const id = `group_${Date.now()}`;
    await setDoc(doc(db, 'group_rides', id), {
      id,
      creator_id: payload.creatorId,
      title: payload.title,
      destination: payload.destination,
      ride_date: payload.rideDate,
      max_riders: payload.maxRiders,
      current_riders: 1,
      description: payload.description,
    });
    return { id };
  },

  async getEmergencyContacts(userId: string): Promise<EmergencyContact[]> {
    const snap = await getDocs(collection(db, 'users', userId, 'emergency_contacts'));
    return snap.docs.map((d) => d.data() as EmergencyContact);
  },

  async addEmergencyContact(
    userId: string,
    payload: { contactName: string; phoneNumber: string; relationship: string }
  ): Promise<{ id: string }> {
    const id = `contact_${Date.now()}`;
    await setDoc(doc(db, 'users', userId, 'emergency_contacts', id), {
      id,
      user_id: userId,
      contact_name: payload.contactName,
      phone_number: payload.phoneNumber,
      relationship: payload.relationship,
    });
    return { id };
  },

  async getMaintenance(bikeId: string): Promise<MaintenanceRecord[]> {
    const snap = await getDocs(collection(db, 'bike_maintenance'));
    return snap.docs
      .map((d) => d.data() as MaintenanceRecord)
      .filter((r) => r.bike_id === bikeId);
  },

  async addMaintenance(payload: {
    bikeId: string;
    serviceType: string;
    odometerKm: number;
    serviceDate: string;
    costInr: number;
    notes: string;
  }): Promise<{ id: string }> {
    const id = `maint_${Date.now()}`;
    await setDoc(doc(db, 'bike_maintenance', id), {
      id,
      bike_id: payload.bikeId,
      service_type: payload.serviceType,
      odometer_km: payload.odometerKm,
      service_date: payload.serviceDate,
      cost_inr: payload.costInr,
      notes: payload.notes,
    });
    return { id };
  },
};
