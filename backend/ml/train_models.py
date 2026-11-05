import pandas as pd
import numpy as np
import pickle
import os
from sklearn.ensemble import RandomForestRegressor
from sklearn.model_selection import train_test_split
from sklearn.metrics import mean_squared_error, r2_score

# Directory setup
SCRIPT_DIR = os.path.dirname(os.path.abspath(__file__))
MILEAGE_CSV = os.path.join(SCRIPT_DIR, "dataset_mileage.csv")
SCENIC_CSV = os.path.join(SCRIPT_DIR, "dataset_scenic.csv")

print("=== MotoNav ML Model Training ===")

# 1. Train Mileage Prediction Random Forest Model
if os.path.exists(MILEAGE_CSV):
    df_mileage = pd.read_csv(MILEAGE_CSV)
    X_m = df_mileage[['distance_km', 'avg_speed_kmh', 'traffic_level', 'road_type', 'terrain', 'stops_count', 'base_mileage_kmpl']]
    y_m = df_mileage['actual_mileage_kmpl']

    rf_mileage = RandomForestRegressor(n_estimators=50, random_state=42)
    rf_mileage.fit(X_m, y_m)

    m_path = os.path.join(SCRIPT_DIR, "mileage_rf_model.pkl")
    with open(m_path, "wb") as f:
        pickle.dump(rf_mileage, f)
    print(f"✅ Mileage Random Forest Model trained & saved -> {m_path}")

# 2. Train Scenic Scoring Random Forest Model
if os.path.exists(SCENIC_CSV):
    df_scenic = pd.read_csv(SCENIC_CSV)
    X_s = df_scenic[['distance_km', 'travel_time_mins', 'viewpoints_count', 'green_areas_score', 'tourist_spots_count', 'road_quality_score', 'difficulty_score']]
    y_s = df_scenic['scenic_score']

    rf_scenic = RandomForestRegressor(n_estimators=50, random_state=42)
    rf_scenic.fit(X_s, y_s)

    s_path = os.path.join(SCRIPT_DIR, "scenic_rf_model.pkl")
    with open(s_path, "wb") as f:
        pickle.dump(rf_scenic, f)
    print(f"✅ Scenic Scoring Random Forest Model trained & saved -> {s_path}")

print("=== Training Complete ===")
