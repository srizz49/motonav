import path from 'node:path';
import { fileURLToPath } from 'node:url';
import ExcelJS from 'exceljs';
import {
  buildMobileCases,
  buildWebsiteCases,
  buildSecurityCases,
  buildPerformanceCases,
} from './catalog-builder.mjs';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const outPath = path.resolve(__dirname, 'Complete_Software_Testing_Suite.xlsx');

const HEADERS = [
  'Test Case ID',
  'Platform',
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
  'Automation Status',
  'Evidence Reference',
  'Remarks',
];

const COL_WIDTHS = [14, 24, 24, 18, 38, 30, 42, 24, 42, 24, 18, 13, 13, 24, 24, 26];

function populateTestSheet(workbook, sheetName, cases, tabColor) {
  const ws = workbook.addWorksheet(sheetName, {
    views: [{ state: 'frozen', ySplit: 1 }],
    properties: { tabColor: { argb: tabColor } },
  });

  ws.columns = HEADERS.map((h, i) => ({
    header: h,
    key: `c${i}`,
    width: COL_WIDTHS[i],
  }));

  const headerRow = ws.getRow(1);
  headerRow.height = 28;
  headerRow.eachCell((cell) => {
    cell.font = { bold: true, color: { argb: 'FFF3F4F6' }, size: 11 };
    cell.fill = { type: 'pattern', pattern: 'solid', fgColor: { argb: 'FF1B1D22' } };
    cell.alignment = { vertical: 'middle', horizontal: 'center', wrapText: true };
    cell.border = {
      top: { style: 'thin', color: { argb: 'FF374151' } },
      bottom: { style: 'medium', color: { argb: 'FF9CA3AF' } },
      left: { style: 'thin', color: { argb: 'FF374151' } },
      right: { style: 'thin', color: { argb: 'FF374151' } },
    };
  });

  cases.forEach((tc, idx) => {
    const row = ws.addRow([
      tc.id,
      tc.platform,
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
      tc.automationStatus,
      tc.evidenceRef,
      tc.remarks,
    ]);
    row.height = 36;
    const zebra = idx % 2 === 1 ? 'FFF9FAFB' : 'FFFFFFFF';
    row.eachCell((cell, colNum) => {
      cell.fill = { type: 'pattern', pattern: 'solid', fgColor: { argb: zebra } };
      cell.alignment = {
        vertical: 'top',
        horizontal: colNum === 1 || colNum === 11 || colNum === 12 || colNum === 13 ? 'center' : 'left',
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

  const lastRow = cases.length + 1;
  ws.autoFilter = `A1:P${lastRow}`;

  // Dropdown Data Validations
  for (let r = 2; r <= lastRow; r++) {
    ws.getCell(`K${r}`).dataValidation = {
      type: 'list',
      allowBlank: false,
      formulae: ['"Not Executed,Passed,Failed,Blocked,Skipped"'],
    };
    ws.getCell(`L${r}`).dataValidation = {
      type: 'list',
      allowBlank: false,
      formulae: ['"Critical,High,Medium,Low"'],
    };
    ws.getCell(`M${r}`).dataValidation = {
      type: 'list',
      allowBlank: false,
      formulae: ['"Critical,High,Medium,Low"'],
    };
  }

  // Conditional Formatting for Execution Status (Column K)
  ws.addConditionalFormatting({
    ref: `K2:K${lastRow}`,
    rules: [
      {
        type: 'containsText',
        operator: 'containsText',
        text: 'Passed',
        style: { fill: { type: 'pattern', pattern: 'solid', bgColor: { argb: 'FFD1FAE5' } }, font: { color: { argb: 'FF065F46' }, bold: true } },
      },
      {
        type: 'containsText',
        operator: 'containsText',
        text: 'Failed',
        style: { fill: { type: 'pattern', pattern: 'solid', bgColor: { argb: 'FFFEE2E2' } }, font: { color: { argb: 'FF991B1B' }, bold: true } },
      },
      {
        type: 'containsText',
        operator: 'containsText',
        text: 'Blocked',
        style: { fill: { type: 'pattern', pattern: 'solid', bgColor: { argb: 'FFFEF3C7' } }, font: { color: { argb: 'FF92400E' }, bold: true } },
      },
      {
        type: 'containsText',
        operator: 'containsText',
        text: 'Not Executed',
        style: { fill: { type: 'pattern', pattern: 'solid', bgColor: { argb: 'FFE5E7EB' } }, font: { color: { argb: 'FF374151' } } },
      },
    ],
  });
}

function buildSummaryDashboard(workbook) {
  const ws = workbook.addWorksheet('Summary Dashboard', {
    properties: { tabColor: { argb: 'FF10B981' } },
  });

  ws.columns = [
    { width: 34 },
    { width: 16 },
    { width: 16 },
    { width: 14 },
    { width: 14 },
    { width: 14 },
    { width: 18 },
    { width: 18 },
    { width: 22 },
  ];

  ws.mergeCells('A1:I1');
  const titleCell = ws.getCell('A1');
  titleCell.value = 'MOTO NAV — COMPLETE SOFTWARE TESTING SUITE DASHBOARD';
  titleCell.font = { bold: true, size: 15, color: { argb: 'FFF3F4F6' } };
  titleCell.fill = { type: 'pattern', pattern: 'solid', fgColor: { argb: 'FF121316' } };
  titleCell.alignment = { horizontal: 'center', vertical: 'middle' };
  ws.getRow(1).height = 34;

  const headers = [
    'Testing Category',
    'Total Cases',
    'Executed',
    'Passed',
    'Failed',
    'Blocked',
    'Not Executed',
    'Pass % (Executed)',
    'Execution Progress %',
  ];
  const hRow = ws.getRow(3);
  hRow.values = headers;
  hRow.height = 26;
  hRow.eachCell((cell) => {
    cell.font = { bold: true, color: { argb: 'FFF3F4F6' } };
    cell.fill = { type: 'pattern', pattern: 'solid', fgColor: { argb: 'FF252830' } };
    cell.alignment = { horizontal: 'center', vertical: 'middle', wrapText: true };
  });

  const sheets = [
    'Mobile Application Testing',
    'Website Testing',
    'Security Testing',
    'Load and Performance Testing',
  ];

  sheets.forEach((sName, idx) => {
    const r = 4 + idx;
    const row = ws.getRow(r);
    row.getCell(1).value = sName;
    row.getCell(2).value = { formula: `COUNTA('${sName}'!A2:A301)` };
    row.getCell(3).value = { formula: `D${r}+E${r}` };
    row.getCell(4).value = { formula: `COUNTIF('${sName}'!K2:K301,"Passed")` };
    row.getCell(5).value = { formula: `COUNTIF('${sName}'!K2:K301,"Failed")` };
    row.getCell(6).value = { formula: `COUNTIF('${sName}'!K2:K301,"Blocked")` };
    row.getCell(7).value = { formula: `COUNTIF('${sName}'!K2:K301,"Not Executed")` };
    row.getCell(8).value = { formula: `IF(C${r}>0, D${r}/C${r}, 0)` };
    row.getCell(9).value = { formula: `IF(B${r}>0, (C${r}+F${r})/B${r}, 0)` };

    row.getCell(8).numFmt = '0.0%';
    row.getCell(9).numFmt = '0.0%';
    row.eachCell((c, col) => {
      c.alignment = { horizontal: col === 1 ? 'left' : 'center', vertical: 'middle' };
      c.border = {
        top: { style: 'thin', color: { argb: 'FFD1D5DB' } },
        bottom: { style: 'thin', color: { argb: 'FFD1D5DB' } },
        left: { style: 'thin', color: { argb: 'FFD1D5DB' } },
        right: { style: 'thin', color: { argb: 'FFD1D5DB' } },
      };
    });
  });

  // Total Row (Row 8)
  const tRow = ws.getRow(8);
  tRow.getCell(1).value = 'TOTAL SUITE';
  tRow.getCell(2).value = { formula: 'SUM(B4:B7)' };
  tRow.getCell(3).value = { formula: 'SUM(C4:C7)' };
  tRow.getCell(4).value = { formula: 'SUM(D4:D7)' };
  tRow.getCell(5).value = { formula: 'SUM(E4:E7)' };
  tRow.getCell(6).value = { formula: 'SUM(F4:F7)' };
  tRow.getCell(7).value = { formula: 'SUM(G4:G7)' };
  tRow.getCell(8).value = { formula: 'IF(C8>0, D8/C8, 0)' };
  tRow.getCell(9).value = { formula: 'IF(B8>0, (C8+F8)/B8, 0)' };
  tRow.getCell(8).numFmt = '0.0%';
  tRow.getCell(9).numFmt = '0.0%';
  tRow.eachCell((c, col) => {
    c.font = { bold: true };
    c.fill = { type: 'pattern', pattern: 'solid', fgColor: { argb: 'FFE5E7EB' } };
    c.alignment = { horizontal: col === 1 ? 'left' : 'center', vertical: 'middle' };
  });

  // Priority Breakdown Table (Rows 11-16)
  ws.getCell('A11').value = 'Priority Breakdown (All 1,200 Cases)';
  ws.getCell('A11').font = { bold: true, size: 12 };
  const pHeaders = ['Priority', 'Mobile', 'Website', 'Security', 'Performance', 'Total'];
  const pHeadRow = ws.getRow(12);
  pHeadRow.values = pHeaders;
  pHeadRow.eachCell((c) => {
    c.font = { bold: true, color: { argb: 'FFF3F4F6' } };
    c.fill = { type: 'pattern', pattern: 'solid', fgColor: { argb: 'FF252830' } };
    c.alignment = { horizontal: 'center' };
  });
  ['Critical', 'High', 'Medium', 'Low'].forEach((prio, idx) => {
    const r = 13 + idx;
    const row = ws.getRow(r);
    row.getCell(1).value = prio;
    sheets.forEach((sName, sIdx) => {
      row.getCell(2 + sIdx).value = { formula: `COUNTIF('${sName}'!L2:L301,"${prio}")` };
    });
    row.getCell(6).value = { formula: `SUM(B${r}:E${r})` };
  });
}

async function main() {
  const mobile = buildMobileCases();
  const website = buildWebsiteCases();
  const security = buildSecurityCases();
  const perf = buildPerformanceCases();

  const workbook = new ExcelJS.Workbook();
  workbook.creator = 'MotoNav QA Automation Framework';
  workbook.created = new Date();

  populateTestSheet(workbook, 'Mobile Application Testing', mobile, 'FF3B82F6');
  populateTestSheet(workbook, 'Website Testing', website, 'FF8B5CF6');
  populateTestSheet(workbook, 'Security Testing', security, 'FFEF4444');
  populateTestSheet(workbook, 'Load and Performance Testing', perf, 'FFF59E0B');
  buildSummaryDashboard(workbook);

  await workbook.xlsx.writeFile(outPath);
  console.log(`Generated ${outPath} with ${mobile.length + website.length + security.length + perf.length} total test cases.`);
}

main();
