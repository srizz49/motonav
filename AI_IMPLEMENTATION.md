# MotoNav – AI/ML Implementation & Viva Explanation Guide

## 1. Executive Overview
MotoNav incorporates **Artificial Intelligence (AI)** and **Machine Learning (ML)** to deliver personalized motorcycle route recommendations, predictive fuel efficiency modeling, and smart community photo classification.

---

## 2. Why Random Forest Regression was Selected
- **Non-Linear Relationships**: Fuel efficiency in motorcycles depends non-linearly on road terrain, traffic congestion, speed drag, and engine capacity.
- **Robustness Against Overfitting**: Ensemble learning via multiple decision trees prevents overfitting on small datasets.
- **Fast Execution**: Extremely fast inference time (< 5ms), suitable for real-time mobile app responses and microservice deployments.

---

## 3. Datasets Used
Located in `backend/ml/`:
1. `dataset_mileage.csv`:
   - **Features**: `distance_km`, `avg_speed_kmh`, `traffic_level`, `road_type`, `terrain`, `stops_count`, `base_mileage_kmpl`
   - **Target**: `actual_mileage_kmpl`
2. `dataset_scenic.csv`:
   - **Features**: `distance_km`, `travel_time_mins`, `viewpoints_count`, `green_areas_score`, `tourist_spots_count`, `road_quality_score`, `difficulty_score`
   - **Target**: `scenic_score` (0–100)

---

## 4. How Scenic Route Scoring Works
The Random Forest Scenic Scoring model evaluates:
- **Viewpoints & Tourist Attractions**: Higher concentration of scenic spots increases the score.
- **Green & Nature Coverage**: Satellite vegetation density index.
- **Road Geometry & Curvature**: Frequency of twisties and hairpin bends.
- **Output**: Composite **Scenic Score from 0 to 100** (e.g. 91/100).

---

## 5. How Mileage Prediction & Fuel Cost Calculation Work

### Formula:
1. $$\text{Predicted Mileage (km/L)} = f_{\text{RandomForest}}(\text{Distance}, \text{Speed}, \text{Traffic}, \text{Terrain}, \text{Base Mileage})$$
2. $$\text{Fuel Required (L)} = \frac{\text{Route Distance (km)}}{\text{Predicted Mileage (km/L)}}$$
3. $$\text{Estimated Fuel Cost (₹)} = \text{Fuel Required (L)} \times \text{Petrol Price (₹/L)}$$

### Example Calculation:
- **Distance**: 185 km
- **Normal Bike Mileage**: 40 km/L
- **Predicted Mileage**: 36.5 km/L (adjusted for mountain terrain & medium traffic)
- **Fuel Required**: $185 / 36.5 = 5.07\text{ L}$
- **Petrol Price**: ₹105 / L
- **Estimated Fuel Cost**: $5.07 \times 105 = \text{₹}532$

---

## 6. System Architecture & Android Communication
```
[Android App (Jetpack Compose)] 
      │
      ▼ (Retrofit HTTP / OkHttp)
[Node.js REST API / Python FastAPI] 
      │
      ▼ (scikit-learn / pickle)
[Random Forest Regressor AI Models] 
      │
      ▼
[MySQL Database (`motonav_db`)]
```

---

## 7. How AI Improves MotoNav
1. **Rider Satisfaction**: Prioritizes scenic enjoyment and motorcycle lean-angles over boring highway commuting.
2. **Financial Accuracy**: Gives exact fuel expense forecasts considering route climbs instead of naive flat mileage formulas.
3. **Smart Automation**: Auto-suggests photo tags and detects scenic spots automatically.
