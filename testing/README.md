# MotoNav Complete Testing, Security & Performance Framework

This isolated `testing/` framework covers **1,200 structured test cases** and executable automation across **Android**, **Website (React/Vite)**, **Security (OWASP)**, and **Load & Performance** without modifying MotoNav application logic or schemas.

## Directory Structure
```text
testing/
├── mobile/          # Appium (WebdriverIO) Page Objects, config & reports
├── website/         # Playwright E2E Page Objects, config & reports
├── security/        # Semgrep, Trivy, OWASP ZAP configs & executable Node scanner
├── performance/     # k6 load/stress/spike/endurance scripts & controlled Node runner
├── test-data/       # Shared fixtures & HTML/JSON/CSV/JUnit report generator
├── documentation/   # Architecture summary & non-destructive security notes
├── test-cases/      # Complete_Software_Testing_Suite.xlsx (1,200 cases) & validator
└── package.json
```

## Prerequisites
- **Node.js 20+** (`npm.cmd` on Windows PowerShell)
- **JDK 17 + Android SDK** (for Gradle unit tests & Appium/emulator)
- **Optional CLI tools**: `k6` (load testing), `semgrep` & `trivy` (local SAST/SCA), `appium` (Android UI automation)

## Setup
```powershell
cd testing
npm.cmd install
Copy-Item .env.example .env
```

## Running Tests Locally
1. **Generate & Validate 1,200-Case Excel Workbook**:
   ```powershell
   npm.cmd run generate:excel
   npm.cmd run validate:suite
   ```
2. **Android Unit Tests & Debug APK**:
   ```powershell
   .\gradlew.bat testDebugUnitTest assembleDebug
   ```
3. **Android Appium E2E** (requires Appium server on `:4723` + `emulator-5554`):
   ```powershell
   npm.cmd run test:mobile:appium
   ```
4. **Website Playwright E2E** (requires Vite running on `:5173`):
   ```powershell
   npx.cmd playwright install chromium
   npm.cmd run test:web
   ```
5. **Security Audit** (safe static, dependency & local API header checks):
   ```powershell
   npm.cmd run test:security
   ```
6. **Controlled Performance Benchmark** (requires local backend on `:3000`):
   ```powershell
   npm.cmd run test:perf
   ```

## Reports
Each runner outputs **HTML**, **JSON**, **CSV**, and **JUnit XML** reports into its `reports/` folder (`mobile/reports/`, `website/reports/`, `security/reports/`, `performance/reports/`).

## GitHub Actions Workflows
- `.github/workflows/mobile-testing.yml` — Gradle unit tests, APK build & optional emulator Appium run
- `.github/workflows/website-testing.yml` — Vite build & Playwright E2E
- `.github/workflows/security-testing.yml` — Node security audit, Trivy FS/secret scan & Semgrep
- `.github/workflows/performance-testing.yml` — Manual `workflow_dispatch` controlled VU & k6 benchmarks

## Known Limitations
- Emulator/Appium tests require an Android emulator or physical device and Appium UiAutomator2 server.
- Dynamic API security/performance checks require local `backend/server.js` running; when offline they cleanly report `BLOCKED` rather than fabricating `PASS`.
- Initial status of all 1,200 cases in `Complete_Software_Testing_Suite.xlsx` is `Not Executed`.
