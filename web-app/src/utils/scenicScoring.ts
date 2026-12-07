import type { OsrmRoute } from '../types/models';

export interface ScenicRouteScored {
  routeIndex: number;
  polyline: [number, number][]; // [lat, lon]
  distanceKm: number;
  durationMins: number;
  scenicScore: number;
  detourPercent: number;
  curveCount: number;
  curveDensity: number;
  reasons: string[];
  steps: { instruction: string; distanceM: number }[];
}

function haversineKm(a: [number, number], b: [number, number]): number {
  const R = 6371;
  const dLat = ((b[0] - a[0]) * Math.PI) / 180;
  const dLon = ((b[1] - a[1]) * Math.PI) / 180;
  const lat1 = (a[0] * Math.PI) / 180;
  const lat2 = (b[0] * Math.PI) / 180;
  const s =
    Math.sin(dLat / 2) ** 2 +
    Math.sin(dLon / 2) ** 2 * Math.cos(lat1) * Math.cos(lat2);
  return R * 2 * Math.atan2(Math.sqrt(s), Math.sqrt(1 - s));
}

function bearingDeg(a: [number, number], b: [number, number]): number {
  const lat1 = (a[0] * Math.PI) / 180;
  const lat2 = (b[0] * Math.PI) / 180;
  const dLon = ((b[1] - a[1]) * Math.PI) / 180;
  const x = Math.sin(dLon) * Math.cos(lat2);
  const y = Math.cos(lat1) * Math.sin(lat2) - Math.sin(lat1) * Math.cos(lat2) * Math.cos(dLon);
  return ((Math.atan2(x, y) * 180) / Math.PI + 360) % 360;
}

export function scoreOsrmRoute(
  route: OsrmRoute,
  fastestKm: number,
  routeIndex: number
): ScenicRouteScored {
  const raw = route.geometry?.coordinates || [];
  const polyline: [number, number][] = raw.map(([lon, lat]) => [lat, lon]);
  const distKm = Math.round((route.distance / 1000) * 10) / 10;
  const durationMins = Math.max(1, Math.round(route.duration / 60));

  // Curvature analysis
  let curveCount = 0;
  if (polyline.length >= 3) {
    let prevBearing = bearingDeg(polyline[0], polyline[1]);
    for (let i = 1; i < polyline.length - 1; i++) {
      const b = bearingDeg(polyline[i], polyline[i + 1]);
      let diff = Math.abs(b - prevBearing);
      if (diff > 180) diff = 360 - diff;
      if (diff > 5) curveCount++;
      prevBearing = b;
    }
  }

  let totalGeoKm = 0;
  for (let i = 0; i < polyline.length - 1; i++) {
    totalGeoKm += haversineKm(polyline[i], polyline[i + 1]);
  }
  const curveDensity = totalGeoKm > 0.5 ? curveCount / totalGeoKm : 0;

  // Rural vs urban estimation from step road names
  const stepNames: string[] = [];
  const steps: { instruction: string; distanceM: number }[] = [];
  for (const leg of route.legs || []) {
    for (const s of leg.steps || []) {
      if (s.name !== undefined) stepNames.push(s.name);
      const modifier = s.maneuver?.modifier ? ` (${s.maneuver.modifier})` : '';
      const road = s.name ? `onto ${s.name}` : 'on route';
      steps.push({
        instruction: `${s.maneuver?.type || 'Continue'}${modifier} ${road}`,
        distanceM: Math.round(s.distance),
      });
    }
  }

  let ruralCount = 0;
  for (const n of stepNames) {
    const l = n.toLowerCase().trim();
    if (
      !l ||
      /^(nh|sh|mh|[a-z]{1,3}-?\d+)/.test(l) ||
      l.includes('highway') ||
      l.includes('bypass') ||
      l.includes('ghat') ||
      l.includes('pass')
    ) {
      ruralCount++;
    } else if (
      !l.includes('street') &&
      !l.includes('lane') &&
      !l.includes('nagar') &&
      !l.includes('market')
    ) {
      ruralCount += 0.6;
    }
  }
  const ruralRatio = stepNames.length > 0 ? Math.min(1, ruralCount / stepNames.length) : 0.5;

  // Normalized sub-scores
  const curveScore =
    curveDensity > 8 ? 1 : curveDensity > 5 ? 0.8 : curveDensity > 2 ? 0.5 : curveDensity > 1 ? 0.25 : 0.1;
  const detourPercent = fastestKm > 0.5 ? ((distKm - fastestKm) / fastestKm) * 100 : 0;
  const efficiencyScore =
    detourPercent <= 5 ? 0.95 : detourPercent <= 15 ? 0.75 : detourPercent <= 20 ? 0.5 : 0.2;
  const stepsPerKm = distKm > 0.5 ? steps.length / distKm : 1;
  const roadTypeScore = stepsPerKm < 1 ? 0.9 : stepsPerKm < 2.5 ? 0.65 : 0.3;

  const rawScore =
    ruralRatio * 0.35 +
    curveScore * 0.25 +
    ruralRatio * 0.15 +
    roadTypeScore * 0.15 +
    efficiencyScore * 0.10;
  const scenicScore = Math.max(0, Math.min(100, Math.round(rawScore * 100)));

  const reasons: string[] = [];
  if (curveScore >= 0.5) {
    reasons.push(`Good curve density — ${curveCount} meaningful bends`);
  } else {
    reasons.push('Mostly straight highway/arterial sections');
  }
  if (ruralRatio >= 0.65) {
    reasons.push('Lower urban density — more open-road riding');
  } else {
    reasons.push('Mixed urban & open-road segments');
  }
  if (detourPercent > 0.5) {
    reasons.push(`${Math.round(detourPercent)}% longer than the fastest route`);
  } else {
    reasons.push('Matches fastest transit distance');
  }

  return {
    routeIndex,
    polyline,
    distanceKm: distKm,
    durationMins,
    scenicScore,
    detourPercent: Math.round(detourPercent * 10) / 10,
    curveCount,
    curveDensity: Math.round(curveDensity * 10) / 10,
    reasons,
    steps,
  };
}
