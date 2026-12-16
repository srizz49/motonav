import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { writeStructuredReports } from '../../test-data/report-utils.mjs';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const reportsDir = path.resolve(__dirname, '../reports');
const API_BASE = process.env.API_BASE_URL || 'http://localhost:3000/motonav_api';
const MAX_VUS = Math.min(15, Math.max(1, Number(process.env.PERF_MAX_VUS || 10)));

function percentile(sorted, p) {
  if (sorted.length === 0) return 0;
  const idx = Math.min(sorted.length - 1, Math.floor((p / 100) * sorted.length));
  return Math.round(sorted[idx]);
}

async function runStage(name, url, options, vus, iterationsPerVu) {
  const latencies = [];
  let errors = 0;
  const tStart = Date.now();

  await Promise.all(
    Array.from({ length: vus }, async () => {
      for (let i = 0; i < iterationsPerVu; i++) {
        const t0 = Date.now();
        try {
          const ctrl = new AbortController();
          const timer = setTimeout(() => ctrl.abort(), 5000);
          const res = await fetch(url, { ...options, signal: ctrl.signal });
          clearTimeout(timer);
          await res.text();
          if (!res.ok) errors++;
          latencies.push(Date.now() - t0);
        } catch {
          errors++;
          latencies.push(Date.now() - t0);
        }
      }
    })
  );

  latencies.sort((a, b) => a - b);
  const totalReq = vus * iterationsPerVu;
  const durationMs = Math.max(1, Date.now() - tStart);
  const rps = Number(((totalReq / durationMs) * 1000).toFixed(1));
  return {
    name,
    totalReq,
    errors,
    errorRatePct: Number(((errors / totalReq) * 100).toFixed(2)),
    p50: percentile(latencies, 50),
    p95: percentile(latencies, 95),
    p99: percentile(latencies, 99),
    rps,
    durationMs,
  };
}

async function main() {
  const start = Date.now();
  const results = [];

  // Check if local backend is reachable before starting controlled VU ramp
  let backendUp = false;
  try {
    const ctrl = new AbortController();
    const timer = setTimeout(() => ctrl.abort(), 2000);
    const probe = await fetch(`${API_BASE}/api/fuel/stations.php`, { signal: ctrl.signal });
    clearTimeout(timer);
    backendUp = probe.ok;
  } catch {
    backendUp = false;
  }

  if (!backendUp) {
    results.push({
      id: 'PERF-ENV',
      name: 'Controlled Load Test (Local Backend Availability)',
      mode: 'Automated (Controlled VU)',
      status: 'BLOCKED',
      durationMs: Date.now() - start,
      details: `Local backend is not running at ${API_BASE}. Start backend/server.js before running performance benchmarks.`,
    });
  } else {
    // Gradually ramp virtual users: 1 VU -> 5 VUs -> MAX_VUS (default 10)
    const stages = [
      { id: 'PERF-001', label: 'Fuel Stations API (1 VU Baseline)', url: `${API_BASE}/api/fuel/stations.php`, opts: {}, vus: 1, iters: 5, p95Budget: 800 },
      { id: 'PERF-002', label: 'Fuel Stations API (5 VUs Ramp)', url: `${API_BASE}/api/fuel/stations.php`, opts: {}, vus: 5, iters: 5, p95Budget: 1000 },
      {
        id: 'PERF-003',
        label: `Custom AI Copilot Math (${MAX_VUS} VUs Load)`,
        url: `${API_BASE}/api/copilot/chat`,
        opts: {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ prompt: 'How much fuel for 150 km?', mileageKmpl: 35, petrolPrice: 104.5 }),
        },
        vus: MAX_VUS,
        iters: 3,
        p95Budget: 1200,
      },
    ];

    for (const s of stages) {
      const m = await runStage(s.label, s.url, s.opts, s.vus, s.iters);
      const passed = m.errorRatePct === 0 && m.p95 <= s.p95Budget;
      results.push({
        id: s.id,
        name: s.label,
        mode: 'Automated (Controlled VU)',
        status: passed ? 'PASS' : 'FAIL',
        durationMs: m.durationMs,
        details: `reqs=${m.totalReq}, rps=${m.rps}, p50=${m.p50}ms, p95=${m.p95}ms, p99=${m.p99}ms, err=${m.errorRatePct}%`,
      });
    }
  }

  const summary = writeStructuredReports({
    outDir: reportsDir,
    suiteName: 'MotoNav Controlled Performance & Load Suite',
    results,
    durationMs: Date.now() - start,
  });

  console.log(`Performance suite complete: ${summary.passed}/${summary.executed} passed (${summary.blocked} blocked).`);
}

main();
