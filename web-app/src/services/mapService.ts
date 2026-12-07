import axios from 'axios';
import type { OsmSearchLocation, OsrmRouteResponse, WeatherData } from '../types/models';

const NOMINATIM_URL =
  import.meta.env.VITE_NOMINATIM_URL || 'https://nominatim.openstreetmap.org';
const OSRM_URL = import.meta.env.VITE_OSRM_URL || 'https://router.project-osrm.org';
const OPEN_METEO_URL = import.meta.env.VITE_OPEN_METEO_URL || 'https://api.open-meteo.com';

export function weatherCodeToLabel(code: number): string {
  if (code === 0) return 'Clear Sky';
  if (code <= 3) return 'Partly Cloudy';
  if (code <= 48) return 'Foggy';
  if (code <= 67) return 'Rain';
  if (code <= 77) return 'Snow';
  if (code <= 82) return 'Rain Showers';
  if (code >= 95) return 'Thunderstorm';
  return 'Cloudy';
}

export const mapService = {
  async searchPlaces(query: string): Promise<OsmSearchLocation[]> {
    const { data } = await axios.get<OsmSearchLocation[]>(`${NOMINATIM_URL}/search`, {
      params: { q: query, format: 'json', addressdetails: 1, limit: 6 },
    });
    return data;
  },

  async reverseGeocode(lat: number, lon: number): Promise<OsmSearchLocation> {
    const { data } = await axios.get<OsmSearchLocation>(`${NOMINATIM_URL}/reverse`, {
      params: { lat, lon, format: 'json', addressdetails: 1 },
    });
    return data;
  },

  async calculateRoutes(
    originLat: number,
    originLon: number,
    destLat: number,
    destLon: number,
    alternatives = true
  ): Promise<OsrmRouteResponse> {
    const coords = `${originLon},${originLat};${destLon},${destLat}`;
    const { data } = await axios.get<OsrmRouteResponse>(
      `${OSRM_URL}/route/v1/driving/${coords}`,
      {
        params: {
          overview: 'full',
          geometries: 'geojson',
          steps: true,
          alternatives,
        },
      }
    );
    return data;
  },

  async getWeather(lat: number, lon: number, locationName?: string): Promise<WeatherData> {
    let resolvedName = locationName || '';
    if (!resolvedName) {
      try {
        const rev = await this.reverseGeocode(lat, lon);
        const addr = rev.address || {};
        resolvedName =
          addr.city ||
          addr.town ||
          addr.village ||
          addr.state ||
          rev.display_name.split(',').slice(0, 2).join(', ');
      } catch {
        resolvedName = `${lat.toFixed(3)}, ${lon.toFixed(3)}`;
      }
    }

    const { data } = await axios.get(`${OPEN_METEO_URL}/v1/forecast`, {
      params: {
        latitude: lat,
        longitude: lon,
        current: 'temperature_2m,weather_code,wind_speed_10m',
        daily: 'weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,wind_speed_10m_max',
        timezone: 'auto',
        forecast_days: 10,
      },
    });

    const cur = data.current || {};
    const dailyRaw = data.daily || {};
    const times: string[] = dailyRaw.time || [];

    return {
      locationName: resolvedName,
      temperatureC: Number(cur.temperature_2m ?? 0),
      windSpeedKmh: Number(cur.wind_speed_10m ?? 0),
      weatherCode: Number(cur.weather_code ?? 0),
      condition: weatherCodeToLabel(Number(cur.weather_code ?? 0)),
      daily: times.map((d, i) => ({
        date: d,
        tempMax: Number(dailyRaw.temperature_2m_max?.[i] ?? 0),
        tempMin: Number(dailyRaw.temperature_2m_min?.[i] ?? 0),
        weatherCode: Number(dailyRaw.weather_code?.[i] ?? 0),
        precipitationProb: Number(dailyRaw.precipitation_probability_max?.[i] ?? 0),
        windSpeedMax: Number(dailyRaw.wind_speed_10m_max?.[i] ?? 0),
      })),
    };
  },
};
