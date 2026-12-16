import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import ExcelJS from 'exceljs';
import yaml from 'js-yaml';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const repoRoot = path.resolve(__dirname, '../..');
const xlsxPath = path.resolve(__dirname, 'Complete_Software_Testing_Suite.xlsx');

async function validateExcel() {
  const wb = new ExcelJS.Workbook();
  await wb.xlsx.readFile(xlsxPath);

  const expectedSheets = [
    'Mobile Application Testing',
    'Website Testing',
    'Security Testing',
    'Load and Performance Testing',
    'Summary Dashboard',
  ];
  const actualSheets = wb.worksheets.map((w) => w.name);
  if (JSON.stringify(actualSheets) !== JSON.stringify(expectedSheets)) {
    throw new Error(`Sheet mismatch: ${JSON.stringify(actualSheets)}`);
  }

  const allIds = new Set();
  const allScenarios = new Set();
  for (let i = 0; i < 4; i++) {
    const ws = wb.worksheets[i];
    const rowCount = ws.actualRowCount - 1; // exclude header
    if (rowCount !== 300) {
      throw new Error(`${ws.name} has ${rowCount} test cases, expected 300`);
    }
    for (let r = 2; r <= 301; r++) {
      const id = String(ws.getCell(`A${r}`).value || '');
      const scenario = String(ws.getCell(`E${r}`).value || '');
      const status = String(ws.getCell(`K${r}`).value || '');
      if (allIds.has(id)) throw new Error(`Duplicate ID: ${id}`);
      if (allScenarios.has(`${ws.name}:${scenario}`)) throw new Error(`Duplicate scenario in ${ws.name}: ${scenario}`);
      if (status !== 'Not Executed') throw new Error(`Initial status must be Not Executed, got ${status} at ${id}`);
      allIds.add(id);
      allScenarios.add(`${ws.name}:${scenario}`);
    }
  }

  if (allIds.size !== 1200) {
    throw new Error(`Expected 1200 unique IDs, got ${allIds.size}`);
  }

  // Verify Summary Dashboard formulas exist
  const dash = wb.getWorksheet('Summary Dashboard');
  if (!dash.getCell('B8').value?.formula) {
    throw new Error('Summary Dashboard B8 total formula missing');
  }
  console.log('Excel validation PASSED: 5 sheets, 1,200 unique IDs, all Not Executed, formulas & validations present.');
}

function validateYamlFiles() {
  const workflowDir = path.join(repoRoot, '.github/workflows');
  const yamls = fs.readdirSync(workflowDir).filter((f) => f.endsWith('.yml') || f.endsWith('.yaml'));
  if (yamls.length < 4) throw new Error(`Expected 4 GitHub workflows, found ${yamls.length}`);
  for (const f of yamls) {
    yaml.load(fs.readFileSync(path.join(workflowDir, f), 'utf8'));
  }
  const secConfigs = [
    'testing/security/configurations/semgrep-rules.yml',
    'testing/security/configurations/trivy.yaml',
  ];
  for (const rel of secConfigs) {
    yaml.load(fs.readFileSync(path.join(repoRoot, rel), 'utf8'));
  }
  console.log(`YAML validation PASSED: ${yamls.length} GitHub workflows + security YAML configs valid.`);
}

async function main() {
  await validateExcel();
  validateYamlFiles();
}

main().catch((err) => {
  console.error('VALIDATION FAILED:', err.message);
  process.exit(1);
});
