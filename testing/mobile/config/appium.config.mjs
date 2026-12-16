export const appiumConfig = {
  hostname: process.env.APPIUM_HOST || '127.0.0.1',
  port: Number(process.env.APPIUM_PORT || 4723),
  path: '/',
  capabilities: {
    platformName: 'Android',
    'appium:automationName': 'UiAutomator2',
    'appium:deviceName': process.env.ANDROID_UDID || 'emulator-5554',
    'appium:udid': process.env.ANDROID_UDID || 'emulator-5554',
    'appium:appPackage': process.env.ANDROID_PACKAGE || 'com.example.motonav',
    'appium:appActivity': process.env.ANDROID_ACTIVITY || '.MainActivity',
    'appium:noReset': true,
    'appium:newCommandTimeout': 120,
  },
};
