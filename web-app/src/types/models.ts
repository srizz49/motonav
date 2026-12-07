export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T | null;
}

export interface User {
  id: string;
  name: string;
  email: string;
  profileImageUri?: string | null;
  bio?: string | null;
  memberSince?: string;
  totalRidesCount?: number;
  totalDistanceKm?: number;
}

export interface Bike {
  id: string;
  make: string;
  model: string;
  year: number | null;
  mileageKmpl: number;
  fuelTankCapacityLitres: number;
  isDefault: boolean;
  engineCc?: number;
  registrationNumber?: string;
}

export interface RideHistory {
  id: string;
  title: string;
  date: string;
  distanceKm: number;
  durationMinutes: number;
  avgSpeedKmh: number;
  fuelCostInr: number;
  routeType: 'SCENIC' | 'FASTEST';
  bikeModel: string;
}

export interface FuelStation {
  id: string;
  name: string;
  brand: string;
  address: string;
  distanceKm: number;
  isOpen24Hours: boolean;
  hasAirWater: boolean;
}

export interface FuelDataResponse {
  petrolPrice: number;
  stations: FuelStation[];
}

export interface OsmSearchLocation {
  place_id: number;
  display_name: string;
  lat: string;
  lon: string;
  type?: string;
  address?: Record<string, string>;
}

export interface OsrmManeuver {
  type?: string;
  modifier?: string;
  location?: [number, number];
}

export interface OsrmStep {
  distance: number;
  duration: number;
  name?: string;
  maneuver?: OsrmManeuver;
}

export interface OsrmLeg {
  distance: number;
  duration: number;
  steps?: OsrmStep[];
}

export interface OsrmRoute {
  distance: number;
  duration: number;
  geometry?: {
    coordinates?: [number, number][];
    type?: string;
  };
  legs?: OsrmLeg[];
}

export interface OsrmRouteResponse {
  code: string;
  routes?: OsrmRoute[];
}

export interface WeatherForecastDay {
  date: string;
  tempMax: number;
  tempMin: number;
  weatherCode: number;
  precipitationProb: number;
  windSpeedMax: number;
}

export interface WeatherData {
  locationName: string;
  temperatureC: number;
  windSpeedKmh: number;
  weatherCode: number;
  condition: string;
  daily: WeatherForecastDay[];
}

export interface GroupRide {
  id: string;
  creator_id: string;
  title: string;
  destination: string;
  ride_date: string;
  max_riders: number;
  current_riders: number;
  description?: string;
}

export interface EmergencyContact {
  id: string;
  user_id: string;
  contact_name: string;
  phone_number: string;
  relationship?: string;
}

export interface MaintenanceRecord {
  id: string;
  bike_id: string;
  service_type: string;
  odometer_km: number;
  service_date: string;
  cost_inr: number;
  notes?: string;
}
