import React, { useCallback, useEffect, useState } from 'react';
import {
  Bike as BikeIcon,
  Plus,
  Trash2,
  Fuel,
  Gauge,
  Wrench,
  CheckCircle2,
} from 'lucide-react';
import {
  Badge,
  Button,
  Card,
  CardContent,
  CardSkeleton,
  ConfirmDialog,
  Dialog,
  EmptyState,
  Input,
  useToast,
} from '../../components/ui';
import { useAuth } from '../../store/AuthContext';
import { bikeService } from '../../services/bikeService';
import { extrasService } from '../../services/rideService';
import type { Bike, MaintenanceRecord } from '../../types/models';

export const GaragePage: React.FC = () => {
  const { user } = useAuth();
  const { showToast } = useToast();

  const [bikes, setBikes] = useState<Bike[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  // Add Bike Modal
  const [showAdd, setShowAdd] = useState(false);
  const [make, setMake] = useState('');
  const [model, setModel] = useState('');
  const [year, setYear] = useState('2024');
  const [mileage, setMileage] = useState('30.0');
  const [tank, setTank] = useState('15.0');
  const [isDefault, setIsDefault] = useState(false);
  const [formError, setFormError] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  // Delete Confirmation
  const [bikeToDelete, setBikeToDelete] = useState<Bike | null>(null);
  const [isDeleting, setIsDeleting] = useState(false);

  // Maintenance Logs Modal
  const [maintBike, setMaintBike] = useState<Bike | null>(null);
  const [maintLogs, setMaintLogs] = useState<MaintenanceRecord[]>([]);
  const [serviceType, setServiceType] = useState('Oil Change');
  const [odometer, setOdometer] = useState('5000');
  const [cost, setCost] = useState('1500');
  const [notes, setNotes] = useState('');

  const loadBikes = useCallback(async () => {
    if (!user?.id) return;
    setIsLoading(true);
    setError(null);
    try {
      const list = await bikeService.getBikes(user.id);
      setBikes(list);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to load garage.');
    } finally {
      setIsLoading(false);
    }
  }, [user?.id]);

  useEffect(() => {
    loadBikes();
  }, [loadBikes]);

  const handleAddBike = async (e: React.FormEvent) => {
    e.preventDefault();
    setFormError('');
    if (!user?.id) return;

    const cleanMake = make.trim();
    const cleanModel = model.trim();
    const yr = Number(year);
    const mlg = Number(mileage);
    const tnk = Number(tank);

    if (!cleanMake) return setFormError('Bike brand is required.');
    if (!cleanModel) return setFormError('Bike model is required.');
    if (!Number.isInteger(yr) || yr < 1950 || yr > 2030)
      return setFormError('Enter a valid model year (1950–2030).');
    if (isNaN(mlg) || mlg <= 0 || mlg > 200)
      return setFormError('Enter a valid mileage (km/L).');
    if (isNaN(tnk) || tnk <= 0 || tnk > 100)
      return setFormError('Enter a valid fuel tank capacity (L).');

    setIsSaving(true);
    try {
      await bikeService.addBike(user.id, {
        make: cleanMake,
        model: cleanModel,
        year: yr,
        mileageKmpl: mlg,
        fuelTankCapacityLitres: tnk,
        isDefault: isDefault || bikes.length === 0,
      });
      showToast('Bike added to your MySQL garage!', 'success');
      setShowAdd(false);
      setMake('');
      setModel('');
      await loadBikes();
    } catch (err) {
      setFormError(err instanceof Error ? err.message : 'Failed to add bike.');
    } finally {
      setIsSaving(false);
    }
  };

  const handleDelete = async () => {
    if (!user?.id || !bikeToDelete) return;
    setIsDeleting(true);
    try {
      await bikeService.deleteBike(user.id, bikeToDelete.id);
      showToast(`${bikeToDelete.make} ${bikeToDelete.model} deleted.`, 'info');
      setBikeToDelete(null);
      await loadBikes();
    } catch (err) {
      showToast(err instanceof Error ? err.message : 'Unable to delete bike.', 'error');
    } finally {
      setIsDeleting(false);
    }
  };

  const openMaintenance = async (bike: Bike) => {
    setMaintBike(bike);
    try {
      const logs = await extrasService.getMaintenance(bike.id);
      setMaintLogs(logs);
    } catch {
      setMaintLogs([]);
    }
  };

  const handleAddMaintenance = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!maintBike) return;
    try {
      await extrasService.addMaintenance({
        bikeId: maintBike.id,
        serviceType: serviceType.trim() || 'General Service',
        odometerKm: Number(odometer) || 0,
        serviceDate: new Date().toISOString().slice(0, 10),
        costInr: Number(cost) || 0,
        notes: notes.trim(),
      });
      showToast('Maintenance log saved!', 'success');
      setNotes('');
      const logs = await extrasService.getMaintenance(maintBike.id);
      setMaintLogs(logs);
    } catch (err) {
      showToast(err instanceof Error ? err.message : 'Failed to save log.', 'error');
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-extrabold text-[var(--text-primary)]">Motorcycle Garage</h1>
          <p className="text-sm text-[var(--text-secondary)] mt-0.5">
            {bikes.length === 0
              ? 'No bikes added yet'
              : `${bikes.length} saved motorcycle${bikes.length === 1 ? '' : 's'} synced with MySQL`}
          </p>
        </div>
        <Button onClick={() => setShowAdd(true)} leftIcon={<Plus className="w-4 h-4" />}>
          Add Bike
        </Button>
      </div>

      {error && (
        <div className="p-4 rounded-xl bg-[#EF4444]/10 border border-[#EF4444]/40 text-sm text-[#EF4444]">
          {error}
        </div>
      )}

      {isLoading ? (
        <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4">
          <CardSkeleton />
          <CardSkeleton />
        </div>
      ) : bikes.length === 0 ? (
        <EmptyState
          icon={<BikeIcon className="w-7 h-7" />}
          title="Your Garage is empty"
          description="Add your motorcycle to unlock Fuel System AI range predictions and maintenance tracking."
          action={
            <Button onClick={() => setShowAdd(true)} leftIcon={<Plus className="w-4 h-4" />}>
              Add Bike
            </Button>
          }
        />
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4">
          {bikes.map((bike) => {
            const estRange = Math.round(bike.mileageKmpl * bike.fuelTankCapacityLitres);
            return (
              <Card key={bike.id} className={bike.isDefault ? 'border-[var(--accent)]' : ''}>
                <CardContent className="pt-5 space-y-4">
                  <div className="flex items-start justify-between gap-3">
                    <div className="flex items-center gap-3">
                      <div className="w-11 h-11 rounded-xl bg-[var(--bg-elevated)] flex items-center justify-center text-[var(--accent)]">
                        <BikeIcon className="w-5 h-5" />
                      </div>
                      <div>
                        <div className="flex items-center gap-2">
                          <h3 className="font-bold text-[var(--text-primary)]">
                            {bike.make} {bike.model}
                          </h3>
                          {bike.isDefault && <Badge tone="green">PRIMARY</Badge>}
                        </div>
                        <p className="text-xs text-[var(--text-secondary)]">{bike.year || 2024} Model</p>
                      </div>
                    </div>

                    <button
                      onClick={() => setBikeToDelete(bike)}
                      className="p-2 rounded-lg text-[var(--text-secondary)] hover:text-[#EF4444] hover:bg-[#EF4444]/10 transition-colors cursor-pointer"
                      aria-label="Delete bike"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>

                  <div className="grid grid-cols-3 gap-2">
                    <div className="p-2.5 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-color)]">
                      <div className="flex items-center gap-1 text-[10px] text-[var(--text-secondary)]">
                        <Gauge className="w-3 h-3 text-[var(--accent)]" /> Mileage
                      </div>
                      <p className="text-xs font-bold text-[var(--text-primary)] mt-0.5">
                        {bike.mileageKmpl} km/L
                      </p>
                    </div>
                    <div className="p-2.5 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-color)]">
                      <div className="flex items-center gap-1 text-[10px] text-[var(--text-secondary)]">
                        <Fuel className="w-3 h-3 text-[#F59E0B]" /> Tank
                      </div>
                      <p className="text-xs font-bold text-[var(--text-primary)] mt-0.5">
                        {bike.fuelTankCapacityLitres} L
                      </p>
                    </div>
                    <div className="p-2.5 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-color)]">
                      <div className="flex items-center gap-1 text-[10px] text-[var(--text-secondary)]">
                        <CheckCircle2 className="w-3 h-3 text-[#10B981]" /> Range
                      </div>
                      <p className="text-xs font-bold text-[#10B981] mt-0.5">{estRange} km</p>
                    </div>
                  </div>

                  <Button
                    variant="secondary"
                    size="sm"
                    className="w-full"
                    leftIcon={<Wrench className="w-3.5 h-3.5" />}
                    onClick={() => openMaintenance(bike)}
                  >
                    Maintenance Logs
                  </Button>
                </CardContent>
              </Card>
            );
          })}
        </div>
      )}

      {/* Add Bike Dialog */}
      <Dialog
        open={showAdd}
        onClose={() => setShowAdd(false)}
        title="Add Motorcycle"
        subtitle="Save a bike to your Moto Nav garage"
      >
        <form onSubmit={handleAddBike} className="space-y-4">
          {formError && (
            <div className="p-3 rounded-xl bg-[#EF4444]/15 border border-[#EF4444]/40 text-xs text-[#EF4444]">
              {formError}
            </div>
          )}
          <Input
            label="Bike Brand *"
            placeholder="e.g. Royal Enfield"
            value={make}
            onChange={(e) => setMake(e.target.value)}
          />
          <Input
            label="Bike Model *"
            placeholder="e.g. Himalayan 450"
            value={model}
            onChange={(e) => setModel(e.target.value)}
          />
          <div className="grid grid-cols-3 gap-3">
            <Input
              label="Year *"
              type="number"
              value={year}
              onChange={(e) => setYear(e.target.value)}
            />
            <Input
              label="Mileage (km/L) *"
              type="number"
              step="0.1"
              value={mileage}
              onChange={(e) => setMileage(e.target.value)}
            />
            <Input
              label="Tank (L) *"
              type="number"
              step="0.1"
              value={tank}
              onChange={(e) => setTank(e.target.value)}
            />
          </div>
          <label className="flex items-center gap-2.5 text-sm text-[var(--text-primary)] cursor-pointer">
            <input
              type="checkbox"
              checked={isDefault}
              onChange={(e) => setIsDefault(e.target.checked)}
              className="rounded accent-[var(--accent)]"
            />
            Set as Primary Bike for Fuel System AI
          </label>
          <div className="flex justify-end gap-3 pt-2">
            <Button type="button" variant="ghost" onClick={() => setShowAdd(false)}>
              Cancel
            </Button>
            <Button type="submit" isLoading={isSaving}>
              Save Bike
            </Button>
          </div>
        </form>
      </Dialog>

      {/* Delete Confirmation */}
      <ConfirmDialog
        open={Boolean(bikeToDelete)}
        onClose={() => setBikeToDelete(null)}
        onConfirm={handleDelete}
        isLoading={isDeleting}
        title={`Delete ${bikeToDelete?.make} ${bikeToDelete?.model}?`}
        message="This will permanently remove this motorcycle from your MySQL garage."
        confirmLabel="Delete"
      />

      {/* Maintenance Logs Dialog */}
      <Dialog
        open={Boolean(maintBike)}
        onClose={() => setMaintBike(null)}
        title={`Maintenance — ${maintBike?.make} ${maintBike?.model}`}
        subtitle="Service records stored in bike_maintenance"
      >
        <div className="space-y-5">
          <form onSubmit={handleAddMaintenance} className="space-y-3 p-4 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-color)]">
            <p className="text-xs font-bold text-[var(--accent-bright)] uppercase">Add Service Log</p>
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
              <Input label="Service Type" value={serviceType} onChange={(e) => setServiceType(e.target.value)} />
              <Input label="Odometer (km)" type="number" value={odometer} onChange={(e) => setOdometer(e.target.value)} />
              <Input label="Cost (₹)" type="number" value={cost} onChange={(e) => setCost(e.target.value)} />
            </div>
            <Input label="Notes" placeholder="e.g. Motul 10W50 synthetic" value={notes} onChange={(e) => setNotes(e.target.value)} />
            <Button type="submit" size="sm">Save Log</Button>
          </form>

          <div className="space-y-2">
            {maintLogs.length === 0 ? (
              <p className="text-xs text-[var(--text-secondary)] text-center py-4">No service logs recorded yet.</p>
            ) : (
              maintLogs.map((log) => (
                <div key={log.id} className="p-3 rounded-xl bg-[var(--bg-deep)] border border-[var(--border-color)] flex items-center justify-between text-xs">
                  <div>
                    <p className="font-bold text-[var(--text-primary)]">{log.service_type}</p>
                    <p className="text-[var(--text-secondary)]">{log.service_date} • {log.odometer_km} km {log.notes ? `• ${log.notes}` : ''}</p>
                  </div>
                  <span className="font-bold text-[#10B981]">₹{log.cost_inr}</span>
                </div>
              ))
            )}
          </div>
        </div>
      </Dialog>
    </div>
  );
};
