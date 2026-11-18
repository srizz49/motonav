# Moto Nav – Real OSM Map and Turn-by-Turn Setup

This project now connects the map screen to real OpenStreetMap tiles, the phone's location providers, Nominatim place search, and OSRM road routing.

## What is connected

1. **Map display:** the existing osmdroid MapView displays live OpenStreetMap raster tiles. Map tiles are cached by the map library while they are viewed. The map shows visible `© OpenStreetMap contributors` attribution and identifies the app with the `MotoNav-Android/1.0` User-Agent.
2. **GPS:** the map requests fine/coarse location permission and receives updates from Android's GPS/network location providers. The marker uses device location values; it is not a hardcoded point.
3. **Place search:** destination search calls Nominatim only after the rider presses Search. A selected result supplies its actual latitude/longitude to navigation.
4. **Road route:** the app requests an OSRM `driving` route from the current GPS fix to the selected destination with full GeoJSON geometry and step data. The returned road geometry is drawn on the map.
5. **Navigation screen:** the active screen now displays the same map, the route, the GPS marker, route progress, distance/ETA estimates, maneuver prompts, and Android Text-to-Speech guidance.
6. **Rerouting:** while navigation is active, the app checks the GPS position against the route. Several consecutive off-route readings trigger a new route request from the current position to the original destination.

## Test on a real Android phone

1. Open the **MotoNav** project folder in Android Studio and sync Gradle.
2. Connect a real Android phone with location services enabled.
3. Install and open Moto Nav; grant precise location permission for the best GPS experience.
4. Open the Map screen and wait for the current-location marker to appear. Use the My Location button to center the map if required.
5. Tap the search bar, enter a real address/place (for example, a road or landmark), and press **SEARCH OPENSTREETMAP**.
6. Select a result. The map should return with a destination marker and a purple route line.
7. Tap **START NAVIGATION**. Move with the phone outdoors and verify the GPS marker and route progress change.
8. Test voice guidance with the mute/unmute button. For route recalculation, move away from the route in a safe test area; do not make a sudden or unsafe maneuver while riding.

## Important service and product limitations

- The configured OSRM endpoint (`router.project-osrm.org`) is a public demonstration service, not a production navigation backend with a service-level guarantee. It can be rate-limited or unavailable. Before publishing to real users, deploy your own routing server or use a contracted routing provider.
- This integration currently requests OSRM's **`driving` profile**. It is not a dedicated motorcycle routing profile and may not apply motorcycle-specific access rules. Production motorcycle routing needs a motorcycle-aware profile/data pipeline or a provider that explicitly supports motorcycles.
- Nominatim's public endpoint is intended for modest usage and has a strict maximum of one request per second. This screen uses manual search (not autocomplete) and spaces requests; do not turn it into continuous autocomplete. For a large user base, use a hosted geocoder or your own service.
- OpenStreetMap's community tile server is best-effort, not a guaranteed commercial map-tile service. The app must keep attribution, identify itself with a stable User-Agent, respect caching, and must not bulk-download or prefetch tiles. Use a dedicated tile provider or self-host tiles for a production service with many users.
- The supplied project's map renderer is osmdroid. Its upstream repository was archived in November 2024; this update uses its last released version to avoid a high-risk map-engine migration during this repair. Plan a migration to a maintained renderer such as MapLibre Native before a long-term production release.
- Navigation tracking currently runs while the app's navigation screen is active. A dedicated Android location foreground service is still needed for reliable navigation when the app is backgrounded or the screen is locked.
- Live traffic, lane-level guidance, speed-limit data, offline route calculation, and a motorcycle-specific routing profile are not implemented in this update.

## Services used

- OpenStreetMap tile server: `https://tile.openstreetmap.org/`
- Nominatim search: `https://nominatim.openstreetmap.org/`
- OSRM routing: `https://router.project-osrm.org/`

No API key is currently required for these public endpoints. Their public-use policies and availability limits still apply.
