import React, { Suspense, lazy } from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AppLayout } from '../layouts/AppLayout';
import { AuthLayout } from '../layouts/AuthLayout';
import { CardSkeleton } from '../components/ui';
import { GuestRoute, ProtectedRoute } from './ProtectedRoute';

const LoginPage = lazy(() => import('../pages/auth/LoginPage').then((m) => ({ default: m.LoginPage })));
const RegisterPage = lazy(() => import('../pages/auth/RegisterPage').then((m) => ({ default: m.RegisterPage })));
const DashboardPage = lazy(() => import('../pages/dashboard/DashboardPage').then((m) => ({ default: m.DashboardPage })));
const MapPage = lazy(() => import('../pages/map/MapPage').then((m) => ({ default: m.MapPage })));
const ScenicRoutesPage = lazy(() => import('../pages/routes/ScenicRoutesPage').then((m) => ({ default: m.ScenicRoutesPage })));
const GaragePage = lazy(() => import('../pages/garage/GaragePage').then((m) => ({ default: m.GaragePage })));
const FuelPage = lazy(() => import('../pages/fuel/FuelPage').then((m) => ({ default: m.FuelPage })));
const RidesPage = lazy(() => import('../pages/rides/RidesPage').then((m) => ({ default: m.RidesPage })));
const WeatherPage = lazy(() => import('../pages/weather/WeatherPage').then((m) => ({ default: m.WeatherPage })));
const CopilotPage = lazy(() => import('../pages/copilot/CopilotPage').then((m) => ({ default: m.CopilotPage })));
const ProfilePage = lazy(() => import('../pages/profile/ProfilePage').then((m) => ({ default: m.ProfilePage })));
const SettingsPage = lazy(() => import('../pages/settings/SettingsPage').then((m) => ({ default: m.SettingsPage })));

const PageLoader = () => (
  <div className="space-y-4">
    <CardSkeleton />
    <CardSkeleton />
  </div>
);

export const AppRoutes: React.FC = () => {
  return (
    <BrowserRouter>
      <Suspense fallback={<PageLoader />}>
        <Routes>
          <Route element={<GuestRoute />}>
            <Route element={<AuthLayout />}>
              <Route path="/login" element={<LoginPage />} />
              <Route path="/register" element={<RegisterPage />} />
            </Route>
          </Route>

          <Route element={<ProtectedRoute />}>
            <Route element={<AppLayout />}>
              <Route path="/" element={<DashboardPage />} />
              <Route path="/map" element={<MapPage />} />
              <Route path="/routes" element={<ScenicRoutesPage />} />
              <Route path="/garage" element={<GaragePage />} />
              <Route path="/fuel" element={<FuelPage />} />
              <Route path="/rides" element={<RidesPage />} />
              <Route path="/weather" element={<WeatherPage />} />
              <Route path="/copilot" element={<CopilotPage />} />
              <Route path="/profile" element={<ProfilePage />} />
              <Route path="/settings" element={<SettingsPage />} />
            </Route>
          </Route>

          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </Suspense>
    </BrowserRouter>
  );
};
