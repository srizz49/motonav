import React, { useCallback, useEffect, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { Bolt, CheckCircle2, Fuel, Search, Sparkles } from 'lucide-react';
import { Badge, Button, Card, CardContent, CardSkeleton, Input, useToast } from '../../components/ui';
import { LeafletMap } from '../../components/map/LeafletMap';
import { mapService } from '../../services/mapService';
import { scenicService, type ScenicRouteScored } from '../../services/scenicService';

export const ScenicRoutesPage: React.FC = () => {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const { showToast } = useToast();

  const [gpsLocation, setGpsLocation] = useState<[number, number] | null>(null);
  const [destQuery, setDestQuery] = useState(searchParams.get('dname') || '');
  const [destCoord, setDestCoord] = useState<[number, number] | null>(() => {
    const lat = Number(searchParams.get('dlat'));
    const lon = Number(searchParams.get('dlon'));
    return lat && lon ? [lat, lon] : null;
  });
  const [destName, setDestName] = useState(searchParams.get('dname') || '');

  const [fastest, setFastest] = useState<ScenicRouteScored | null>(null);
  const [scenic, setScenic] = useState<ScenicRouteScored | null>(null);
  const [selected, setSelected] = useState<'FASTEST' | 'SCENIC'>('SCENIC');
  const [isLoading, setIsLoading] = useState(false);

  const analyzeDestination = useCallback(
    async (origin: [number, number], dest: [number, number], nameOverride?: string) => {
      setIsLoading(true);
      try {
        const res = await scenicService.compareRoutes(
          origin[0],
          origin[1],
          dest[0],
          dest[1],
          nameOverride || destName || 'Destination'
        );
        setFastest(res.fastestRoute);
        if (res.scenicRoute) {
          setScenic(res.scenicRoute);
          setSelected('SCENIC');
        } else {
          setScenic(null);
          setSelected('FASTEST');
        }
      } catch {
        showToast('Failed to analyze routes from shared MotoNav backend.', 'error');
      } finally {
        setIsLoading(false);
      }
    },
    [destName, showToast]
  );

  useEffect(() => {
    if (!('geolocation' in navigator)) return;
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        const origin: [number, number] = [pos.coords.latitude, pos.coords.longitude];
        setGpsLocation(origin);
        if (destCoord) {
          analyzeDestination(origin, destCoord);
        }
      },
      () => showToast('Enable GPS location to compare routes.', 'error'),
      { timeout: 8000 }
    );
  }, [destCoord, analyzeDestination, showToast]);

  const handleSearch = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!destQuery.trim()) return;
    if (!gpsLocation) {
      showToast('Waiting for your GPS location.', 'error');
      return;
    }
    setIsLoading(true);
    try {
      const places = await mapService.searchPlaces(destQuery.trim());
      if (places.length === 0) {
        showToast('Destination not found.', 'error');
        setIsLoading(false);
        return;
      }
      const p = places[0];
      const dest: [number, number] = [Number(p.lat), Number(p.lon)];
      const label = p.display_name.split(',').slice(0, 2).join(', ');
      setDestCoord(dest);
      setDestName(label);
      await analyzeDestination(gpsLocation, dest, label);
    } catch {
      showToast('Search failed.', 'error');
      setIsLoading(false);
    }
  };

  const activeRoute = selected === 'SCENIC' && scenic ? scenic : fastest;

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-extrabold text-[var(--text-primary)]">Scenic Route AI</h1>
        <p className="text-sm text-[var(--text-secondary)] mt-0.5">
          Evaluates real OSRM road alternatives by curve density, open-road ratio &amp; detour efficiency
        </p>
      </div>

      <form onSubmit={handleSearch} className="flex gap-3 max-w-xl">
        <Input
          placeholder="Enter destination (e.g. Lonavala, Mahabaleshwar)..."
          value={destQuery}
          onChange={(e) => setDestQuery(e.target.value)}
          icon={<Search className="w-4 h-4" />}
        />
        <Button type="submit" isLoading={isLoading}>
          Analyze
        </Button>
      </form>

      {isLoading && <CardSkeleton />}

      {!isLoading && fastest && (
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          <div className="space-y-4">
            {/* Fastest Card */}
            <Card
              interactive
              onClick={() => setSelected('FASTEST')}
              className={selected === 'FASTEST' ? 'border-[var(--accent)] ring-1 ring-[var(--accent)]' : ''}
            >
              <CardContent className="pt-5 space-y-3">
                <div className="flex items-center justify-between">
                  <span className="text-xs font-bold text-[var(--accent-bright)] flex items-center gap-1.5">
                    <Bolt className="w-4 h-4" /> FASTEST ROUTE
                  </span>
                  {selected === 'FASTEST' && <CheckCircle2 className="w-4 h-4 text-[var(--accent)]" />}
                </div>
                <div className="flex items-baseline justify-between">
                  <p className="text-2xl font-extrabold text-[var(--text-primary)]">{fastest.distanceKm} km</p>
                  <p className="text-sm font-semibold text-[var(--text-secondary)]">{fastest.durationMins} min</p>
                </div>
                <p className="text-xs text-[var(--text-secondary)]">
                  Scenic Score: <strong className="text-[var(--text-primary)]">{fastest.scenicScore}/100</strong>
                </p>
              </CardContent>
            </Card>

            {/* Scenic Route AI Card */}
            {scenic ? (
              <Card
                elevated
                interactive
                onClick={() => setSelected('SCENIC')}
                className={selected === 'SCENIC' ? 'border-[#10B981] ring-1 ring-[#10B981]' : ''}
              >
                <CardContent className="pt-5 space-y-3">
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-bold text-[#10B981] flex items-center gap-1.5">
                      <Sparkles className="w-4 h-4" /> SCENIC ROUTE AI
                    </span>
                    <Badge tone="green">Score {scenic.scenicScore}/100</Badge>
                  </div>
                  <div className="flex items-baseline justify-between">
                    <p className="text-2xl font-extrabold text-[var(--text-primary)]">{scenic.distanceKm} km</p>
                    <p className="text-sm font-semibold text-[var(--text-secondary)]">{scenic.durationMins} min</p>
                  </div>
                  <div className="space-y-1 pt-1">
                    {scenic.reasons.map((r, idx) => (
                      <p key={idx} className="text-xs text-[var(--text-secondary)]">
                        • {r}
                      </p>
                    ))}
                  </div>
                </CardContent>
              </Card>
            ) : (
              <Card>
                <CardContent className="pt-5 text-xs text-[var(--text-secondary)]">
                  OSRM returned a single route for {destName || 'this destination'}. Showing real fastest route analysis.
                </CardContent>
              </Card>
            )}

            {activeRoute && (
              <>
                {activeRoute.breakdown.length > 0 && (
                  <Card>
                    <CardContent className="pt-4 space-y-2.5">
                      <div className="flex items-center justify-between">
                        <span className="text-xs font-bold uppercase tracking-wider text-[var(--text-primary)]">
                          Score Breakdown ({selected})
                        </span>
                        <span className="text-[11px] text-[var(--text-secondary)]">
                          {activeRoute.envDataAvailable ? 'Live OSM + OSRM' : 'OSRM Proxy'}
                        </span>
                      </div>
                      {activeRoute.breakdown.map((b) => (
                        <div key={b.factor} className="space-y-1">
                          <div className="flex items-center justify-between text-xs">
                            <span className="text-[var(--text-primary)] font-medium">
                              {b.factor} ({b.weightPercent}%)
                            </span>
                            <span className="font-bold text-[var(--accent-bright)]">{b.score}/100</span>
                          </div>
                          <div className="h-1.5 w-full rounded-full bg-[var(--bg-deep)] overflow-hidden">
                            <div
                              className="h-full rounded-full bg-[var(--accent)]"
                              style={{ width: `${b.score}%` }}
                            />
                          </div>
                          <p className="text-[11px] text-[var(--text-secondary)]">{b.detail}</p>
                        </div>
                      ))}
                    </CardContent>
                  </Card>
                )}

                <Button
                  variant="secondary"
                  className="w-full"
                  leftIcon={<Fuel className="w-4 h-4 text-[#10B981]" />}
                  onClick={() => navigate(`/fuel?dist=${activeRoute.distanceKm}`)}
                >
                  Calculate Fuel for {activeRoute.distanceKm} km
                </Button>
              </>
            )}
          </div>

          <div className="lg:col-span-2">
            <LeafletMap
              center={gpsLocation}
              destination={destCoord}
              primaryPolyline={activeRoute?.polyline || []}
              secondaryPolyline={selected === 'SCENIC' && fastest ? fastest.polyline : scenic?.polyline || []}
              className="h-[460px] w-full rounded-2xl overflow-hidden border border-[var(--border-color)] z-0"
            />
          </div>
        </div>
      )}
    </div>
  );
};
