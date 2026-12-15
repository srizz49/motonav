import { apiClient, unwrapApiResponse } from './apiClient';
import type { ApiResponse } from '../types/models';

export interface ScenicBreakdownItem {
  factor: string;
  weightPercent: number;
  score: number;
  detail: string;
}

export interface BackendScenicRoute {
  routeIndex: number;
  polyline: { latitude: number; longitude: number }[];
  distanceKm: number;
  durationMins: number;
  scenicScore: number;
  curveDensityScore: number;
  elevationVariationScore: number;
  naturalAreaScore: number;
  urbanDensityScore: number;
  roadTypeScore: number;
  efficiencyScore: number;
  detourPercent: number;
  scenicReasons: string[];
  breakdown: ScenicBreakdownItem[];
  envDataAvailable: boolean;
  greenerySource: string;
  steps: { instruction: string; distanceM: number }[];
  routeFeatures: {
    coordinateCount: number;
    curveDensity: number;
    estimatedElevationVariation: number;
    ruralSegmentRatio: number;
    curveCount: number;
    avgBearingChange: number;
    approximateLengthKm: number;
    stepCount: number;
  };
}

export interface ScenicRouteScored {
  routeIndex: number;
  polyline: [number, number][]; // [lat, lon] for Leaflet
  distanceKm: number;
  durationMins: number;
  scenicScore: number;
  detourPercent: number;
  curveCount: number;
  curveDensity: number;
  reasons: string[];
  breakdown: ScenicBreakdownItem[];
  envDataAvailable: boolean;
  greenerySource: string;
  steps: { instruction: string; distanceM: number }[];
}

export interface ScenicComparisonResult {
  destinationName: string;
  fastestRoute: ScenicRouteScored;
  scenicRoute: ScenicRouteScored | null;
  scoringEngineVersion: string;
}

function mapBackendRoute(r: BackendScenicRoute): ScenicRouteScored {
  return {
    routeIndex: r.routeIndex,
    polyline: (r.polyline || []).map((pt) => [pt.latitude, pt.longitude]),
    distanceKm: r.distanceKm,
    durationMins: r.durationMins,
    scenicScore: r.scenicScore,
    detourPercent: r.detourPercent,
    curveCount: r.routeFeatures?.curveCount ?? 0,
    curveDensity: r.routeFeatures?.curveDensity ?? 0,
    reasons: r.scenicReasons || [],
    breakdown: r.breakdown || [],
    envDataAvailable: Boolean(r.envDataAvailable),
    greenerySource: r.greenerySource || '',
    steps: r.steps || [],
  };
}

export const scenicService = {
  async compareRoutes(
    originLat: number,
    originLon: number,
    destLat: number,
    destLon: number,
    destinationName = 'Destination'
  ): Promise<ScenicComparisonResult> {
    const { data } = await apiClient.post<
      ApiResponse<{
        destinationName: string;
        fastestRoute: BackendScenicRoute;
        scenicRoute: BackendScenicRoute | null;
        scoringEngineVersion: string;
      }>
    >(
      '/api/routes/scenic-compare',
      { originLat, originLon, destLat, destLon, destinationName },
      { timeout: 15000 }
    );
    const unwrapped = unwrapApiResponse(data, 'Failed to analyze scenic routes');
    return {
      destinationName: unwrapped.destinationName,
      fastestRoute: mapBackendRoute(unwrapped.fastestRoute),
      scenicRoute: unwrapped.scenicRoute ? mapBackendRoute(unwrapped.scenicRoute) : null,
      scoringEngineVersion: unwrapped.scoringEngineVersion,
    };
  },
};
