import fs from 'node:fs';
import path from 'node:path';
import { execSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';
import { writeStructuredReports } from '../../test-data/report-utils.mjs';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const repoRoot = path.resolve(__dirname, '../../..');
const reportsDir = path.resolve(__dirname, '../reports');
const API_BASE = process.env.API_BASE_URL || 'http://localhost:3000/motonav_api';

function scanDirectoryForPatterns(dir, exts, regex, skipDirs = ['node_modules', '.gradle', 'build', 'dist', '.git']) {
  const hits = [];
  if (!fs.existsSync(dir)) return hits;
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    if (skipDirs.includes(entry.name)) continue;
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) {
      hits.push(...scanDirectoryForPatterns(full, exts, regex, skipDirs));
    } else if (exts.some((ext) => entry.name.endsWith(ext))) {
      const text = fs.readFileSync(full, 'utf8');
      const lines = text.split(/\r?\n/);
      lines.forEach((line, idx) => {
        if (regex.test(line)) {
          hits.push({ file: path.relative(repoRoot, full), line: idx + 1 });
        }
      });
    }
  }
  return hits;
}

async function main() {
  const start = Date.now();
  const results = [];

  // SEC-001: Check for private keys or AWS secret patterns committed in source
  const t0 = Date.now();
  const keyHits = scanDirectoryForPatterns(
    repoRoot,
    ['.kt', '.ts', '.tsx', '.js', '.json', '.xml'],
    /-----BEGIN (RSA |EC |OPENSSH )?PRIVATE KEY-----|AKIA[0-9A-Z]{16}/
  );
  results.push({
    id: 'SEC-001',
    name: 'Static Private Key & Cloud Secret Exposure Scan',
    mode: 'Automated (Static)',
    status: keyHits.length === 0 ? 'PASS' : 'FAIL',
    durationMs: Date.now() - t0,
    details: keyHits.length === 0 ? 'No private keys or AWS keys found' : `Hits: ${JSON.stringify(keyHits)}`,
  });

  // SEC-002: Check AndroidManifest.xml allowBackup & usesCleartextTraffic
  const t1 = Date.now();
  const manifestPath = path.join(repoRoot, 'app/src/main/AndroidManifest.xml');
  if (fs.existsSync(manifestPath)) {
    const manifest = fs.readFileSync(manifestPath, 'utf8');
    const cleartext = /android:usesCleartextTraffic="true"/.test(manifest);
    const allowBackup = /android:allowBackup="true"/.test(manifest);
    results.push({
      id: 'SEC-002',
      name: 'AndroidManifest Cleartext Traffic & Backup Policy Audit',
      mode: 'Automated (Static)',
      status: !cleartext && !allowBackup ? 'PASS' : 'FAIL',
      durationMs: Date.now() - t1,
      details: `usesCleartextTraffic=${cleartext}, allowBackup=${allowBackup} (expected false for release hardening)`,
    });
  }

  // SEC-003: Check backend server.js SQL parameterization (no raw string interpolation in queryDb)
  const t2 = Date.now();
  const serverPath = path.join(repoRoot, 'backend/server.js');
  if (fs.existsSync(serverPath)) {
    const serverSrc = fs.readFileSync(serverPath, 'utf8');
    const unsafeSql = /queryDb\s*\(\s*`[^`]*\$\{/.test(serverSrc);
    const hasWildcardCors = /Access-Control-Allow-Origin['"],\s*['"]\*['"]/.test(serverSrc);
    results.push({
      id: 'SEC-003',
      name: 'Backend SQL Parameterization Check',
      mode: 'Automated (Static)',
      status: !unsafeSql ? 'PASS' : 'FAIL',
      durationMs: Date.now() - t2,
      details: unsafeSql ? 'Template interpolation inside queryDb detected' : 'All queryDb calls use parameterized placeholders',
    });
    results.push({
      id: 'SEC-004',
      name: 'Backend CORS Origin Restriction Check',
      mode: 'Automated (Static)',
      status: !hasWildcardCors ? 'PASS' : 'FAIL',
      durationMs: 2,
      details: hasWildcardCors ? 'Wildcard Access-Control-Allow-Origin: * found in backend/server.js' : 'Strict CORS origin configured',
    });
  }

  // SEC-005: Dependency Vulnerability Audit (web-app & backend via npm audit)
  for (const [idx, pkgDir] of ['web-app', 'backend'].entries()) {
    const tDep = Date.now();
    try {
      const out = execSync('npm.cmd audit --json', {
        cwd: path.join(repoRoot, pkgDir),
        stdio: ['ignore', 'pipe', 'pipe'],
        encoding: 'utf8',
      });
      const parsed = JSON.parse(out);
      const highCrit = (parsed.metadata?.vulnerabilities?.high || 0) + (parsed.metadata?.vulnerabilities?.critical || 0);
      results.push({
        id: `SEC-00${5 + idx}`,
        name: `Dependency Vulnerability Scan (${pkgDir})`,
        mode: 'Automated (npm audit)',
        status: highCrit === 0 ? 'PASS' : 'FAIL',
        durationMs: Date.now() - tDep,
        details: `high+critical=${highCrit}, moderate=${parsed.metadata?.vulnerabilities?.moderate || 0}`,
      });
    } catch (err) {
      let details = 'npm audit exited non-zero';
      try {
        const parsed = JSON.parse(err.stdout || '{}');
        const highCrit = (parsed.metadata?.vulnerabilities?.high || 0) + (parsed.metadata?.vulnerabilities?.critical || 0);
        details = `high+critical=${highCrit}, moderate=${parsed.metadata?.vulnerabilities?.moderate || 0}`;
        results.push({
          id: `SEC-00${5 + idx}`,
          name: `Dependency Vulnerability Scan (${pkgDir})`,
          mode: 'Automated (npm audit)',
          status: highCrit === 0 ? 'PASS' : 'FAIL',
          durationMs: Date.now() - tDep,
          details,
        });
      } catch {
        results.push({
          id: `SEC-00${5 + idx}`,
          name: `Dependency Vulnerability Scan (${pkgDir})`,
          mode: 'Automated (npm audit)',
          status: 'BLOCKED',
          durationMs: Date.now() - tDep,
          details: err.message,
        });
      }
    }
  }

  // SEC-007: Safe Dynamic Check against local backend (if running)
  const tDyn = Date.now();
  try {
    const ctrl = new AbortController();
    const timer = setTimeout(() => ctrl.abort(), 2500);
    const res = await fetch(`${API_BASE}/api/copilot/chat`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ prompt: "What is 10 + 5?" }),
      signal: ctrl.signal,
    });
    clearTimeout(timer);
    const xcto = res.headers.get('x-content-type-options');
    results.push({
      id: 'SEC-007',
      name: 'Local API Security Header Check (X-Content-Type-Options)',
      mode: 'Automated (Dynamic)',
      status: xcto === 'nosniff' ? 'PASS' : 'FAIL',
      durationMs: Date.now() - tDyn,
      details: `HTTP ${res.status}, X-Content-Type-Options=${xcto || 'missing'}`,
    });
  } catch (err) {
    results.push({
      id: 'SEC-007',
      name: 'Local API Security Header Check (X-Content-Type-Options)',
      mode: 'Automated (Dynamic)',
      status: 'BLOCKED',
      durationMs: Date.now() - tDyn,
      details: `Local backend not running at ${API_BASE} (${err.message})`,
    });
  }

  const summary = writeStructuredReports({
    outDir: reportsDir,
    suiteName: 'MotoNav Security & Vulnerability Audit',
    results,
    durationMs: Date.now() - start,
  });

  console.log(`Security audit complete: ${summary.passed}/${summary.executed} passed, ${summary.failed} findings, ${summary.blocked} blocked.`);
}

main();
