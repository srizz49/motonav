import http from 'k6/http';
import { check, sleep } from 'k6';

const API_BASE = __ENV.API_BASE_URL || 'http://localhost:3000/motonav_api';
const WEB_BASE = __ENV.WEB_BASE_URL || 'http://localhost:5173';
const SCENARIO = __ENV.PERF_SCENARIO || 'load';

const scenarios = {
  load: {
    stages: [
      { duration: '15s', target: 5 },
      { duration: '30s', target: 10 },
      { duration: '15s', target: 0 },
    ],
  },
  stress: {
    stages: [
      { duration: '15s', target: 10 },
      { duration: '30s', target: 25 },
      { duration: '15s', target: 0 },
    ],
  },
  spike: {
    stages: [
      { duration: '10s', target: 5 },
      { duration: '10s', target: 35 },
      { duration: '10s', target: 5 },
      { duration: '10s', target: 0 },
    ],
  },
  endurance: {
    stages: [
      { duration: '30s', target: 8 },
      { duration: '120s', target: 8 },
      { duration: '15s', target: 0 },
    ],
  },
};

export const options = {
  stages: (scenarios[SCENARIO] || scenarios.load).stages,
  thresholds: {
    http_req_failed: ['rate<0.05'],
    http_req_duration: ['p(95)<1500'],
  },
};

export default function () {
  const webRes = http.get(`${WEB_BASE}/`);
  check(webRes, { 'web status 200': (r) => r.status === 200 });

  const fuelRes = http.get(`${API_BASE}/api/fuel/stations.php`);
  check(fuelRes, { 'fuel api 200': (r) => r.status === 200 });

  const copilotRes = http.post(
    `${API_BASE}/api/copilot/chat`,
    JSON.stringify({ prompt: 'How much fuel for 150 km?', mileageKmpl: 35, petrolPrice: 104.5 }),
    { headers: { 'Content-Type': 'application/json' } }
  );
  check(copilotRes, { 'copilot api 200': (r) => r.status === 200 });

  sleep(1);
}
