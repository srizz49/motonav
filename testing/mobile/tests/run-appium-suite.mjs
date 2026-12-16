import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { remote } from 'webdriverio';
import { appiumConfig } from '../config/appium.config.mjs';
import { MotoNavAppPage } from '../pages/MotoNavAppPage.mjs';
import { writeStructuredReports } from '../../test-data/report-utils.mjs';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const reportsDir = path.resolve(__dirname, '../reports');

async function main() {
  const start = Date.now();
  const results = [];
  let driver = null;

  try {
    driver = await remote({
      hostname: appiumConfig.hostname,
      port: appiumConfig.port,
      path: appiumConfig.path,
      capabilities: appiumConfig.capabilities,
      connectionRetryCount: 0,
      logLevel: 'error',
    });

    const app = new MotoNavAppPage(driver);

    const runStep = async (id, name, fn) => {
      const t0 = Date.now();
      try {
        await fn();
        results.push({ id, name, mode: 'Automated (Appium)', status: 'PASS', durationMs: Date.now() - t0, details: 'OK' });
      } catch (err) {
        const shotPath = path.join(reportsDir, `${id}_failure.png`);
        await driver.saveScreenshot(shotPath).catch(() => {});
        results.push({ id, name, mode: 'Automated (Appium)', status: 'FAIL', durationMs: Date.now() - t0, details: err.message });
      }
    };

    await runStep('MOB-001', 'Launch MotoNav MainActivity', async () => {
      const pkg = await driver.getCurrentPackage();
      if (pkg !== appiumConfig.capabilities['appium:appPackage']) {
        throw new Error(`Expected ${appiumConfig.capabilities['appium:appPackage']}, got ${pkg}`);
      }
    });

    await runStep('MOB-042', 'Enter Cockpit / Home Dashboard', async () => {
      await app.enterCockpitFromWelcome();
      const searchEl = await app.findByText('Search for destination');
      await searchEl.waitForDisplayed({ timeout: 10000 });
    });

    await runStep('MOB-071', 'Navigate Bottom Tab: Map', async () => {
      await app.openBottomTab('Map');
    });

    await runStep('MOB-072', 'Navigate Bottom Tab: Routes', async () => {
      await app.openBottomTab('Routes');
    });

    await runStep('MOB-073', 'Navigate Bottom Tab: Settings', async () => {
      await app.openBottomTab('Settings');
    });
  } catch (err) {
    results.push({
      id: 'MOB-ENV',
      name: 'Appium Server / Android Emulator Connection',
      mode: 'Automated (Appium)',
      status: 'BLOCKED',
      durationMs: Date.now() - start,
      details: `Appium server not reachable at ${appiumConfig.hostname}:${appiumConfig.port} (${err.message})`,
    });
  } finally {
    if (driver) {
      await driver.deleteSession().catch(() => {});
    }
  }

  const summary = writeStructuredReports({
    outDir: reportsDir,
    suiteName: 'MotoNav Mobile Appium E2E Suite',
    results,
    durationMs: Date.now() - start,
  });

  console.log(`Mobile Appium suite complete: ${summary.passed}/${summary.executed} passed (${summary.blocked} blocked).`);
  if (summary.failed > 0) process.exitCode = 1;
}

main();
