/**
 * MotoNav Shared Scenic Route AI Scoring Engine (Backend Single Source of Truth)
 *
 * Used identically by both the MotoNav Website and Android App.
 * Combines:
 *  1. Real OSRM geometry & turn-by-turn road steps (alternatives=true)
 *  2. Real OSM Overpass environmental & landuse analysis (greenery, water, peaks, viewpoints, urban density)
 *  3. Motorcycle-focused curve density, low-urban-density, landscape diversity & road-type scoring
 *  4. Transparent score breakdown & graceful handling when environmental data is unavailable
 */

const OSRM_BASE = 'https://router.project-osrm.org';
const OVERPASS_URL = 'https://overpass-api.de/api/interpreter';
const USER_AGENT = 'MotoNav/1.0 (ScenicRouteAI)';

// Short-lived in-memory cache for Overpass environmental samples (10 min TTL)
const overpassCache = new Map();
const CACHE_TTL_MS = 10 * 60 * 1000;

function haversineKm(lat1, lon1, lat2, lon2) {
  const R = 6371;
  const dLat = ((lat2 - lat1) * Math.PI) / 180;
  const dLon = ((lon2 - lon1) * Math.PI) / 180;
  const a =
    Math.sin(dLat / 2) ** 2 +
    Math.sin(dLon / 2) ** 2 *
      Math.cos((lat1 * Math.PI) / 180) *
      Math.cos((lat2 * Math.PI) / 180);
  return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
}

function bearingDeg(lat1, lon1, lat2, lon2) {
  const rLat1 = (lat1 * Math.PI) / 180;
  const rLat2 = (lat2 * Math.PI) / 180;
  const dLon = ((lon2 - lon1) * Math.PI) / 180;
  const x = Math.sin(dLon) * Math.cos(rLat2);
  const y =
    Math.cos(rLat1) * Math.sin(rLat2) -
    Math.sin(rLat1) * Math.cos(rLat2) * Math.cos(dLon);
  return ((Math.atan2(x, y) * 180) / Math.PI + 360) % 360;
}

function round1(val) {
  return Math.round(val * 10) / 10;
}

function clamp01(val) {
  return Math.max(0, Math.min(1, val));
}

function sampleRoutePoints(coords, maxSamples = 5) {
  if (!coords || coords.length === 0) return [];
  if (coords.length <= maxSamples) return coords;
  const samples = [];
  for (let i = 0; i < maxSamples; i++) {
    const idx = Math.min(
      coords.length - 1,
      Math.round((i * (coords.length - 1)) / (maxSamples - 1))
    );
    samples.push(coords[idx]);
  }
  return samples;
}

