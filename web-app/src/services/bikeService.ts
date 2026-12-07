import {
  collection,
  deleteDoc,
  doc,
  getDocs,
  setDoc,
  writeBatch,
} from 'firebase/firestore';
import { db } from './firebase';
import type { Bike } from '../types/models';

export const bikeService = {
  async getBikes(userId: string): Promise<Bike[]> {
    const snap = await getDocs(collection(db, 'users', userId, 'bikes'));
    return snap.docs.map((d) => {
      const data = d.data();
      return {
        id: (data.id as string) || d.id,
        make: (data.make as string) || '',
        model: (data.model as string) || '',
        year: data.year ? Number(data.year) : 2024,
        mileageKmpl: Number(data.mileageKmpl || 30),
        fuelTankCapacityLitres: Number(data.fuelTankCapacityLitres || 15),
        engineCc: Number(data.engineCc || 350),
        isDefault: Boolean(data.isDefault),
        registrationNumber: (data.registrationNumber as string) || '',
      };
    });
  },

  async addBike(userId: string, bike: Omit<Bike, 'id'>): Promise<Bike> {
    const bikeId = `bike_${Date.now()}`;
    const bikesCol = collection(db, 'users', userId, 'bikes');

    if (bike.isDefault) {
      const existing = await getDocs(bikesCol);
      const batch = writeBatch(db);
      existing.docs.forEach((docSnap) => {
        batch.update(docSnap.ref, { isDefault: false });
      });
      await batch.commit();
    }

    const newBike: Bike = {
      id: bikeId,
      make: bike.make,
      model: bike.model,
      year: bike.year ?? 2024,
      mileageKmpl: bike.mileageKmpl,
      fuelTankCapacityLitres: bike.fuelTankCapacityLitres,
      engineCc: bike.engineCc ?? 350,
      isDefault: bike.isDefault,
      registrationNumber: bike.registrationNumber || '',
    };

    await setDoc(doc(bikesCol, bikeId), {
      ...newBike,
      userId,
      imageUri: '',
    });

    return newBike;
  },

  async deleteBike(userId: string, bikeId: string): Promise<void> {
    await deleteDoc(doc(db, 'users', userId, 'bikes', bikeId));
  },
};
