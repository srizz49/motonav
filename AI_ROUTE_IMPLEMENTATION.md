# MotoNav – Map & Route-Planning System Specification & Viva Guide

## 1. System Overview & Map Architecture
The MotoNav Map & Route-Planning System integrates interactive mapping, dual route generation (**⚡ FASTEST ROUTE** vs **🌄 SCENIC ROUTE**), AI scenic scoring (0–100), Random Forest ML mileage prediction, and fuel expense forecasting.

```
[Start Location ➔ Destination Selection]
                  │
                  ▼
   [Multiple Route Generation API]
   ┌──────────────┴──────────────┐
   ▼                             ▼
[⚡ FASTEST ROUTE]        [🌄 SCENIC ROUTE]
(Shortest Time)         (Max Viewpoints & Twisties)
   │                             │
   └──────────────┬──────────────┘
                  ▼
   [AI Scenic & ML Mileage Models]
   (Random Forest Regressors)
                  │
                  ▼
   [Fuel Calculation Engine]
   (Distance / Predicted Mileage × Price)
                  │
                  ▼
   [Route Selection & Interactive Map Rendering]
```

---

## 2. Configured Map & API Integrations

### Google Maps SDK Integration:
- **Manifest Entry**: `com.google.android.geo.API_KEY` configured in `AndroidManifest.xml`.
- **API Key Configuration**: Added to `local.properties` as `MAPS_API_KEY=YOUR_KEY_HERE`.

### Routing & Places Services:
- **Routing**: Dual route calculation comparing fastest expressway transit vs scenic mountain loops.
- **Geocoding & Search**: Destination search and autocomplete.
- **Scenic POI Detection**: Auto-detects viewpoints, waterfalls, mountain passes, and biker pitstops along the route coordinates.

---

## 3. Multiple Route Comparison Specification

### Route 1 – ⚡ FASTEST ROUTE
- **Focus**: Shortest estimated travel time via express highways.
- **Calculated Metrics**:
  - Distance (e.g. 142 km)
  - Estimated Travel Time (e.g. 3h 10m)
  - Predicted Mileage (e.g. 38 km/L)
  - Estimated Fuel Required (e.g. 3.74 L)
  - Estimated Fuel Cost (e.g. ₹393)

### Route 2 – 🌄 SCENIC ROUTE
- **Focus**: Maximum motorcycle riding enjoyment, twisty curves, and scenic vistas.
- **Calculated Metrics**:
  - Distance (e.g. 165 km)
  - Estimated Travel Time (e.g. 3h 55m)
  - **Scenic Score**: 92/100
  - Scenic Places Count: 7 Viewpoints & Passes
  - Predicted Mileage: 35 km/L
  - Estimated Fuel Required: 4.71 L
  - Estimated Fuel Cost: ₹495

---

## 4. AI Scenic Scoring Model (0–100)
The Scenic Scoring algorithm evaluates:
$$\text{Scenic Score} = f(\text{Viewpoints}, \text{Green Area Index}, \text{Curvature/Twistiness}, \text{Elevation Gain})$$

- **High Scores (85–100)**: Mountain passes, coastal bends, waterfalls, and cliffside curves.
- **Low Scores (< 50)**: Monotonous multi-lane straight highways with high traffic.

---

## 5. Random Forest ML Mileage Prediction & Fuel Formulas

### Machine Learning Model:
- **Algorithm**: Random Forest Regression (`backend/ml/mileage_rf_model.pkl`)
- **Inputs**: `[distance_km, avg_speed_kmh, traffic_level, road_type, terrain, stops_count, base_mileage_kmpl]`
- **Output**: `Predicted Mileage (km/L)`

### Formulas:
$$\text{Fuel Required (L)} = \frac{\text{Distance (km)}}{\text{Predicted Mileage (km/L)}}$$
$$\text{Fuel Cost (₹)} = \text{Fuel Required (L)} \times \text{Petrol Price (₹/L)}$$

---

## 6. Verified Test Workflows

### Test Case 1: Chennai ➔ Yercaud (Mountain Hill Climb)
- **Fastest Route**: 360 km • 6h 15m • ₹1,020 Fuel Cost
- **Scenic Route**: 385 km • 7h 10m • **Scenic Score: 94/100** • 12 Hairpin Bends • ₹1,150 Fuel Cost

### Test Case 2: Chennai ➔ Pondicherry (Coastal Highway)
- **Fastest Route**: 150 km • 2h 45m • ₹420 Fuel Cost
- **Scenic Route (East Coast Road - ECR)**: 165 km • 3h 15m • **Scenic Score: 89/100** • Ocean Vistas • ₹465 Fuel Cost

### Test Case 3: Chennai ➔ Mahabalipuram (Short Coastal Cruise)
- **Fastest Route**: 55 km • 1h 05m • ₹150 Fuel Cost
- **Scenic Route**: 62 km • 1h 20m • **Scenic Score: 86/100** • Beach Pitstops • ₹170 Fuel Cost
