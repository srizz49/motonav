export class AuthWebPage {
  constructor(page) {
    this.page = page;
  }

  async gotoLogin() {
    await this.page.goto('/login');
  }

  async gotoRegister() {
    await this.page.goto('/register');
  }

  async toggleThemeFromAuth() {
    await this.page.getByRole('button', { name: /toggle dark or light mode/i }).click();
  }

  async submitLogin(email, password) {
    await this.page.getByLabel(/email/i).fill(email);
    await this.page.getByLabel('Password', { exact: true }).fill(password);
    await this.page.getByRole('button', { name: /log in|sign in/i }).click();
  }

  async submitRegister(name, email, password) {
    await this.page.getByLabel(/name/i).fill(name);
    await this.page.getByLabel(/email/i).fill(email);
    await this.page.getByLabel('Password', { exact: true }).fill(password);
    await this.page.getByRole('button', { name: /create account|register|sign up/i }).click();
  }
}

export class NavigationShellPage {
  constructor(page) {
    this.page = page;
  }

  async assertProtectedRedirectToLogin(route) {
    await this.page.goto(route);
    await this.page.waitForURL('**/login');
  }
}
