import fs from 'node:fs';
import path from 'node:path';

export function ensureDir(dirPath) {
  fs.mkdirSync(dirPath, { recursive: true });
}

function escapeXml(str = '') {
  return String(str)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&apos;');
}

function escapeHtml(str = '') {
  return String(str)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;');
}

export function writeStructuredReports({
  outDir,
  suiteName,
  results,
  durationMs,
  metadata = {},
}) {
  ensureDir(outDir);

  const total = results.length;
  const passed = results.filter((r) => r.status === 'PASS').length;
  const failed = results.filter((r) => r.status === 'FAIL').length;
  const blocked = results.filter((r) => r.status === 'BLOCKED').length;
  const skipped = results.filter((r) => r.status === 'SKIPPED').length;
  const executed = passed + failed;
  const passRate = executed > 0 ? Number(((passed / executed) * 100).toFixed(2)) : 0;

  const summary = {
    suiteName,
    generatedAt: new Date().toISOString(),
    durationMs,
    total,
    executed,
    passed,
    failed,
    blocked,
    notExecuted: skipped,
    passPercentage: passRate,
    metadata,
    results,
  };

  // 1. JSON Report
  fs.writeFileSync(path.join(outDir, 'report.json'), JSON.stringify(summary, null, 2));

  // 2. CSV Report
  const csvHeader = 'ID,Name,Type,Status,DurationMs,Details\n';
  const csvRows = results
    .map(
      (r) =>
        `"${String(r.id).replace(/"/g, '""')}","${String(r.name).replace(/"/g, '""')}","${r.mode || 'Automated'}","${r.status}",${r.durationMs || 0},"${String(r.details || '').replace(/"/g, '""')}"`
    )
    .join('\n');
  fs.writeFileSync(path.join(outDir, 'report.csv'), csvHeader + csvRows);

  // 3. JUnit XML Report
  const junitCases = results
    .map((r) => {
      const sec = ((r.durationMs || 0) / 1000).toFixed(3);
      if (r.status === 'FAIL') {
        return `  <testcase classname="${escapeXml(suiteName)}" name="${escapeXml(`${r.id} - ${r.name}`)}" time="${sec}">\n    <failure message="${escapeXml(r.details || 'Failed')}"/>\n  </testcase>`;
      }
      if (r.status === 'SKIPPED' || r.status === 'BLOCKED') {
        return `  <testcase classname="${escapeXml(suiteName)}" name="${escapeXml(`${r.id} - ${r.name}`)}" time="${sec}">\n    <skipped message="${escapeXml(r.details || r.status)}"/>\n  </testcase>`;
      }
      return `  <testcase classname="${escapeXml(suiteName)}" name="${escapeXml(`${r.id} - ${r.name}`)}" time="${sec}"/>`;
    })
    .join('\n');

  const junitXml = `<?xml version="1.0" encoding="UTF-8"?>\n<testsuite name="${escapeXml(suiteName)}" tests="${total}" failures="${failed}" skipped="${skipped + blocked}" time="${(durationMs / 1000).toFixed(3)}">\n${junitCases}\n</testsuite>\n`;
  fs.writeFileSync(path.join(outDir, 'junit.xml'), junitXml);

  // 4. HTML Report
  const rowsHtml = results
    .map(
      (r) => `<tr>
        <td>${escapeHtml(r.id)}</td>
        <td>${escapeHtml(r.name)}</td>
        <td>${escapeHtml(r.mode || 'Automated')}</td>
        <td><span class="badge ${r.status.toLowerCase()}">${escapeHtml(r.status)}</span></td>
        <td>${r.durationMs || 0} ms</td>
        <td>${escapeHtml(r.details || '')}</td>
      </tr>`
    )
    .join('\n');

  const html = `<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8"/>
<title>${escapeHtml(suiteName)} - Test Report</title>
<style>
  body { font-family: system-ui, sans-serif; background: #121316; color: #f3f4f6; margin: 24px; }
  .cards { display: flex; gap: 12px; flex-wrap: wrap; margin-bottom: 20px; }
  .card { background: #1b1d22; border: 1px solid #2e323c; border-radius: 10px; padding: 14px 18px; min-width: 120px; }
  .card h3 { margin: 0; font-size: 12px; color: #9ca3af; text-transform: uppercase; }
  .card p { margin: 6px 0 0; font-size: 22px; font-weight: 700; }
  table { width: 100%; border-collapse: collapse; background: #1b1d22; border-radius: 10px; overflow: hidden; }
  th, td { padding: 10px 12px; border-bottom: 1px solid #2e323c; text-align: left; font-size: 13px; }
  th { background: #252830; color: #d1d5db; }
  .badge { padding: 3px 8px; border-radius: 999px; font-weight: 700; font-size: 11px; }
  .pass { background: rgba(16,185,129,0.2); color: #34d399; }
  .fail { background: rgba(239,68,68,0.2); color: #f87171; }
  .blocked, .skipped { background: rgba(245,158,11,0.2); color: #fbbf24; }
</style>
</head>
<body>
  <h1>${escapeHtml(suiteName)}</h1>
  <p>Generated: ${escapeHtml(summary.generatedAt)} | Duration: ${(durationMs / 1000).toFixed(2)}s</p>
  <div class="cards">
    <div class="card"><h3>Total</h3><p>${total}</p></div>
    <div class="card"><h3>Executed</h3><p>${executed}</p></div>
    <div class="card"><h3>Passed</h3><p>${passed}</p></div>
    <div class="card"><h3>Failed</h3><p>${failed}</p></div>
    <div class="card"><h3>Blocked</h3><p>${blocked}</p></div>
    <div class="card"><h3>Pass %</h3><p>${passRate}%</p></div>
  </div>
  <table>
    <thead><tr><th>ID</th><th>Test Case</th><th>Mode</th><th>Status</th><th>Duration</th><th>Details</th></tr></thead>
    <tbody>${rowsHtml}</tbody>
  </table>
</body>
</html>`;
  fs.writeFileSync(path.join(outDir, 'report.html'), html);

  return summary;
}