async function queryOverpassForRoute(coords) {
  const samples = sampleRoutePoints(coords, 3);
  if (samples.length === 0) {
    return { available: false, reason: 'No route coordinates' };
  }

  const cacheKey = samples
    .map(([lon, lat]) => `${lat.toFixed(2)},${lon.toFixed(2)}`)
    .join('|');
  const cached = overpassCache.get(cacheKey);
  if (cached && Date.now() - cached.ts < CACHE_TTL_MS) {
    return cached.data;
  }

  const clauses = samples
    .map(
      ([lon, lat]) => `
      way(around:1000,${lat.toFixed(4)},${lon.toFixed(4)})["natural"~"wood|water|peak|cliff|ridge|heath|scrub"];
      way(around:1000,${lat.toFixed(4)},${lon.toFixed(4)})["landuse"~"forest|meadow|orchard|residential|commercial|industrial"];
      way(around:1000,${lat.toFixed(4)},${lon.toFixed(4)})["leisure"~"park|nature_reserve"];
      node(around:1000,${lat.toFixed(4)},${lon.toFixed(4)})["tourism"~"viewpoint|attraction"];
    `
    )
    .join('\n');

  const ql = `[out:json][timeout:6];(${clauses});out tags 150;`;

  try {
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), 6500);
    const res = await fetch(OVERPASS_URL, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8',
        'User-Agent': USER_AGENT,
      },
      body: `data=${encodeURIComponent(ql)}`,
      signal: controller.signal,
    });
    clearTimeout(timer);

    if (!res.ok) {
      return { available: false, reason: `Overpass HTTP ${res.status}` };
    }

    const json = await res.json();
    const elements = Array.isArray(json.elements) ? json.elements : [];

    let greeneryCount = 0;
    let waterCount = 0;
    let mountainScenicCount = 0;
    let urbanCount = 0;
    const landscapeTypes = new Set();

    for (const el of elements) {
      const tags = el.tags || {};
      if (
        tags.natural === 'wood' ||
        tags.landuse === 'forest' ||
        tags.landuse === 'meadow' ||
        tags.landuse === 'orchard' ||
        tags.landuse === 'vineyard' ||
        tags.landuse === 'recreation_ground' ||
        tags.leisure === 'park' ||
        tags.leisure === 'nature_reserve' ||
        tags.natural === 'heath' ||
        tags.natural === 'scrub' ||
        tags.natural === 'grassland'
      ) {
        greeneryCount++;
        landscapeTypes.add('Greenery & Forest');
      }
      if (tags.natural === 'water' || tags.waterway) {
        waterCount++;
        landscapeTypes.add('Rivers & Water');
      }
      if (
        tags.natural === 'peak' ||
        tags.natural === 'cliff' ||
        tags.natural === 'ridge' ||
        tags.mountain_pass === 'yes' ||
        tags.tourism === 'viewpoint' ||
        tags.tourism === 'attraction'
      ) {
        mountainScenicCount++;
        landscapeTypes.add('Peaks & Viewpoints');
      }
      if (
        tags.landuse === 'residential' ||
        tags.landuse === 'commercial' ||
        tags.landuse === 'industrial' ||
        tags.landuse === 'retail'
      ) {
        urbanCount++;
        landscapeTypes.add('Urban Built-Up');
      }
    }

    const result = {
      available: true,
      totalElements: elements.length,
      greeneryCount,
      waterCount,
      mountainScenicCount,
      urbanCount,
      landscapeTypes: Array.from(landscapeTypes),
    };

    overpassCache.set(cacheKey, { ts: Date.now(), data: result });
    return result;
  } catch (err) {
    return { available: false, reason: err.message || 'Overpass timeout' };
  }
}

function analyzeRoadSteps(route) {
  const stepNames = [];
  const steps = [];
  let highwayCount = 0;
  let scenicRoadCount = 0;
  let urbanRoadCount = 0;
  let openRuralCount = 0;

  for (const leg of route.legs || []) {
    for (const s of leg.steps || []) {
      const rawName = (s.name || '').trim();
      if (s.name !== undefined) stepNames.push(rawName);
      const modifier = s.maneuver?.modifier ? ` (${s.maneuver.modifier})` : '';
      const road = rawName ? `onto ${rawName}` : 'on route';
      steps.push({
        instruction: `${s.maneuver?.type || 'Continue'}${modifier} ${road}`,
        distanceM: Math.round(s.distance || 0),
      });

      const lower = rawName.toLowerCase();
      if (
        lower.includes('expressway') ||
        lower.includes('motorway') ||
        lower.includes('bypass') ||
        lower.includes('ring road')
      ) {
        highwayCount++;
      } else if (
        lower.includes('ghat') ||
        lower.includes('pass') ||
        lower.includes('forest') ||
        lower.includes('hill') ||
        lower.includes('valley') ||
        lower.includes('lake') ||
        lower.includes('dam') ||
        lower.includes('coastal') ||
        lower.includes('scenic')
      ) {
        scenicRoadCount++;
      } else if (
        lower.includes('street') ||
        lower.includes('avenue') ||
        lower.includes('lane') ||
        lower.includes('colony') ||
        lower.includes('nagar') ||
        lower.includes('market') ||
        lower.includes('bazaar') ||
        lower.includes('circle') ||
        lower.includes('chowk') ||
        lower.includes('sector')
      ) {
        urbanRoadCount++;
      } else if (
        !lower ||
        /^(nh|sh|mh|mdh|odr|[a-z]{1,3}-?\d+)/.test(lower) ||
        lower.includes('rural') ||
        lower.includes('village')
      ) {
        openRuralCount++;
      } else {
        openRuralCount += 0.5;
      }
    }
  }

  const total = Math.max(1, stepNames.length);
  const urbanStepRatio = clamp01(urbanRoadCount / total);
  const highwayRatio = clamp01(highwayCount / total);
  const scenicKeywordRatio = clamp01((scenicRoadCount * 1.5 + openRuralCount * 0.65) / total);

  return {
    stepCount: steps.length,
    steps,
    urbanStepRatio,
    highwayRatio,
    scenicKeywordRatio,
    scenicRoadCount,
    urbanRoadCount,
    highwayCount,
  };
}

