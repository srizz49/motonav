import React, { useEffect, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { LocateFixed, Navigation, Search, Sparkles } from 'lucide-react';
import { Badge, Button, Card, CardContent, CardHeader, useToast } from '../../components/ui';
import { LeafletMap } from '../../components/map/LeafletMap';
import { mapService } from '../../services/mapService';
import { rideService } from '../../services/rideService';
import { useAuth } from '../../store/AuthContext';
import { scoreOsrmRoute, type ScenicRouteScored } from '../../utils/scenicScoring';
import type { OsmSearchLocation } from '../../types/models';

export const MapPage: React.FC = () => {
  const { user } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();

  const [gpsLocation, setGpsLocation] = useState<[number, number] | null>(null);
  const [gpsError, setGpsError] = useState<string | null>(null);
  const [query, setQuery] = useState(searchParams.get('q') || '');
  const [results, setResults] = useState<OsmSearchLocation[]>([]);
  const [isSearching, setIsSearching] = useState(false);

  const [destCoord, setDestCoord] = useState<[number, number] | null>(null);
  const [destName, setDestName] = useState('');
  const [activeRoute, setActiveRoute] = useState<ScenicRouteScored | null>(null);
  const [isRouting, setIsRouting] = useState(false);

  const requestGps = () => {
    setGpsError(null);
    if (!('geolocation' in navigator)) {
      setGpsError('Browser geolocation is not supported.');
      return;
    }
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        setGpsLocation([pos.coords.latitude, pos.coords.longitude]);
      },
      () => {
        setGpsError('Location permission denied. Enable GPS/Location in your browser to route from your real position.');
      },
      { enableHighAccuracy: true, timeout: 10000 }
    );
  };

  useEffect(() => {
    requestGps();
  }, []);

  // Debounced Nominatim Search
  useEffect(() => {
    const trimmed = query.trim();
    if (trimmed.length < 3) {
      setResults([]);
      return;
    }
    const timer = setTimeout(async () => {
      setIsSearching(true);
      try {
        const list = await mapService.searchPlaces(trimmed);
        setResults(list);
      } catch {
        setResults([]);
      } finally {
        setIsSearching(false);
      }
    }, 400);
    return () => clearTimeout(timer);
  }, [query]);

  const handleSelectPlace = async (place: OsmSearchLocation) => {
    const dest: [number, number] = [Number(place.lat), Number(place.lon)];
    const shortName = place.display_name.split(',').slice(0, 2).join(', ');
    setDestCoord(dest);
    setDestName(shortName);
    setResults([]);
    setQuery(shortName);

    if (!gpsLocation) {
      showToast('Waiting for your real GPS location first.', 'error');
      requestGps();
      return;
    }

    setIsRouting(true);
    try {
      const osrm = await mapService.calculateRoutes(
        gpsLocation[0],
        gpsLocation[1],
        dest[0],
        dest[1],
        false
      );
      if (osrm.code === 'Ok' && osrm.routes && osrm.routes.length > 0) {
        const r = osrm.routes[0];
        const scored = scoreOsrmRoute(r, r.distance / 1000, 0);
        setActiveRoute(scored);
      } else {
        showToast('No drivable road route found.', 'error');
      }
    } catch {
      showToast('Unable to calculate route via OSRM.', 'error');
    } finally {
      setIsRouting(false);
    }
  };

  const handleLogRide = async () => {
    if (!user?.id || !activeRoute) return;
    try {
      await rideService.recordRide(user.id, {
        title: `Ride to ${destName || 'Destination'}`,
        distanceKm: activeRoute.distanceKm,
        durationMinutes: activeRoute.durationMins,
        fuelCostInr: Math.round((activeRoute.distanceKm / 32) * 104.5),
        routeType: 'FASTEST',
        bikeModel: 'MotoNav Rider',
      });
      showToast('Trip logged to MySQL history!', 'success');
    } catch (err) {
      showToast(err instanceof Error ? err.message : 'Could not log trip.', 'error');
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-extrabold text-[var(--text-primary)]">Live Map &amp; Navigation</h1>
          <p className="text-sm text-[var(--text-secondary)] mt-0.5">
            Real OpenStreetMap tiles, Nominatim search &amp; OSRM road routing
          </p>
        </div>
        <div className="flex items-center gap-2">
          <Button variant="secondary" size="sm" onClick={requestGps} leftIcon={<LocateFixed className="w-4 h-4" />}>
            {gpsLocation ? 'Refresh GPS' : 'Enable GPS'}
          </Button>
          {destCoord && (
            <Button
              size="sm"
              leftIcon={<Sparkles className="w-4 h-4" />}
              onClick={() =>
                navigate(
                  `/routes?dlat=${destCoord[0]}&dlon=${destCoord[1]}&dname=${encodeURIComponent(destName)}`
                )
              }
            >
              Scenic Route AI
            </Button>
          )}
        </div>
      </div>

      {gpsError && (
        <div className="p-4 rounded-xl bg-[#F59E0B]/10 border border-[#F59E0B]/40 text-sm text-[#F59E0B]">
          {gpsError}
        </div>
      )}

      {/* Search Box */}
      <div className="relative">
        <div className="relative">
          <Search className="w-4 h-4 text-[var(--text-secondary)] absolute left-4 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search destination (city, landmark, mountain pass)..."
            className="w-full rounded-xl bg-[var(--bg-surface)] border border-[var(--border-color)] focus:border-[var(--accent)] text-sm text-[var(--text-primary)] placeholder-[var(--text-muted)] pl-11 pr-4 py-3.5 outline-none"
          />
          {isSearching && (
            <span className="absolute right-4 top-1/2 -translate-y-1/2 text-xs text-[var(--accent-bright)]">
              Searching...
            </span>
          )}
        </div>

        {results.length > 0 && (
          <div className="absolute z-20 mt-1.5 w-full rounded-xl border border-[var(--border-color)] bg-[var(--bg-surface)] shadow-2xl divide-y divide-[var(--border-color)]">
            {results.map((place) => (
              <button
                key={place.place_id}
                onClick={() => handleSelectPlace(place)}
                className="w-full text-left px-4 py-3 text-sm text-[var(--text-primary)] hover:bg-[var(--bg-elevated)] transition-colors cursor-pointer"
              >
                {place.display_name}
              </button>
            ))}
          </div>
        )}
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="lg:col-span-2">
          <LeafletMap
            center={gpsLocation}
            destination={destCoord}
            primaryPolyline={activeRoute?.polyline || []}
            className="h-[460px] w-full rounded-2xl overflow-hidden border border-[var(--border-color)] z-0"
          />
        </div>

        <Card className="flex flex-col">
          <CardHeader
            title={activeRoute ? destName : 'Route Summary'}
            subtitle={isRouting ? 'Calculating road route...' : 'OSRM Turn-by-Turn'}
            action={activeRoute && <Badge tone="blue">{activeRoute.distanceKm} km</Badge>}
          />
          <CardContent className="flex-1 flex flex-col justify-between space-y-4">
            {activeRoute ? (
              <>
                <div className="grid grid-cols-2 gap-3">
                  <div className="p-3 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-color)]">
                    <p className="text-[11px] text-[var(--text-secondary)]">Distance</p>
                    <p className="text-lg font-extrabold text-[var(--text-primary)]">
                      {activeRoute.distanceKm} km
                    </p>
                  </div>
                  <div className="p-3 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-color)]">
                    <p className="text-[11px] text-[var(--text-secondary)]">Est. Time</p>
                    <p className="text-lg font-extrabold text-[var(--accent-bright)]">
                      {activeRoute.durationMins} min
                    </p>
                  </div>
                </div>

                <div className="max-h-60 overflow-y-auto space-y-2 pr-1">
                  {activeRoute.steps.slice(0, 12).map((s, idx) => (
                    <div
                      key={idx}
                      className="p-2.5 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-color)] text-xs flex justify-between gap-2"
                    >
                      <span className="text-[var(--text-primary)] capitalize">{s.instruction}</span>
                      <span className="text-[var(--text-secondary)] shrink-0">{s.distanceM} m</span>
                    </div>
                  ))}
                </div>

                <Button
                  className="w-full"
                  leftIcon={<Navigation className="w-4 h-4" />}
                  onClick={handleLogRide}
                >
                  Save Completed Trip
                </Button>
              </>
            ) : (
              <p className="text-sm text-[var(--text-secondary)]">
                Search and select a destination above to calculate a real OpenStreetMap road route from your GPS location.
              </p>
            )}
          </CardContent>
        </Card>
      </div>
    </div>
  );
};
