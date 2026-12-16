import path from 'node:path';
import { fileURLToPath } from 'node:url';
import ExcelJS from 'exceljs';
import {
  buildMobileCases,
  buildWebsiteCases,
  buildSecurityCases,
} from './catalog-builder.mjs';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const outPath = path.resolve(__dirname, 'MotoNav_QA_300_Test_Suite.xlsx');

const HEADERS = [
  'Test Case ID',
  'Testing Category',
  'Automation Tool',
  'Module',
  'Testing Type',
  'Test Scenario',
  'Preconditions',
  'Test Steps',
  'Test Data',
  'Expected Result',
  'Actual Result',
  'Execution Status',
  'Priority',
  'Severity',
  'Evidence Reference',
  'Remarks',
];

const COL_WIDTHS = [14, 18, 26, 24, 16, 38, 28, 40, 24, 40, 22, 16, 12, 12, 24, 24];

function buildApiPytestCases() {
  const endpoints = [
    'GET /api/fuel/stations.php',
    'GET /api/routes/index.php',
    'POST /api/routes/scenic-compare',
    'POST /api/copilot/chat',
    'POST /api/auth/login.php',
    'POST /api/auth/register.php',
    'GET /api/profile/get.php',
    'POST /api/profile/update.php',
    'GET /api/bikes/index.php',
    'POST /api/bikes/index.php',
    'DELETE /api/bikes/index.php',
    'GET /api/rides/index.php',
    'POST /api/rides/index.php',
    'GET /api/community/rides.php',
    'POST /api/emergency/contacts.php',
  ];
  const checks = [
    ['Positive Valid Request & Schema', 'Functional', 'Returns HTTP 200 with success=true and expected JSON schema'],
    ['Invalid / Missing Required Input', 'Negative', 'Returns HTTP 400 with descriptive error and success=false'],
    ['Ownership / User Scope Isolation', 'Authorization', 'Rejects or isolates cross-user data access'],
    ['SQL Injection Payload Resistance', 'Security', 'Parameterized query prevents SQL error or auth bypass'],
    ['Upstream Timeout / Outage Fallback', 'Resilience', 'Handles external OSRM/Overpass/MySQL outage without 500 crash'],
  ];

  const cases = [];
  let n = 1;
  for (const ep of endpoints) {
    for (const [label, tType, exp] of checks) {
      cases.push({
        id: `API-${String(n++).padStart(3, '0')}`,
        category: 'API (Pytest)',
        tool: 'Pytest',
        module: ep,
        testingType: tType,
        scenario: `${ep} — ${label}`,
        preconditions: 'Local MotoNav backend running on API_BASE_URL',
        steps: `1. Send ${label.toLowerCase()} request via pytest/requests\n2. Assert HTTP status and JSON body`,
        testData: `endpoint=${ep}`,
        expected: exp,
        actual: '',
        status: 'Not Executed',
        priority: tType === 'Security' || tType === 'Functional' ? 'Critical' : 'High',
        severity: tType === 'Security' ? 'High' : 'Medium',
        evidenceRef: '',
        remarks: '',
      });
    }
  }
  return cases.slice(0, 75);
}

function populateSheet(workbook, sheetName, rowsData, tabColor) {
  const ws = workbook.addWorksheet(sheetName, {
    views: [{ state: 'frozen', ySplit: 1 }],
    properties: { tabColor: { argb: tabColor } },
  });

  ws.columns = HEADERS.map((h, i) => ({ header: h, key: `c${i}`, width: COL_WIDTHS[i] }));
  const headerRow = ws.getRow(1);
  headerRow.height = 28;
  headerRow.eachCell((cell) => {
    cell.font = { bold: true, color: { argb: 'FFF3F4F6' }, size: 11 };
    cell.fill = { type: 'pattern', pattern: 'solid', fgColor: { argb: 'FF1B1D22' } };
    cell.alignment = { vertical: 'middle', horizontal: 'center', wrapText: true };
  });

  rowsData.forEach((tc, idx) => {
    const row = ws.addRow([
      tc.id,
      tc.category,
      tc.tool,
      tc.module,
      tc.testingType,
      tc.scenario,
      tc.preconditions,
      tc.steps,
      tc.testData,
      tc.expected,
      tc.actual,
      tc.status,
      tc.priority,
      tc.severity,
      tc.evidenceRef,
      tc.remarks,
    ]);
    row.height = 34;
    const zebra = idx % 2 === 1 ? 'FFF9FAFB' : 'FFFFFFFF';
    row.eachCell((cell, colNum) => {
      cell.fill = { type: 'pattern', pattern: 'solid', fgColor: { argb: zebra } };
      cell.alignment = {
        vertical: 'top',
        horizontal: colNum === 1 || colNum === 2 || colNum === 12 || colNum === 13 || colNum === 14 ? 'center' : 'left',
        wrapText: true,
      };
      cell.border = {
        top: { style: 'thin', color: { argb: 'FFE5E7EB' } },
        bottom: { style: 'thin', color: { argb: 'FFE5E7EB' } },
        left: { style: 'thin', color: { argb: 'FFE5E7EB' } },
        right: { style: 'thin', color: { argb: 'FFE5E7EB' } },
      };
    });
  });

  const lastRow = rowsData.length + 1;
  ws.autoFilter = `A1:P${lastRow}`;
  for (let r = 2; r <= lastRow; r++) {
    ws.getCell(`L${r}`).dataValidation = {
      type: 'list',
      allowBlank: false,
      formulae: ['"Not Executed,Passed,Failed,Blocked,Skipped"'],
    };
    ws.getCell(`M${r}`).dataValidation = {
      type: 'list',
      allowBlank: false,
      formulae: ['"Critical,High,Medium,Low"'],
    };
    ws.getCell(`N${r}`).dataValidation = {
      type: 'list',
      allowBlank: false,
      formulae: ['"Critical,High,Medium,Low"'],
    };
  }
}

