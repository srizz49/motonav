import { doc, getDoc, updateDoc } from 'firebase/firestore';
import { db } from './firebase';
import type { User } from '../types/models';

export const profileService = {
  async getProfile(userId: string): Promise<User> {
    const snap = await getDoc(doc(db, 'users', userId));
    if (!snap.exists()) {
      throw new Error('User profile not found in Firestore.');
    }
    const d = snap.data();
    return {
      id: userId,
      name: (d.name as string) || 'MotoNav Rider',
      email: (d.email as string) || '',
      profileImageUri: (d.profileImageUri as string) || null,
      bio: (d.bio as string) || 'MotoNav Rider',
      memberSince: (d.memberSince as string) || '',
      totalRidesCount: Number(d.totalRidesCount || 0),
      totalDistanceKm: Number(d.totalDistanceKm || 0),
    };
  },

  async updateProfile(id: string, payload: { bio?: string; name?: string }): Promise<void> {
    const patch: Record<string, string> = {};
    if (payload.name !== undefined) patch.name = payload.name;
    if (payload.bio !== undefined) patch.bio = payload.bio;
    await updateDoc(doc(db, 'users', id), patch);
  },
};
