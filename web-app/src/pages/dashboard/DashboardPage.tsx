import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Bike as BikeIcon,
  Bot,
  CloudSun,
  Compass,
  Fuel,
  History,
  MapPin,
  Navigation,
  Search,
  Sparkles,
  TrendingUp,
} from 'lucide-react';
import {
  Badge,
  Button,
  Card,
  CardContent,
  CardHeader,
  CardSkeleton,
  DataTable,
  EmptyState,
} from '../../components/ui';
import type { Column } from '../../components/ui';
import { useAuth } from '../../store/AuthContext';
import { bikeService } from '../../services/bikeService';
import { fuelService, rideService } from '../../services/rideService';
import { mapService } from '../../services/mapService';
import type { Bike, RideHistory, WeatherData } from '../../types/models';

export const DashboardPage: React.FC = () => {
  const { user } = useAuth();
  const navigate = useNavigate();

  const [searchQuery, setSearchQuery] = useState('');
  const [bikes, setBikes] = useState<Bike[]>([]);
  const [rides, setRides] = useState<RideHistory[]>([]);
  const [petrolPrice, setPetrolPrice] = useState<number | null>(null);
  const [weather, setWeather] = useState<WeatherData | null>(null);
  const [weatherStatus, setWeatherStatus] = useState<string>('Checking GPS...');
  const [isLoading, setIsLoading] = useState(true);
  const [apiError, setApiError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;

    async function loadDashboard() {
      if (!user?.id) return;
      setIsLoading(true);
      setApiError(null);

      try {
        const [bikesRes, ridesRes, fuelRes] = await Promise.allSettled([
          bikeService.getBikes(user.id),
          rideService.getRides(user.id),
          fuelService.getFuelData(),
        ]);

        if (!active) return;

        if (bikesRes.status === 'fulfilled') setBikes(bikesRes.value);
        if (ridesRes.status === 'fulfilled') setRides(ridesRes.value);
        if (fuelRes.status === 'fulfilled') setPetrolPrice(fuelRes.value.petrolPrice);

        if (
          bikesRes.status === 'rejected' &&
          ridesRes.status === 'rejected'
        ) {
          setApiError('Unable to load Cloud Firestore data. Check your internet connection or Firestore rules.');
        }
      } finally {
        if (active) setIsLoading(false);
      }
    }

    loadDashboard();

    if ('geolocation' in navigator) {
      navigator.geolocation.getCurrentPosition(
        async (pos) => {
          try {
            const w = await mapService.getWeather(pos.coords.latitude, pos.coords.longitude);
            if (active) {
              setWeather(w);
              setWeatherStatus('');
            }
          } catch {
            if (active) setWeatherStatus('Weather unavailable');
          }
        },
        () => {
          if (active) setWeatherStatus('Enable location for live weather');
        },
        { timeout: 6000 }
      );
    } else {
      setWeatherStatus('Geolocation not supported');
    }

    return () => {
      active = false;
    };
  }, [user?.id]);

  const primaryBike = bikes.find((b) => b.isDefault) || bikes[0] || null;
  const totalDistanceKm = rides.reduce((sum, r) => sum + Number(r.distanceKm || 0), 0);

  const handleSearch = (e: React.FormEvent) => {
    e.preventDefault();
    if (!searchQuery.trim()) {
      navigate('/map');
      return;
    }
    navigate(`/map?q=${encodeURIComponent(searchQuery.trim())}`);
  };

  const rideColumns: Column<RideHistory>[] = [
    { key: 'title', header: 'Trip', render: (r) => <span className="font-semibold">{r.title}</span> },
    { key: 'date', header: 'Date', render: (r) => <span className="text-[var(--text-secondary)]">{r.date}</span> },
    { key: 'distance', header: 'Distance', render: (r) => `${r.distanceKm.toFixed(1)} km` },
    { key: 'bike', header: 'Motorcycle', render: (r) => r.bikeModel },
    {
      key: 'type',
      header: 'Mode',
      render: (r) => (
        <Badge tone={r.routeType === 'SCENIC' ? 'green' : 'blue'}>{r.routeType}</Badge>
      ),
    },
    {
      key: 'cost',
      header: 'Fuel Cost',
      align: 'right',
      render: (r) => <span className="font-semibold">₹{r.fuelCostInr.toFixed(0)}</span>,
    },
  ];

  return (
    <div className="space-y-6">
      {/* Hero / Search Banner */}
      <div className="rounded-2xl border border-[var(--border-color)] bg-[var(--bg-surface)] p-6 sm:p-8 flex flex-col lg:flex-row lg:items-center justify-between gap-6">
        <div className="space-y-2 max-w-xl">
          <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-[var(--bg-elevated)] border border-[var(--accent)]/30 text-xs font-semibold text-[var(--accent-bright)]">
            <Compass className="w-3.5 h-3.5" />
            Plan Smarter. Ride Better.
          </div>
          <h1 className="text-2xl sm:text-3xl font-extrabold text-[var(--text-primary)]">
            Welcome back, {user?.name || 'Rider'}
          </h1>
          <p className="text-sm text-[var(--text-secondary)]">
            Search any destination to launch OpenStreetMap routing, Scenic Route AI scoring, and live fuel telemetry.
          </p>
        </div>

        <form onSubmit={handleSearch} className="w-full lg:max-w-md flex items-center gap-2">
          <div className="relative flex-1">
            <Search className="w-4 h-4 text-[var(--text-secondary)] absolute left-3.5 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Search for destination..."
              className="w-full rounded-xl bg-[var(--bg-surface)] border border-[var(--border-color)] focus:border-[var(--accent)] text-sm text-[var(--text-primary)] placeholder-[var(--text-muted)] pl-10 pr-4 py-3 outline-none"
            />
          </div>
          <Button type="submit" size="lg" leftIcon={<Navigation className="w-4 h-4" />}>
            Go
          </Button>
        </form>
      </div>

      {apiError && (
        <div className="p-4 rounded-xl bg-[#EF4444]/10 border border-[#EF4444]/40 text-sm text-[#EF4444]">
          {apiError}
        </div>
      )}

      {/* Live Stats Row */}
      {isLoading ? (
        <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-4">
          <CardSkeleton />
          <CardSkeleton />
          <CardSkeleton />
          <CardSkeleton />
        </div>
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-4">
          <Card>
            <CardContent className="pt-5 flex items-center gap-4">
              <div className="w-11 h-11 rounded-xl bg-[var(--bg-elevated)] flex items-center justify-center text-[var(--accent)]">
                <TrendingUp className="w-5 h-5" />
              </div>
              <div>
                <p className="text-xs text-[var(--text-secondary)]">Total Riding Distance</p>
                <p className="text-xl font-extrabold text-[var(--text-primary)]">
                  {totalDistanceKm.toFixed(1)} km
                </p>
                <p className="text-[11px] text-[var(--text-muted)]">{rides.length} completed trips</p>
              </div>
            </CardContent>
          </Card>

          <Card interactive onClick={() => navigate('/garage')}>
            <CardContent className="pt-5 flex items-center gap-4">
              <div className="w-11 h-11 rounded-xl bg-[var(--bg-elevated)] flex items-center justify-center text-[#10B981]">
                <BikeIcon className="w-5 h-5" />
              </div>
              <div className="min-w-0">
                <p className="text-xs text-[var(--text-secondary)]">Primary Motorcycle</p>
                <p className="text-base font-bold text-[var(--text-primary)] truncate">
                  {primaryBike ? `${primaryBike.make} ${primaryBike.model}` : 'No bike added'}
                </p>
                <p className="text-[11px] text-[var(--text-muted)]">
                  {primaryBike ? `${primaryBike.mileageKmpl} km/L • ${primaryBike.fuelTankCapacityLitres} L` : 'Tap to add in Garage'}
                </p>
              </div>
            </CardContent>
          </Card>

          <Card interactive onClick={() => navigate('/fuel')}>
            <CardContent className="pt-5 flex items-center gap-4">
              <div className="w-11 h-11 rounded-xl bg-[var(--bg-elevated)] flex items-center justify-center text-[#F59E0B]">
                <Fuel className="w-5 h-5" />
              </div>
              <div>
                <p className="text-xs text-[var(--text-secondary)]">Current Petrol Rate</p>
                <p className="text-xl font-extrabold text-[var(--text-primary)]">
                  {petrolPrice !== null ? `₹${petrolPrice.toFixed(2)}/L` : '--'}
                </p>
                <p className="text-[11px] text-[var(--text-muted)]">Open Fuel System AI →</p>
              </div>
            </CardContent>
          </Card>

          <Card interactive onClick={() => navigate('/weather')}>
            <CardContent className="pt-5 flex items-center gap-4">
              <div className="w-11 h-11 rounded-xl bg-[var(--bg-elevated)] flex items-center justify-center text-[var(--accent-bright)]">
                <CloudSun className="w-5 h-5" />
              </div>
              <div className="min-w-0">
                <p className="text-xs text-[var(--text-secondary)]">Riding Weather</p>
                <p className="text-base font-bold text-[var(--text-primary)] truncate">
                  {weather ? `${weather.temperatureC}°C • ${weather.condition}` : weatherStatus}
                </p>
                <p className="text-[11px] text-[var(--text-muted)] truncate">
                  {weather ? `${weather.locationName} • Wind ${weather.windSpeedKmh} km/h` : '10-day forecast'}
                </p>
              </div>
            </CardContent>
          </Card>
        </div>
      )}

      {/* 4 Core Feature Pillars */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <Card interactive onClick={() => navigate('/routes')}>
          <CardContent className="pt-5 space-y-2">
            <Sparkles className="w-6 h-6 text-[var(--accent)]" />
            <h3 className="font-bold text-[var(--text-primary)]">Scenic Route AI</h3>
            <p className="text-xs text-[var(--text-secondary)]">
              Compare fastest vs AI-scored scenic routes with curve &amp; road analysis.
            </p>
          </CardContent>
        </Card>

        <Card interactive onClick={() => navigate('/fuel')}>
          <CardContent className="pt-5 space-y-2">
            <Fuel className="w-6 h-6 text-[#10B981]" />
            <h3 className="font-bold text-[var(--text-primary)]">Fuel System AI</h3>
            <p className="text-xs text-[var(--text-secondary)]">
              Predict trip fuel cost, safe reachable range &amp; nearby fuel stations.
            </p>
          </CardContent>
        </Card>

        <Card interactive onClick={() => navigate('/copilot')}>
          <CardContent className="pt-5 space-y-2">
            <Bot className="w-6 h-6 text-[var(--accent-bright)]" />
            <h3 className="font-bold text-[var(--text-primary)]">AI Copilot</h3>
            <p className="text-xs text-[var(--text-secondary)]">
              Ask riding, route, fuel, weather, or mechanical questions anytime.
            </p>
          </CardContent>
        </Card>

        <Card interactive onClick={() => navigate('/map')}>
          <CardContent className="pt-5 space-y-2">
            <MapPin className="w-6 h-6 text-[#F59E0B]" />
            <h3 className="font-bold text-[var(--text-primary)]">Live OSM Map</h3>
            <p className="text-xs text-[var(--text-secondary)]">
              Search destinations with Nominatim &amp; calculate real road routes.
            </p>
          </CardContent>
        </Card>
      </div>

      {/* Recent Trips */}
      <Card>
        <CardHeader
          title="Recent Trips"
          subtitle="Real ride logs synced with your Moto Nav MySQL database"
          action={
            <Button variant="outline" size="sm" onClick={() => navigate('/rides')}>
              View All
            </Button>
          }
        />
        <CardContent>
          {isLoading ? (
            <CardSkeleton />
          ) : rides.length === 0 ? (
            <EmptyState
              icon={<History className="w-6 h-6" />}
              title="No trips recorded yet"
              description="Plan a route on the Live Map or log a completed ride to see your distance and fuel statistics here."
              action={
                <Button onClick={() => navigate('/map')} leftIcon={<Navigation className="w-4 h-4" />}>
                  Open Live Map
                </Button>
              }
            />
          ) : (
            <DataTable
              columns={rideColumns}
              data={rides.slice(0, 5)}
              keyExtractor={(r) => r.id}
            />
          )}
        </CardContent>
      </Card>
    </div>
  );
};