function analyzeCurvature(rawCoords) {
  if (!rawCoords || rawCoords.length < 3) {
    return {
      curveCount: 0,
      curveDensity: 0,
      avgBearingChange: 0,
      elevationVariation: 0,
      geoDistKm: 0,
    };
  }

  const bearings = [];
  let geoDistKm = 0;
  let latMin = Infinity;
  let latMax = -Infinity;

  for (let i = 0; i < rawCoords.length; i++) {
    const [lon, lat] = rawCoords[i];
    if (lat < latMin) latMin = lat;
    if (lat > latMax) latMax = lat;
    if (i < rawCoords.length - 1) {
      const [nLon, nLat] = rawCoords[i + 1];
      bearings.push(bearingDeg(lat, lon, nLat, nLon));
      geoDistKm += haversineKm(lat, lon, nLat, nLon);
    }
  }

  let totalBearingChange = 0;
  let curveCount = 0;
  for (let i = 1; i < bearings.length; i++) {
    let diff = Math.abs(bearings[i] - bearings[i - 1]);
    if (diff > 180) diff = 360 - diff;
    totalBearingChange += diff;
    if (diff > 5.0) curveCount++;
  }

  const avgBearingChange =
    bearings.length > 1 ? totalBearingChange / (bearings.length - 1) : 0;
  const curveDensity = geoDistKm > 0.5 ? curveCount / geoDistKm : 0;

  // Conservative terrain variation heuristic from latitude span + curvature intensity
  const latSpanKm = Math.max(0, (latMax - latMin) * 111.0);
  const elevationVariation = Math.min(
    800,
    Math.round(latSpanKm * 3.5 + Math.min(curveDensity, 12) * 18)
  );

  return {
    curveCount,
    curveDensity,
    avgBearingChange,
    elevationVariation,
    geoDistKm,
  };
}

function normalizeCurveDensity(curvesPerKm) {
  if (curvesPerKm <= 0.5) return 0.08;
  if (curvesPerKm <= 1.5) return 0.22;
  if (curvesPerKm <= 3.0) return 0.42;
  if (curvesPerKm <= 5.0) return 0.62;
  if (curvesPerKm <= 7.5) return 0.80;
  if (curvesPerKm <= 10.0) return 0.92;
  return 1.0;
}

function normalizeElevation(meters) {
  if (meters <= 15) return 0.1;
  if (meters <= 60) return 0.25;
  if (meters <= 120) return 0.42;
  if (meters <= 220) return 0.62;
  if (meters <= 360) return 0.8;
  return 0.95;
}

