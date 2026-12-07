import React, { useEffect, useMemo, useState } from 'react';
import { useSearchParams, Link } from 'react-router-dom';
import { Bike as BikeIcon, Fuel, Gauge, Navigation, Sparkles } from 'lucide-react';
import { Badge, Card, CardContent, CardHeader, Input } from '../../components/ui';
import { useAuth } from '../../store/AuthContext';
import { bikeService } from '../../services/bikeService';
import { fuelService } from '../../services/rideService';
import { predictFuelTelemetry } from '../../utils/fuelAi';
import type { Bike, FuelStation } from '../../types/models';

export const FuelPage: React.FC = () => {
  const { user } = useAuth();
  const [searchParams] = useSearchParams();

  const [bikes, setBikes] = useState<Bike[]>([]);
  const [selectedBikeId, setSelectedBikeId] = useState<string>('');
  const [stations, setStations] = useState<FuelStation[]>([]);

  const [distanceKm, setDistanceKm] = useState(searchParams.get('dist') || '120');
  const [mileageKmpl, setMileageKmpl] = useState('35');
  const [tankLitres, setTankLitres] = useState('15');
  const [petrolPrice, setPetrolPrice] = useState('104.50');
  const [tankPercent, setTankPercent] = useState(75);
  const [cruiseSpeed, setCruiseSpeed] = useState(75);
  const [headwind, setHeadwind] = useState(12);
  const [elevation, setElevation] = useState(150);

  useEffect(() => {
    if (!user?.id) return;
    bikeService
      .getBikes(user.id)
      .then((list) => {
        setBikes(list);
        const def = list.find((b) => b.isDefault) || list[0];
        if (def) {
          setSelectedBikeId(def.id);
          setMileageKmpl(String(def.mileageKmpl));
          setTankLitres(String(def.fuelTankCapacityLitres));
        }
      })
      .catch(() => {});

    fuelService
      .getFuelData()
      .then((data) => {
        setPetrolPrice(data.petrolPrice.toFixed(2));
        setStations(data.stations);
      })
      .catch(() => {});
  }, [user?.id]);

  const handleSelectBike = (bike: Bike) => {
    setSelectedBikeId(bike.id);
    setMileageKmpl(String(bike.mileageKmpl));
    setTankLitres(String(bike.fuelTankCapacityLitres));
  };

  const prediction = useMemo(
    () =>
      predictFuelTelemetry({
        distanceKm: Math.max(0, Number(distanceKm) || 0),
        baseMileageKmpl: Math.max(1, Number(mileageKmpl) || 30),
        tankCapacityLitres: Math.max(1, Number(tankLitres) || 15),
        fuelLevelPercent: tankPercent,
        petrolPriceInr: Math.max(0, Number(petrolPrice) || 104.5),
        cruiseSpeedKmh: cruiseSpeed,
        headwindKmh: headwind,
        elevationGainM: elevation,
      }),
    [distanceKm, mileageKmpl, tankLitres, tankPercent, petrolPrice, cruiseSpeed, headwind, elevation]
  );

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-extrabold text-[var(--text-primary)]">Fuel System AI</h1>
        <p className="text-sm text-[var(--text-secondary)] mt-0.5">
          Smart range, aerodynamic burn prediction &amp; nearby fuel stations
        </p>
      </div>

      {/* Garage Bike Selector */}
      <Card>
        <CardHeader
          title="Select Motorcycle from Garage"
          subtitle="Automatically loads your saved mileage & tank capacity"
          action={
            <Link to="/garage" className="text-xs font-semibold text-[var(--accent-bright)] hover:underline">
              Manage Garage →
            </Link>
          }
        />
        <CardContent>
          {bikes.length === 0 ? (
            <p className="text-xs text-[var(--text-secondary)]">
              No bikes in your garage yet. Using manual inputs below or{' '}
              <Link to="/garage" className="text-[var(--accent-bright)] underline">
                add a bike
              </Link>
              .
            </p>
          ) : (
            <div className="flex flex-wrap gap-2.5">
              {bikes.map((b) => {
                const active = b.id === selectedBikeId;
                return (
                  <button
                    key={b.id}
                    onClick={() => handleSelectBike(b)}
                    className={`px-4 py-2.5 rounded-xl border text-xs font-semibold flex items-center gap-2 transition-colors cursor-pointer ${
                      active
                        ? 'bg-[var(--bg-elevated)] border-[var(--accent)] text-[var(--text-primary)]'
                        : 'bg-[var(--bg-surface)] border-[var(--border-color)] text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
                    }`}
                  >
                    <BikeIcon className="w-4 h-4 text-[var(--accent)]" />
                    {b.make} {b.model} ({b.mileageKmpl} km/L)
                  </button>
                );
              })}
            </div>
          )}
        </CardContent>
      </Card>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Inputs */}
        <Card className="lg:col-span-2">
          <CardHeader title="Trip & Telemetry Parameters" />
          <CardContent className="space-y-4">
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Input
                label="Trip Distance (km)"
                type="number"
                value={distanceKm}
                onChange={(e) => setDistanceKm(e.target.value)}
                icon={<Navigation className="w-4 h-4" />}
              />
              <Input
                label="Base Mileage (km/L)"
                type="number"
                step="0.1"
                value={mileageKmpl}
                onChange={(e) => setMileageKmpl(e.target.value)}
                icon={<Gauge className="w-4 h-4" />}
              />
              <Input
                label="Tank Capacity (Litres)"
                type="number"
                step="0.1"
                value={tankLitres}
                onChange={(e) => setTankLitres(e.target.value)}
                icon={<Fuel className="w-4 h-4" />}
              />
              <Input
                label="Petrol Price (₹ / Litre)"
                type="number"
                step="0.1"
                value={petrolPrice}
                onChange={(e) => setPetrolPrice(e.target.value)}
              />
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 pt-2">
              <div>
                <div className="flex justify-between text-xs mb-1">
                  <span className="text-[var(--text-secondary)]">Current Tank Level</span>
                  <span className="font-bold text-[var(--accent-bright)]">{tankPercent}%</span>
                </div>
                <input
                  type="range"
                  min={10}
                  max={100}
                  value={tankPercent}
                  onChange={(e) => setTankPercent(Number(e.target.value))}
                  className="w-full accent-[var(--accent)]"
                />
              </div>

              <div>
                <div className="flex justify-between text-xs mb-1">
                  <span className="text-[var(--text-secondary)]">Planned Cruise Speed</span>
                  <span className="font-bold text-[var(--accent-bright)]">{cruiseSpeed} km/h</span>
                </div>
                <input
                  type="range"
                  min={40}
                  max={130}
                  value={cruiseSpeed}
                  onChange={(e) => setCruiseSpeed(Number(e.target.value))}
                  className="w-full accent-[var(--accent)]"
                />
              </div>

              <div>
                <div className="flex justify-between text-xs mb-1">
                  <span className="text-[var(--text-secondary)]">Headwind</span>
                  <span className="font-bold text-[#F59E0B]">{headwind} km/h</span>
                </div>
                <input
                  type="range"
                  min={0}
                  max={50}
                  value={headwind}
                  onChange={(e) => setHeadwind(Number(e.target.value))}
                  className="w-full accent-[var(--accent)]"
                />
              </div>

              <div>
                <div className="flex justify-between text-xs mb-1">
                  <span className="text-[var(--text-secondary)]">Elevation Gain</span>
                  <span className="font-bold text-[#10B981]">{elevation} m</span>
                </div>
                <input
                  type="range"
                  min={0}
                  max={2500}
                  step={50}
                  value={elevation}
                  onChange={(e) => setElevation(Number(e.target.value))}
                  className="w-full accent-[var(--accent)]"
                />
              </div>
            </div>
          </CardContent>
        </Card>

        {/* AI Prediction Results */}
        <Card elevated>
          <CardHeader
            title="AI Fuel Prediction"
            action={<Badge tone="blue">{prediction.efficiencyRating}</Badge>}
          />
          <CardContent className="space-y-4">
            <div className="p-4 rounded-xl bg-[var(--bg-deep)] border border-[var(--border-color)]">
              <p className="text-xs text-[var(--text-secondary)]">Estimated Trip Fuel Cost</p>
              <p className="text-3xl font-extrabold text-[var(--text-primary)] mt-1">
                ₹{prediction.estimatedCostInr}
              </p>
              <p className="text-xs text-[var(--accent-bright)] mt-1 flex items-center gap-1">
                <Sparkles className="w-3.5 h-3.5" />
                {prediction.fuelRequiredLitres} L required @ {prediction.effectiveMileageKmpl} km/L
              </p>
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div className="p-3 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-color)]">
                <p className="text-[11px] text-[var(--text-secondary)]">Safe Reachable</p>
                <p className="text-lg font-bold text-[#10B981]">
                  {prediction.safeReachableRangeKm} km
                </p>
              </div>
              <div className="p-3 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-color)]">
                <p className="text-[11px] text-[var(--text-secondary)]">Full Tank Max</p>
                <p className="text-lg font-bold text-[var(--text-primary)]">
                  {prediction.totalTankRangeKm} km
                </p>
              </div>
            </div>
          </CardContent>
        </Card>
      </div>

      {/* Fuel Stations from MySQL */}
      <Card>
        <CardHeader title="Fuel Stations" subtitle="Loaded from MySQL fuel_stations" />
        <CardContent>
          {stations.length === 0 ? (
            <p className="text-sm text-[var(--text-secondary)]">
              Connect to the backend server to view fuel stations.
            </p>
          ) : (
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
              {stations.map((s) => (
                <div
                  key={s.id}
                  className="p-4 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-color)] space-y-1.5"
                >
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-bold text-[var(--accent-bright)]">{s.brand}</span>
                    <Badge tone={s.isOpen24Hours ? 'green' : 'neutral'}>
                      {s.isOpen24Hours ? '24/7' : 'Day'}
                    </Badge>
                  </div>
                  <p className="text-sm font-bold text-[var(--text-primary)]">{s.name}</p>
                  <p className="text-xs text-[var(--text-secondary)]">{s.address}</p>
                  <p className="text-xs text-[var(--text-muted)]">{s.distanceKm} km away</p>
                </div>
              ))}
            </div>
          )}
        </CardContent>
      </Card>
    </div>
  );
};
