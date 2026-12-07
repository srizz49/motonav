import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { History, Plus, Search } from 'lucide-react';
import {
  Badge,
  Button,
  Card,
  CardContent,
  CardSkeleton,
  DataTable,
  Dialog,
  EmptyState,
  Input,
  useToast,
} from '../../components/ui';
import type { Column } from '../../components/ui';
import { useAuth } from '../../store/AuthContext';
import { rideService } from '../../services/rideService';
import type { RideHistory } from '../../types/models';

export const RidesPage: React.FC = () => {
  const { user } = useAuth();
  const { showToast } = useToast();

  const [rides, setRides] = useState<RideHistory[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [filterType, setFilterType] = useState<'ALL' | 'SCENIC' | 'FASTEST'>('ALL');

  const [showAdd, setShowAdd] = useState(false);
  const [title, setTitle] = useState('');
  const [dist, setDist] = useState('45');
  const [dur, setDur] = useState('55');
  const [cost, setCost] = useState('160');
  const [bikeModel, setBikeModel] = useState('Himalayan 450');
  const [routeType, setRouteType] = useState<'FASTEST' | 'SCENIC'>('SCENIC');
  const [isSaving, setIsSaving] = useState(false);

  const loadRides = useCallback(async () => {
    if (!user?.id) return;
    setIsLoading(true);
    try {
      const list = await rideService.getRides(user.id);
      setRides(list);
    } catch {
      setRides([]);
    } finally {
      setIsLoading(false);
    }
  }, [user?.id]);

  useEffect(() => {
    loadRides();
  }, [loadRides]);

  const filtered = useMemo(
    () =>
      rides.filter((r) => {
        const matchesType = filterType === 'ALL' || r.routeType === filterType;
        const matchesSearch =
          !search.trim() ||
          r.title.toLowerCase().includes(search.toLowerCase()) ||
          r.bikeModel.toLowerCase().includes(search.toLowerCase());
        return matchesType && matchesSearch;
      }),
    [rides, filterType, search]
  );

  const totalDistanceKm = rides.reduce((s, r) => s + r.distanceKm, 0);
  const totalFuelInr = rides.reduce((s, r) => s + r.fuelCostInr, 0);

  const handleRecordRide = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!user?.id || !title.trim()) return;
    setIsSaving(true);
    try {
      await rideService.recordRide(user.id, {
        title: title.trim(),
        distanceKm: Number(dist) || 10,
        durationMinutes: Number(dur) || 20,
        fuelCostInr: Number(cost) || 50,
        routeType,
        bikeModel: bikeModel.trim() || 'Motorcycle',
      });
      showToast('Trip recorded in MySQL!', 'success');
      setShowAdd(false);
      setTitle('');
      await loadRides();
    } catch (err) {
      showToast(err instanceof Error ? err.message : 'Unable to save ride.', 'error');
    } finally {
      setIsSaving(false);
    }
  };

  const columns: Column<RideHistory>[] = [
    { key: 'title', header: 'Route / Title', render: (r) => <span className="font-semibold">{r.title}</span> },
    { key: 'date', header: 'Date', render: (r) => r.date },
    { key: 'dist', header: 'Distance', render: (r) => `${r.distanceKm.toFixed(1)} km` },
    { key: 'dur', header: 'Duration', render: (r) => `${r.durationMinutes} min` },
    { key: 'speed', header: 'Avg Speed', render: (r) => `${r.avgSpeedKmh.toFixed(1)} km/h` },
    { key: 'bike', header: 'Bike', render: (r) => r.bikeModel },
    {
      key: 'type',
      header: 'Type',
      render: (r) => <Badge tone={r.routeType === 'SCENIC' ? 'green' : 'blue'}>{r.routeType}</Badge>,
    },
    { key: 'cost', header: 'Fuel Cost', align: 'right', render: (r) => `₹${r.fuelCostInr.toFixed(0)}` },
  ];

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-extrabold text-[var(--text-primary)]">My Trips</h1>
          <p className="text-sm text-[var(--text-secondary)] mt-0.5">
            {totalDistanceKm.toFixed(1)} km total across {rides.length} trips • ₹{totalFuelInr.toFixed(0)} fuel spent
          </p>
        </div>
        <Button onClick={() => setShowAdd(true)} leftIcon={<Plus className="w-4 h-4" />}>
          Log Trip
        </Button>
      </div>

      {/* Filters */}
      <Card>
        <CardContent className="pt-5 flex flex-wrap items-center justify-between gap-4">
          <div className="w-full sm:w-72">
            <Input
              placeholder="Search trips or bike..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              icon={<Search className="w-4 h-4" />}
            />
          </div>
          <div className="flex items-center gap-2">
            {(['ALL', 'SCENIC', 'FASTEST'] as const).map((t) => (
              <Button
                key={t}
                size="sm"
                variant={filterType === t ? 'primary' : 'secondary'}
                onClick={() => setFilterType(t)}
              >
                {t}
              </Button>
            ))}
          </div>
        </CardContent>
      </Card>

      {isLoading ? (
        <CardSkeleton />
      ) : filtered.length === 0 ? (
        <EmptyState
          icon={<History className="w-6 h-6" />}
          title="No trips found"
          description="Your completed rides from Android and Web will appear here automatically."
          action={
            <Button onClick={() => setShowAdd(true)} leftIcon={<Plus className="w-4 h-4" />}>
              Log a Trip
            </Button>
          }
        />
      ) : (
        <DataTable columns={columns} data={filtered} keyExtractor={(r) => r.id} />
      )}

      <Dialog open={showAdd} onClose={() => setShowAdd(false)} title="Log Completed Trip">
        <form onSubmit={handleRecordRide} className="space-y-4">
          <Input
            label="Trip Title *"
            placeholder="e.g. Lavasa Ghat Morning Ride"
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            required
          />
          <div className="grid grid-cols-3 gap-3">
            <Input label="Distance (km)" type="number" step="0.1" value={dist} onChange={(e) => setDist(e.target.value)} />
            <Input label="Duration (min)" type="number" value={dur} onChange={(e) => setDur(e.target.value)} />
            <Input label="Fuel Cost (₹)" type="number" value={cost} onChange={(e) => setCost(e.target.value)} />
          </div>
          <Input label="Motorcycle" value={bikeModel} onChange={(e) => setBikeModel(e.target.value)} />
          <div className="flex gap-3">
            {(['SCENIC', 'FASTEST'] as const).map((rt) => (
              <Button
                key={rt}
                type="button"
                variant={routeType === rt ? 'primary' : 'secondary'}
                size="sm"
                onClick={() => setRouteType(rt)}
              >
                {rt}
              </Button>
            ))}
          </div>
          <div className="flex justify-end gap-3 pt-2">
            <Button type="button" variant="ghost" onClick={() => setShowAdd(false)}>
              Cancel
            </Button>
            <Button type="submit" isLoading={isSaving}>
              Save Trip
            </Button>
          </div>
        </form>
      </Dialog>
    </div>
  );
};
