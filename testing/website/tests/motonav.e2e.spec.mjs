import { test, expect } from '@playwright/test';
import { AuthWebPage, NavigationShellPage } from '../pages/MotoNavWebPages.mjs';
import fixtures from '../../test-data/motonav-fixtures.json' with { type: 'json' };

test.describe('MotoNav Website E2E & UI Verification', () => {
  test('WEB-001: Login page loads with Moto Nav branding & Dark/Light toggle', async ({ page }) => {
    const auth = new AuthWebPage(page);
    await auth.gotoLogin();
    await expect(page.getByRole('heading', { name: /moto nav/i })).toBeVisible();

    const initialTheme = await page.evaluate(() => document.documentElement.dataset.theme);
    await auth.toggleThemeFromAuth();
    const toggledTheme = await page.evaluate(() => document.documentElement.dataset.theme);
    expect(toggledTheme).not.toBe(initialTheme);
  });

  test('WEB-012: Register page enforces password length & uppercase validation', async ({ page }) => {
    const auth = new AuthWebPage(page);
    await auth.gotoRegister();
    await auth.submitRegister('QA Rider', 'qa.rider@motonav.local', 'weakpass');
    await expect(page.getByText(/8 characters|uppercase/i).first()).toBeVisible();
  });

  test('WEB-025: Unauthenticated access to protected routes redirects to /login', async ({ page }) => {
    const shell = new NavigationShellPage(page);
    for (const route of ['/garage', '/fuel', '/routes', '/copilot', '/settings']) {
      await shell.assertProtectedRedirectToLogin(route);
    }
  });

  test('WEB-140: Login rejects XSS payload safely without script execution', async ({ page }) => {
    let alertFired = false;
    page.on('dialog', async (d) => {
      alertFired = true;
      await d.dismiss();
    });
    const auth = new AuthWebPage(page);
    await auth.gotoLogin();
    await auth.submitLogin(fixtures.invalidInputs.xssPayloads[0], 'Password123');
    expect(alertFired).toBe(false);
  });

  test('WEB-250: Login page renders cleanly within performance budget (< 3s)', async ({ page }) => {
    const t0 = Date.now();
    await page.goto('/login', { waitUntil: 'domcontentloaded' });
    expect(Date.now() - t0).toBeLessThan(3000);
  });
});