async function scoreSingleRoute(route, fastestKm, routeIndex, envData) {
  const rawCoords = route.geometry?.coordinates || [];
  const polyline = rawCoords
    .filter((pt) => Array.isArray(pt) && pt.length >= 2)
    .map(([lon, lat]) => ({ latitude: lat, longitude: lon }));

  const distKm = round1(route.distance / 1000.0);
  const durationMins = Math.max(1, Math.round(route.duration / 60.0));
  const detourPercent =
    fastestKm > 0.5 ? round1(((route.distance / 1000.0 - fastestKm) / fastestKm) * 100.0) : 0;

  const curvature = analyzeCurvature(rawCoords);
  const roadStats = analyzeRoadSteps(route);

  // 1. Curve Density (30%)
  const curveDensityScore = normalizeCurveDensity(curvature.curveDensity);

  // 2. Greenery & Natural Surroundings (25%) — NO expressway inflation!
  let naturalAreaScore;
  let greenerySource;
  if (envData.available) {
    const natureTotal =
      envData.greeneryCount + envData.waterCount * 1.3 + envData.mountainScenicCount * 1.4;
    const totalEnv = natureTotal + envData.urbanCount;
    const osmNatureRatio = totalEnv > 0 ? natureTotal / totalEnv : 0.35;
    naturalAreaScore = clamp01(osmNatureRatio * 0.75 + roadStats.scenicKeywordRatio * 0.25);
    greenerySource = 'OSM Overpass + Road Tags';
  } else {
    naturalAreaScore = clamp01(roadStats.scenicKeywordRatio * 0.85 + 0.1);
    greenerySource = 'Road-Environment Proxy (Overpass unavailable)';
  }

  // 3. Low Urban Density (20%)
  let urbanPenalty;
  if (envData.available) {
    const totalEnv =
      envData.greeneryCount + envData.waterCount + envData.mountainScenicCount + envData.urbanCount;
    const osmUrbanRatio = totalEnv > 0 ? envData.urbanCount / totalEnv : 0.3;
    urbanPenalty = clamp01(osmUrbanRatio * 0.65 + roadStats.urbanStepRatio * 0.35);
  } else {
    const stepsPerKm = distKm > 0.5 ? roadStats.stepCount / distKm : 1;
    const junctionUrbanFactor = clamp01((stepsPerKm - 0.8) / 4.0);
    urbanPenalty = clamp01(roadStats.urbanStepRatio * 0.6 + junctionUrbanFactor * 0.4);
  }
  const urbanDensityScore = clamp01(1.0 - urbanPenalty);

  // 4. Landscape & Road Environment Diversity (15%)
  const elevationVariationScore = normalizeElevation(curvature.elevationVariation);
  const landscapeDiversityRatio = envData.available
    ? clamp01(envData.landscapeTypes.length / 4.0)
    : clamp01(
        (curvature.curveDensity > 4 ? 0.4 : 0.15) +
          (roadStats.scenicRoadCount > 0 ? 0.35 : 0.15) +
          elevationVariationScore * 0.3
      );
  const landscapeDiversityScore = clamp01(
    landscapeDiversityRatio * 0.6 + elevationVariationScore * 0.4
  );

  // 5. Motorcycle Road Quality (10%) — winding open/scenic roads > monotonous expressways > city streets
  const roadTypeScore = clamp01(
    0.75 - roadStats.highwayRatio * 0.35 - roadStats.urbanStepRatio * 0.4 + (curveDensityScore > 0.5 ? 0.2 : 0)
  );

  // 6. Detour Efficiency (gentle penalty only if detour > 35% so genuinely scenic routes aren't penalized)
  const efficiencyScore =
    detourPercent <= 25 ? 1.0 : detourPercent <= 40 ? 0.85 : detourPercent <= 60 ? 0.6 : 0.35;
  const detourPenaltyFactor = detourPercent > 35 ? clamp01(1.0 - (detourPercent - 35) / 150.0) : 1.0;

  const weightedRaw =
    curveDensityScore * 0.30 +
    naturalAreaScore * 0.25 +
    urbanDensityScore * 0.20 +
    landscapeDiversityScore * 0.15 +
    roadTypeScore * 0.10;

  const scenicScore = Math.max(0, Math.min(100, Math.round(weightedRaw * detourPenaltyFactor * 100)));

  const reasons = [];
  if (curvature.curveCount > 0) {
    reasons.push(
      `${curvature.curveCount.toLocaleString('en-US')} meaningful bends (${curvature.curveDensity.toFixed(1)}/km)`
    );
  } else {
    reasons.push('Straight corridor with minimal curvature');
  }

  if (envData.available) {
    const natureItems = envData.greeneryCount + envData.waterCount + envData.mountainScenicCount;
    reasons.push(
      `OSM environment: ${natureItems} natural/scenic features vs ${envData.urbanCount} urban zones`
    );
  } else {
    reasons.push('OSM Overpass unavailable — scored from road geometry & step classification');
  }

  if (urbanDensityScore >= 0.65) {
    reasons.push('Low urban density — open riding corridor');
  } else {
    reasons.push('Moderate-to-high urban density segments');
  }

  if (detourPercent > 0.5) {
    reasons.push(`${detourPercent}% longer than the fastest route`);
  } else {
    reasons.push('Fastest transit distance');
  }

  const breakdown = [
    {
      factor: 'Curve & Twistiness Density',
      weightPercent: 30,
      score: Math.round(curveDensityScore * 100),
      detail: `${curvature.curveCount} bends (${curvature.curveDensity.toFixed(1)}/km)`,
    },
    {
      factor: 'Greenery & Natural Surroundings',
      weightPercent: 25,
      score: Math.round(naturalAreaScore * 100),
      detail: envData.available
        ? `${envData.greeneryCount} greenery, ${envData.waterCount} water, ${envData.mountainScenicCount} peaks/views`
        : 'Road-environment proxy (OSM Overpass offline)',
    },
    {
      factor: 'Low Urban Density',
      weightPercent: 20,
      score: Math.round(urbanDensityScore * 100),
      detail: `${Math.round((1 - urbanDensityScore) * 100)}% estimated urban exposure`,
    },
    {
      factor: 'Landscape & Terrain Diversity',
      weightPercent: 15,
      score: Math.round(landscapeDiversityScore * 100),
      detail:
        envData.available && envData.landscapeTypes.length > 0
          ? envData.landscapeTypes.join(', ')
          : `~${curvature.elevationVariation}m terrain variation`,
    },
    {
      factor: 'Motorcycle Road Suitability',
      weightPercent: 10,
      score: Math.round(roadTypeScore * 100),
      detail:
        roadStats.highwayRatio > 0.4
          ? 'Expressway / highway dominant'
          : 'Twisty / open non-expressway roads',
    },
  ];

  return {
    routeIndex,
    polyline,
    distanceKm: distKm,
    durationMins,
    scenicScore,
    curveDensityScore: Number(curveDensityScore.toFixed(3)),
    elevationVariationScore: Number(elevationVariationScore.toFixed(3)),
    naturalAreaScore: Number(naturalAreaScore.toFixed(3)),
    urbanDensityScore: Number(urbanDensityScore.toFixed(3)),
    roadTypeScore: Number(roadTypeScore.toFixed(3)),
    efficiencyScore: Number(efficiencyScore.toFixed(3)),
    detourPercent,
    scenicReasons: reasons,
    breakdown,
    envDataAvailable: envData.available,
    greenerySource,
    steps: roadStats.steps,
    routeFeatures: {
      coordinateCount: polyline.length,
      curveDensity: Number(curvature.curveDensity.toFixed(2)),
      estimatedElevationVariation: curvature.elevationVariation,
      ruralSegmentRatio: Number(naturalAreaScore.toFixed(3)),
      curveCount: curvature.curveCount,
      avgBearingChange: Number(curvature.avgBearingChange.toFixed(2)),
      approximateLengthKm: distKm,
      stepCount: roadStats.stepCount,
    },
  };
}

