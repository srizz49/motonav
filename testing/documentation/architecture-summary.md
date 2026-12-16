# MotoNav Project Architecture & Defect Log

## 1. Detected Project Architecture
- **Mobile Application (`app/`)**: Native Android in Kotlin + Jetpack Compose (Material 3), minSdk 26, targetSdk/compileSdk 35, Gradle Kotlin DSL. Uses Firebase Auth + Cloud Firestore (`motonav-412f3`), `osmdroid` OpenStreetMap tiles, Google Play Services Location (`FusedLocationProviderClient` + native `LocationManager`), Retrofit + OkHttp, DataStore Preferences, and Voice TTS/Speech Recognition.
- **Website (`web-app/`)**: React 19 + TypeScript + Vite 8 + Tailwind CSS 4 + React Router 7 + Leaflet + Lucide Icons + Axios + Firebase JS SDK (`motonav-412f3`).
- **Shared Backend (`backend/`)**: Node.js HTTP server (`server.js` on port `3000`, base `/motonav_api/`) + MySQL (`motonav_db` via `mysql2`), `bcryptjs`, shared Scenic Route AI (`scenicScorer.js` calling OSRM + OSM Overpass), and Custom MotoNav AI Copilot (`copilotAi.js` with math/unit solver, domain knowledge, and Wikipedia REST lookup).
- **External APIs**: Firebase Auth/Firestore, OpenStreetMap Tiles, Nominatim Geocoding, OSRM Routing, Open-Meteo Weather, Overpass API, Wikipedia REST API.
- **Git Repository**: `https://github.com/srizz49/motonav.git` (branch `main`).

## 2. Existing Tests Preserved
- Android Unit Tests (`app/src/test/java/com/example/motonav/`): `AiCopilotTest.kt`, `ExampleUnitTest.kt`, `FuelCalculatorTest.kt`, `OfflineMlChatbotTest.kt`, `RouteViewModelTest.kt`, `ScenicRouteAiTest.kt`.
- Android Instrumentation (`app/src/androidTest/java/com/example/motonav/`): `ExampleInstrumentedTest.kt`.

## 3. Observed Security / Architecture Notes (Non-Destructive Documentation)
1. **Secondary MySQL Endpoints in `backend/server.js`**: While primary user auth/bikes/rides use Firebase Auth + Cloud Firestore, `backend/server.js` exposes `/motonav_api/api/*` endpoints without an enforced JWT/Firebase ID-token verification middleware or rate limiter; CORS is configured with `Access-Control-Allow-Origin: *`.
2. **Cleartext Local HTTP**: Android uses `127.0.0.1:3000` / `10.0.2.2:3000` for local backend development; production builds should enforce HTTPS (`usesCleartextTraffic=false`) and authenticated bearer tokens.
3. **Frontend Password Policy Consistency**: Both Android and Web enforce >= 8 chars and >= 1 uppercase letter; backend `/api/auth/register.php` should mirror identical validation if used directly.