function buildSummary(workbook) {
  const ws = workbook.addWorksheet('Summary Dashboard', {
    properties: { tabColor: { argb: 'FF10B981' } },
  });
  ws.columns = [
    { width: 28 }, { width: 16 }, { width: 14 }, { width: 14 },
    { width: 14 }, { width: 14 }, { width: 18 }, { width: 18 }, { width: 20 },
  ];
  ws.mergeCells('A1:I1');
  const t = ws.getCell('A1');
  t.value = 'MOTO NAV — 300-CASE QA, AUTOMATION & VULNERABILITY DASHBOARD';
  t.font = { bold: true, size: 14, color: { argb: 'FFF3F4F6' } };
  t.fill = { type: 'pattern', pattern: 'solid', fgColor: { argb: 'FF121316' } };
  t.alignment = { horizontal: 'center', vertical: 'middle' };
  ws.getRow(1).height = 32;

  const h = ws.getRow(3);
  h.values = ['Testing Category', 'Total Cases', 'Executed', 'Passed', 'Failed', 'Blocked', 'Not Executed', 'Pass %', 'Progress %'];
  h.eachCell((c) => {
    c.font = { bold: true, color: { argb: 'FFF3F4F6' } };
    c.fill = { type: 'pattern', pattern: 'solid', fgColor: { argb: 'FF252830' } };
    c.alignment = { horizontal: 'center', vertical: 'middle' };
  });

  const sheets = ['Appium', 'Selenium', 'Vulnerability', 'API (Pytest)'];
  sheets.forEach((s, idx) => {
    const r = 4 + idx;
    const row = ws.getRow(r);
    row.getCell(1).value = s;
    row.getCell(2).value = { formula: `COUNTA('${s}'!A2:A76)` };
    row.getCell(3).value = { formula: `D${r}+E${r}` };
    row.getCell(4).value = { formula: `COUNTIF('${s}'!L2:L76,"Passed")` };
    row.getCell(5).value = { formula: `COUNTIF('${s}'!L2:L76,"Failed")` };
    row.getCell(6).value = { formula: `COUNTIF('${s}'!L2:L76,"Blocked")` };
    row.getCell(7).value = { formula: `COUNTIF('${s}'!L2:L76,"Not Executed")` };
    row.getCell(8).value = { formula: `IF(C${r}>0, D${r}/C${r}, 0)` };
    row.getCell(9).value = { formula: `IF(B${r}>0, (C${r}+F${r})/B${r}, 0)` };
    row.getCell(8).numFmt = '0.0%';
    row.getCell(9).numFmt = '0.0%';
  });

  const tot = ws.getRow(8);
  tot.getCell(1).value = 'TOTAL SUITE';
  tot.getCell(2).value = { formula: 'SUM(B4:B7)' };
  tot.getCell(3).value = { formula: 'SUM(C4:C7)' };
  tot.getCell(4).value = { formula: 'SUM(D4:D7)' };
  tot.getCell(5).value = { formula: 'SUM(E4:E7)' };
  tot.getCell(6).value = { formula: 'SUM(F4:F7)' };
  tot.getCell(7).value = { formula: 'SUM(G4:G7)' };
  tot.getCell(8).value = { formula: 'IF(C8>0, D8/C8, 0)' };
  tot.getCell(9).value = { formula: 'IF(B8>0, (C8+F8)/B8, 0)' };
  tot.getCell(8).numFmt = '0.0%';
  tot.getCell(9).numFmt = '0.0%';
  tot.eachCell((c) => {
    c.font = { bold: true };
    c.fill = { type: 'pattern', pattern: 'solid', fgColor: { argb: 'FFE5E7EB' } };
  });
}

async function main() {
  const appium = buildMobileCases().slice(0, 75).map((c, i) => ({
    ...c,
    id: `APP-${String(i + 1).padStart(3, '0')}`,
    category: 'Appium',
    tool: 'Appium (UiAutomator2)',
  }));
  const selenium = buildWebsiteCases().slice(0, 75).map((c, i) => ({
    ...c,
    id: `SEL-${String(i + 1).padStart(3, '0')}`,
    category: 'Selenium',
    tool: 'Selenium WebDriver',
  }));
  const vulnerability = buildSecurityCases().slice(0, 75).map((c, i) => ({
    ...c,
    id: `VUL-${String(i + 1).padStart(3, '0')}`,
    category: 'Vulnerability',
    tool: 'CodeQL / OWASP ZAP / Trivy / Semgrep',
  }));
  const apiPytest = buildApiPytestCases();

  const wb = new ExcelJS.Workbook();
  populateSheet(wb, 'Appium', appium, 'FF3B82F6');
  populateSheet(wb, 'Selenium', selenium, 'FF8B5CF6');
  populateSheet(wb, 'Vulnerability', vulnerability, 'FFEF4444');
  populateSheet(wb, 'API (Pytest)', apiPytest, 'FF10B981');
  buildSummary(wb);

  await wb.xlsx.writeFile(outPath);
  console.log(`Generated ${outPath} with ${appium.length + selenium.length + vulnerability.length + apiPytest.length} unique test cases.`);
}

main();
