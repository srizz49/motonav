# Moto Nav — Web Application

Web companion for the **Moto Nav** Android motorcycle navigation application, sharing the same Node.js REST API (`backend/server.js`) and MySQL database (`motonav_db`).

## Technology Stack
- **Frontend**: React 19, Vite, TypeScript, Tailwind CSS v4
- **Routing**: React Router DOM (lazy-loaded code-split routes)
- **Networking**: Axios (`apiClient.ts` with Vite dev proxy `/motonav_api` -> `http://localhost:3000`)
- **Maps & Weather**: Leaflet + OpenStreetMap tiles, Nominatim search, OSRM routing (`alternatives=true`), Open-Meteo 10-day forecast
- **Icons**: Lucide React

## System Architecture
```text
React + Vite Web App (web-app/)
   ├── /motonav_api/* ──▶ Node.js Backend (backend/server.js :3000) ──▶ MySQL (motonav_db)
   ├── nominatim.openstreetmap.org (Destination Search & Reverse Geocoding)
   ├── router.project-osrm.org (Real Road Routing & Scenic Alternatives)
   └── api.open-meteo.com (Live Weather & 10-Day Forecast)
```

## Folder Structure
```text
web-app/src/
├── components/
│   ├── map/LeafletMap.tsx
│   └── ui/ (Button, Input, Card, Badge, Table, Dialog, Skeleton, Toast, EmptyState)
├── layouts/ (AppLayout.tsx, AuthLayout.tsx)
├── pages/
│   ├── auth/ (LoginPage.tsx, RegisterPage.tsx)
│   ├── dashboard/DashboardPage.tsx
│   ├── map/MapPage.tsx
│   ├── routes/ScenicRoutesPage.tsx
│   ├── garage/GaragePage.tsx
│   ├── fuel/FuelPage.tsx
│   ├── rides/RidesPage.tsx
│   ├── weather/WeatherPage.tsx
│   ├── copilot/CopilotPage.tsx
│   ├── profile/ProfilePage.tsx
│   └── settings/SettingsPage.tsx
├── routes/ (AppRoutes.tsx, ProtectedRoute.tsx)
├── services/ (apiClient.ts, authService.ts, profileService.ts, bikeService.ts, rideService.ts, mapService.ts)
├── store/AuthContext.tsx
├── types/models.ts
└── utils/ (scenicScoring.ts, fuelAi.ts)
```

## Android ↔ Web Feature Parity
| Feature | Android | Web |
| :--- | :--- | :--- |
| Login & Registration | `LoginScreen`, `SignUpScreen` | `/login`, `/register` |
| Rider Dashboard | `HomeScreen` | `/` |
| Live OSM Map & Turn-by-Turn | `MapScreen` | `/map` |
| Scenic Route AI Comparison | `ScenicRouteScreen` | `/routes` |
| Motorcycle Garage + Maintenance | `BikeGarageScreen` | `/garage` |
| Fuel System AI & Stations | `FuelCalculatorScreen`, `FuelStationsScreen` | `/fuel` |
| My Trips / Ride History | `MyRidesScreen` | `/rides` |
| Riding Weather (10-Day) | `WeatherScreen` | `/weather` |
| MotoNav AI Copilot | `AiCopilotScreen` | `/copilot` |
| Profile, ICE Contacts & Group Rides | `RiderProfileScreen` | `/profile` |
| Settings & API Check | `SettingsScreen` | `/settings` |

## Installation & Execution
1. Ensure MySQL (`motonav_db`) is running and start the backend:
   ```bash
   cd ../backend
   node server.js
   ```
2. Configure `web-app/.env` (see `.env.example`):
   ```env
   VITE_API_BASE_URL=http://localhost:3000/motonav_api
   ```
3. Install dependencies and start the dev server:
   ```bash
   cd web-app
   npm install
   npm run dev
   ```
4. Build for production:
   ```bash
   npm run build
   ```

## Known Limitations
- Live MySQL operations require `backend/server.js` running on port `3000` with MySQL active (`motonav_db`).
- Browser Geolocation requires HTTPS or `localhost` and user permission.
