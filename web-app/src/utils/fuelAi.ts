export interface FuelPrediction {
  effectiveMileageKmpl: number;
  fuelRequiredLitres: number;
  estimatedCostInr: number;
  safeReachableRangeKm: number;
  totalTankRangeKm: number;
  efficiencyRating: string;
}

export function predictFuelTelemetry(params: {
  distanceKm: number;
  baseMileageKmpl: number;
  tankCapacityLitres: number;
  fuelLevelPercent: number;
  petrolPriceInr: number;
  cruiseSpeedKmh: number;
  headwindKmh: number;
  elevationGainM: number;
}): FuelPrediction {
  const {
    distanceKm,
    baseMileageKmpl,
    tankCapacityLitres,
    fuelLevelPercent,
    petrolPriceInr,
    cruiseSpeedKmh,
    headwindKmh,
    elevationGainM,
  } = params;

  // Aerodynamic drag penalty above 70 km/h + headwind factor
  const speedPenalty = cruiseSpeedKmh > 70 ? ((cruiseSpeedKmh - 70) / 70) * 0.18 : 0;
  const windPenalty = Math.max(0, headwindKmh) * 0.004;
  const elevPenalty = Math.max(0, elevationGainM) * 0.00008;

  const factor = Math.max(0.55, 1 - speedPenalty - windPenalty - elevPenalty);
  const effectiveMileageKmpl = Math.max(5, Math.round(baseMileageKmpl * factor * 10) / 10);

  const fuelRequiredLitres =
    effectiveMileageKmpl > 0 ? Math.round((distanceKm / effectiveMileageKmpl) * 100) / 100 : 0;
  const estimatedCostInr = Math.round(fuelRequiredLitres * petrolPriceInr);

  const currentLitres = (tankCapacityLitres * fuelLevelPercent) / 100;
  const totalTankRangeKm = Math.round(tankCapacityLitres * effectiveMileageKmpl * 10) / 10;
  const safeReachableRangeKm = Math.round(currentLitres * effectiveMileageKmpl * 0.88 * 10) / 10;

  const efficiencyRating =
    factor >= 0.9 ? 'Optimal Cruise' : factor >= 0.78 ? 'Standard Highway Burn' : 'High Drag / Climb';

  return {
    effectiveMileageKmpl,
    fuelRequiredLitres,
    estimatedCostInr,
    safeReachableRangeKm,
    totalTankRangeKm,
    efficiencyRating,
  };
}
