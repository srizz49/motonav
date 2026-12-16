import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { Builder, By, until } from 'selenium-webdriver';
import chrome from 'selenium-webdriver/chrome.js';
import { writeStructuredReports } from '../../test-data/report-utils.mjs';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const reportsDir = path.resolve(__dirname, '../reports');
const WEB_BASE = process.env.WEB_BASE_URL || 'http://127.0.0.1:5173';

async function main() {
  const start = Date.now();
  const results = [];
  let driver = null;

  try {
    const options = new chrome.Options();
    if (process.env.HEADLESS !== 'false') {
      options.addArguments('--headless=new');
    }
    options.addArguments('--no-sandbox', '--disable-dev-shm-usage', '--window-size=1440,900');

    driver = await new Builder()
      .forBrowser('chrome')
      .setChromeOptions(options)
      .build();

    const runStep = async (id, name, fn) => {
      const t0 = Date.now();
      try {
        await fn();
        results.push({ id, name, mode: 'Automated (Selenium)', status: 'PASS', durationMs: Date.now() - t0, details: 'OK' });
      } catch (err) {
        results.push({ id, name, mode: 'Automated (Selenium)', status: 'FAIL', durationMs: Date.now() - t0, details: err.message });
      }
    };

    await runStep('SEL-001', 'Launch /login on Desktop (1440x900) & Verify Moto Nav Heading', async () => {
      await driver.manage().window().setRect({ width: 1440, height: 900 });
      await driver.get(`${WEB_BASE}/login`);
      const h1 = await driver.wait(until.elementLocated(By.css('h1')), 10000);
      const text = await h1.getText();
      if (!/moto\s*nav/i.test(text)) throw new Error(`Unexpected h1: ${text}`);
    });

    await runStep('SEL-002', 'Dark/Light Theme Toggle Switches data-theme Attribute', async () => {
      const before = await driver.executeScript('return document.documentElement.dataset.theme');
      const toggleBtn = await driver.findElement(By.css('button[aria-label*="Toggle dark or light mode" i]'));
      await toggleBtn.click();
      const after = await driver.executeScript('return document.documentElement.dataset.theme');
      if (before === after) throw new Error(`Theme did not toggle (remained ${before})`);
    });

    await runStep('SEL-003', 'Register Page Enforces Password Length & Uppercase Validation', async () => {
      await driver.get(`${WEB_BASE}/register`);
      const nameInput = await driver.wait(until.elementLocated(By.id('rider-name')), 10000);
      await nameInput.sendKeys('QA Rider');
      await driver.findElement(By.id('email-address')).sendKeys('qa.rider@motonav.local');
      await driver.findElement(By.id('password')).sendKeys('weakpass');
      await driver.findElement(By.css('button[type="submit"]')).click();
      const bodyText = await driver.findElement(By.tagName('body')).getText();
      if (!/8 characters|uppercase/i.test(bodyText)) {
        throw new Error('Password validation message not visible');
      }
    });

    await runStep('SEL-004', 'Protected Routes Redirect Unauthenticated Users to /login', async () => {
      for (const route of ['/garage', '/fuel', '/routes', '/copilot', '/settings']) {
        await driver.get(`${WEB_BASE}${route}`);
        await driver.wait(until.urlContains('/login'), 8000);
      }
    });

    await runStep('SEL-005', 'Responsive Mobile Viewport (390x844) Has No Horizontal Overflow', async () => {
      await driver.manage().window().setRect({ width: 390, height: 844 });
      await driver.get(`${WEB_BASE}/login`);
      await driver.wait(until.elementLocated(By.css('h1')), 8000);
      const overflow = await driver.executeScript(
        'return document.documentElement.scrollWidth > document.documentElement.clientWidth'
      );
      if (overflow) throw new Error('Horizontal overflow detected on 390x844 mobile viewport');
    });

    await runStep('SEL-006', 'Basic Semantic Accessibility & Zero SEVERE Console Errors', async () => {
      const hasLabels = await driver.executeScript(
        'return document.querySelectorAll("input").length === document.querySelectorAll("label").length'
      );
      if (!hasLabels) throw new Error('Input elements missing matching label elements');
      const logs = await driver.manage().logs().get('browser').catch(() => []);
      const severe = logs.filter((l) => l.level?.name === 'SEVERE' && !l.message?.includes('favicon'));
      if (severe.length > 0) {
        throw new Error(`SEVERE console errors: ${severe.map((s) => s.message).join(' | ')}`);
      }
    });
  } catch (err) {
    results.push({
      id: 'SEL-ENV',
      name: 'Selenium WebDriver Chrome Startup',
      mode: 'Automated (Selenium)',
      status: 'BLOCKED',
      durationMs: Date.now() - start,
      details: err.message,
    });
  } finally {
    if (driver) await driver.quit().catch(() => {});
  }

  const summary = writeStructuredReports({
    outDir: reportsDir,
    suiteName: 'MotoNav Selenium WebDriver E2E Suite',
    results,
    durationMs: Date.now() - start,
  });

  console.log(`Selenium suite complete: ${summary.passed}/${summary.executed} passed (${summary.failed} failed, ${summary.blocked} blocked).`);
  if (summary.failed > 0 || summary.blocked > 0) process.exitCode = 1;
}

main();