async function compareScenicRoutes({ originLat, originLon, destLat, destLon, destinationName }) {
  const coords = `${originLon},${originLat};${destLon},${destLat}`;
  const osrmUrl = `${OSRM_BASE}/route/v1/driving/${coords}?overview=full&geometries=geojson&steps=true&alternatives=true`;

  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), 12000);
  const res = await fetch(osrmUrl, {
    headers: { 'User-Agent': USER_AGENT },
    signal: controller.signal,
  });
  clearTimeout(timer);

  if (!res.ok) {
    throw new Error(`OSRM routing failed with HTTP ${res.status}`);
  }

  const body = await res.json();
  if (body.code !== 'Ok' || !Array.isArray(body.routes) || body.routes.length === 0) {
    throw new Error('No routes found between these locations.');
  }

  const routes = body.routes;
  const fastestKm = routes[0].distance / 1000.0;

  // Fetch Overpass environmental data for all route alternatives in parallel
  const envResults = await Promise.all(
    routes.map((r) => queryOverpassForRoute(r.geometry?.coordinates || []))
  );

  const scoredRoutes = await Promise.all(
    routes.map((r, idx) => scoreSingleRoute(r, fastestKm, idx, envResults[idx]))
  );

  const fastestRoute = scoredRoutes[0];
  let scenicRoute = null;
  if (scoredRoutes.length > 1) {
    scenicRoute = scoredRoutes
      .slice(1)
      .reduce((best, cur) => (cur.scenicScore > best.scenicScore ? cur : best), scoredRoutes[1]);
  }

  return {
    destinationName: destinationName || 'Destination',
    fastestRoute,
    scenicRoute,
    scoringEngineVersion: '2.0-shared-osm',
  };
}

module.exports = {
  compareScenicRoutes,
  scoreSingleRoute,
};
