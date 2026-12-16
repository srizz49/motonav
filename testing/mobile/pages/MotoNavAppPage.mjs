export class MotoNavAppPage {
  constructor(driver) {
    this.driver = driver;
  }

  async findByText(text) {
    return this.driver.$(`android=new UiSelector().textContains("${text}")`);
  }

  async findByContentDesc(desc) {
    return this.driver.$(`~${desc}`);
  }

  async tapText(text) {
    const el = await this.findByText(text);
    await el.waitForDisplayed({ timeout: 10000 });
    await el.click();
  }

  async enterCockpitFromWelcome() {
    const enterBtn = await this.findByText('Enter Cockpit');
    if (await enterBtn.isDisplayed().catch(() => false)) {
      await enterBtn.click();
    }
  }

  async openBottomTab(tabName) {
    await this.tapText(tabName);
  }
}
