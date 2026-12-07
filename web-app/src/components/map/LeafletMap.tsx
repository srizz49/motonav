import React, { useEffect, useRef } from 'react';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';

interface LeafletMapProps {
  center: [number, number] | null;
  destination?: [number, number] | null;
  primaryPolyline?: [number, number][];
  secondaryPolyline?: [number, number][];
  className?: string;
}

export const LeafletMap: React.FC<LeafletMapProps> = ({
  center,
  destination,
  primaryPolyline = [],
  secondaryPolyline = [],
  className = 'h-[440px] w-full rounded-2xl overflow-hidden border border-[#1E3250]',
}) => {
  const containerRef = useRef<HTMLDivElement | null>(null);
  const mapRef = useRef<L.Map | null>(null);
  const layerGroupRef = useRef<L.LayerGroup | null>(null);

  useEffect(() => {
    if (!containerRef.current || mapRef.current) return;

    const initialCenter: [number, number] = center || [20.5937, 78.9629];
    const map = L.map(containerRef.current, {
      center: initialCenter,
      zoom: center ? 13 : 5,
    });

    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      attribution: '&copy; OpenStreetMap contributors',
      maxZoom: 19,
    }).addTo(map);

    const group = L.layerGroup().addTo(map);
    mapRef.current = map;
    layerGroupRef.current = group;

    return () => {
      map.remove();
      mapRef.current = null;
      layerGroupRef.current = null;
    };
  }, []);

  useEffect(() => {
    const map = mapRef.current;
    const group = layerGroupRef.current;
    if (!map || !group) return;

    group.clearLayers();
    const boundsPoints: [number, number][] = [];

    if (secondaryPolyline.length > 1) {
      L.polyline(secondaryPolyline, {
        color: '#64748B',
        weight: 4,
        opacity: 0.7,
        dashArray: '8, 8',
      }).addTo(group);
      boundsPoints.push(...secondaryPolyline);
    }

    if (primaryPolyline.length > 1) {
      L.polyline(primaryPolyline, {
        color: '#3B82F6',
        weight: 5,
        opacity: 0.95,
      }).addTo(group);
      boundsPoints.push(...primaryPolyline);
    }

    if (center) {
      L.circleMarker(center, {
        radius: 8,
        color: '#ffffff',
        weight: 2,
        fillColor: '#10B981',
        fillOpacity: 1,
      })
        .bindPopup('Your Current GPS Location')
        .addTo(group);
      boundsPoints.push(center);
    }

    if (destination) {
      L.circleMarker(destination, {
        radius: 9,
        color: '#ffffff',
        weight: 2,
        fillColor: '#EF4444',
        fillOpacity: 1,
      })
        .bindPopup('Destination')
        .addTo(group);
      boundsPoints.push(destination);
    }

    if (boundsPoints.length > 1) {
      map.fitBounds(L.latLngBounds(boundsPoints), { padding: [36, 36] });
    } else if (center) {
      map.setView(center, 14);
    }
  }, [center, destination, primaryPolyline, secondaryPolyline]);

  return <div ref={containerRef} className={className} />;
};
