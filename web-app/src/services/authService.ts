import {
  createUserWithEmailAndPassword,
  reload,
  sendEmailVerification,
  sendPasswordResetEmail,
  signInWithEmailAndPassword,
  signOut,
  updateProfile,
  type User as FirebaseUser,
} from 'firebase/auth';
import { doc, getDoc, setDoc } from 'firebase/firestore';
import { auth, db } from './firebase';
import type { User } from '../types/models';

export const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;

export function validateEmailFormat(email: string): string | null {
  const clean = email.trim();
  if (!clean || !EMAIL_REGEX.test(clean)) {
    return 'Please enter a valid email address.';
  }
  return null;
}

export function validatePasswordStrength(password: string): string | null {
  if (password.length < 8) {
    return 'Password must be at least 8 characters.';
  }
  if (!/[A-Z]/.test(password)) {
    return 'Password must contain at least one uppercase letter (A-Z).';
  }
  return null;
}

export type AuthResult =
  | { status: 'authenticated'; user: User }
  | { status: 'verification_required'; email: string; message: string };

async function syncFirestoreUser(fbUser: FirebaseUser, explicitName?: string): Promise<User> {
  const uid = fbUser.uid;
  const email = fbUser.email || '';
  const fallbackName =
    explicitName?.trim() ||
    fbUser.displayName?.trim() ||
    email.split('@')[0] ||
    'MotoNav Rider';
  const memberSince = new Date().toLocaleDateString('en-US', { month: 'long', year: 'numeric' });

  const userRef = doc(db, 'users', uid);
  const snap = await getDoc(userRef);

  if (snap.exists()) {
    const d = snap.data();
    await setDoc(userRef, { emailVerified: fbUser.emailVerified }, { merge: true });
    return {
      id: uid,
      name: (d.name as string) || fallbackName,
      email: (d.email as string) || email,
      profileImageUri: (d.profileImageUri as string) || null,
      bio: (d.bio as string) || 'MotoNav Rider',
      memberSince: (d.memberSince as string) || memberSince,
      totalRidesCount: Number(d.totalRidesCount || 0),
      totalDistanceKm: Number(d.totalDistanceKm || 0),
    };
  }

  const profileData = {
    id: uid,
    name: fallbackName,
    email,
    bio: 'MotoNav Rider',
    memberSince,
    emailVerified: fbUser.emailVerified,
    totalRidesCount: 0,
    totalDistanceKm: 0,
  };
  await setDoc(userRef, profileData);
  return profileData;
}

export const authService = {
  async login(email: string, password: string): Promise<AuthResult> {
    const emailErr = validateEmailFormat(email);
    if (emailErr) throw new Error(emailErr);
    if (!password) throw new Error('Password is required.');

    const cred = await signInWithEmailAndPassword(auth, email.trim(), password);
    await reload(cred.user);
    const syncedUser = await syncFirestoreUser(cred.user);

    if (!cred.user.emailVerified) {
      return {
        status: 'verification_required',
        email: syncedUser.email,
        message: `Your email (${syncedUser.email}) is not verified yet. Please click the verification link in your inbox, then click "I've Verified — Continue".`,
      };
    }

    return { status: 'authenticated', user: syncedUser };
  },

  async register(name: string, email: string, password: string): Promise<AuthResult> {
    const cleanName = name.trim();
    if (cleanName.length < 2) {
      throw new Error('Full name must be at least 2 characters.');
    }
    const emailErr = validateEmailFormat(email);
    if (emailErr) throw new Error(emailErr);
    const pwdErr = validatePasswordStrength(password);
    if (pwdErr) throw new Error(pwdErr);

    const cred = await createUserWithEmailAndPassword(auth, email.trim(), password);
    await updateProfile(cred.user, { displayName: cleanName });
    await syncFirestoreUser(cred.user, cleanName);
    await sendEmailVerification(cred.user);

    return {
      status: 'verification_required',
      email: cred.user.email || email.trim(),
      message: `Verification email sent to ${email.trim()}. Check your inbox (and spam), click the link, then click "I've Verified — Continue".`,
    };
  },

  async checkVerification(): Promise<AuthResult> {
    const cur = auth.currentUser;
    if (!cur) throw new Error('No active session. Please log in again.');
    await reload(cur);
    if (!cur.emailVerified) {
      return {
        status: 'verification_required',
        email: cur.email || '',
        message: `Email ${cur.email} is not verified yet. Click the link in your inbox and try again.`,
      };
    }
    const syncedUser = await syncFirestoreUser(cur);
    return { status: 'authenticated', user: syncedUser };
  },

  async resendVerification(): Promise<void> {
    const cur = auth.currentUser;
    if (!cur) throw new Error('Please log in first to resend the verification email.');
    await sendEmailVerification(cur);
  },

  async sendPasswordReset(email: string): Promise<void> {
    const emailErr = validateEmailFormat(email);
    if (emailErr) throw new Error(emailErr);
    await sendPasswordResetEmail(auth, email.trim());
  },

  async logout(): Promise<void> {
    await signOut(auth);
  },
};
