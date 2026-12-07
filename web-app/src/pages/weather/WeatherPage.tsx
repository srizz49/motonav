import React, { useEffect, useState } from 'react';
import { CloudRain, CloudSun, MapPin, Wind } from 'lucide-react';
import { Badge, Button, Card, CardContent, CardHeader, CardSkeleton, Input } from '../../components/ui';
import { mapService, weatherCodeToLabel } from '../../services/mapService';
import type { WeatherData } from '../../types/models';

export const WeatherPage: React.FC = () => {
  const [weather, setWeather] = useState<WeatherData | null>(null);
  const [cityQuery, setCityQuery] = useState('');
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadGpsWeather = () => {
    setIsLoading(true);
    setError(null);
    if (!('geolocation' in navigator)) {
      setError('Geolocation not supported. Search a city below.');
      setIsLoading(false);
      return;
    }
    navigator.geolocation.getCurrentPosition(
      async (pos) => {
        try {
          const data = await mapService.getWeather(pos.coords.latitude, pos.coords.longitude);
          setWeather(data);
        } catch {
          setError('Failed to fetch live weather from Open-Meteo.');
        } finally {
          setIsLoading(false);
        }
      },
      () => {
        setError('Location permission denied. Search a city to check riding weather.');
        setIsLoading(false);
      },
      { timeout: 8000 }
    );
  };

  useEffect(() => {
    loadGpsWeather();
  }, []);

  const handleCitySearch = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!cityQuery.trim()) return;
    setIsLoading(true);
    setError(null);
    try {
      const places = await mapService.searchPlaces(cityQuery.trim());
      if (places.length === 0) {
        setError('Location not found.');
        return;
      }
      const p = places[0];
      const data = await mapService.getWeather(
        Number(p.lat),
        Number(p.lon),
        p.display_name.split(',').slice(0, 2).join(', ')
      );
      setWeather(data);
    } catch {
      setError('Unable to fetch weather for that location.');
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-extrabold text-[var(--text-primary)]">Riding Weather</h1>
          <p className="text-sm text-[var(--text-secondary)] mt-0.5">Live conditions &amp; 10-day Open-Meteo forecast</p>
        </div>
        <form onSubmit={handleCitySearch} className="flex items-center gap-2 w-full sm:w-auto">
          <Input
            placeholder="Check city weather..."
            value={cityQuery}
            onChange={(e) => setCityQuery(e.target.value)}
            className="sm:w-64"
          />
          <Button type="submit">Search</Button>
          <Button type="button" variant="secondary" onClick={loadGpsWeather}>
            GPS
          </Button>
        </form>
      </div>

      {error && (
        <div className="p-4 rounded-xl bg-[#F59E0B]/10 border border-[#F59E0B]/40 text-sm text-[#F59E0B]">
          {error}
        </div>
      )}

      {isLoading ? (
        <CardSkeleton />
      ) : weather ? (
        <>
          <Card elevated>
            <CardContent className="pt-6 flex flex-wrap items-center justify-between gap-6">
              <div className="flex items-center gap-4">
                <div className="w-14 h-14 rounded-2xl bg-[var(--accent)]/20 flex items-center justify-center text-[var(--accent-bright)]">
                  <CloudSun className="w-8 h-8" />
                </div>
                <div>
                  <p className="text-xs text-[var(--text-secondary)] flex items-center gap-1">
                    <MapPin className="w-3.5 h-3.5 text-[var(--accent)]" />
                    {weather.locationName}
                  </p>
                  <p className="text-3xl font-extrabold text-[var(--text-primary)] mt-0.5">
                    {weather.temperatureC}°C • {weather.condition}
                  </p>
                </div>
              </div>

              <div className="flex items-center gap-4">
                <div className="p-3 rounded-xl bg-[var(--bg-deep)] border border-[var(--border-color)] flex items-center gap-2">
                  <Wind className="w-4 h-4 text-[var(--accent-bright)]" />
                  <div>
                    <p className="text-[10px] text-[var(--text-secondary)]">Wind Speed</p>
                    <p className="text-sm font-bold text-[var(--text-primary)]">{weather.windSpeedKmh} km/h</p>
                  </div>
                </div>
                <Badge tone={weather.windSpeedKmh > 35 || weather.weatherCode >= 61 ? 'yellow' : 'green'}>
                  {weather.windSpeedKmh > 35 || weather.weatherCode >= 61
                    ? 'Ride with Caution'
                    : 'Good Riding Conditions'}
                </Badge>
              </div>
            </CardContent>
          </Card>

          <Card>
            <CardHeader title="10-Day Forecast" />
            <CardContent>
              <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-3">
                {weather.daily.map((d) => (
                  <div
                    key={d.date}
                    className="p-3.5 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-color)] space-y-1.5"
                  >
                    <p className="text-xs font-bold text-[var(--accent-bright)]">{d.date}</p>
                    <p className="text-xs text-[var(--text-secondary)]">{weatherCodeToLabel(d.weatherCode)}</p>
                    <p className="text-sm font-extrabold text-[var(--text-primary)]">
                      {d.tempMax}° / <span className="text-[var(--text-secondary)]">{d.tempMin}°</span>
                    </p>
                    <p className="text-[11px] text-[var(--text-secondary)] flex items-center gap-1">
                      <CloudRain className="w-3 h-3 text-[var(--accent)]" /> {d.precipitationProb}% rain •{' '}
                      {d.windSpeedMax} km/h
                    </p>
                  </div>
                ))}
              </div>
            </CardContent>
          </Card>
        </>
      ) : null}
    </div>
  );
};
