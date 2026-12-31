import { test, expect } from '@playwright/test';

test('sign-in, rejected writes, concurrent restoration and logout', async ({
  page,
  context,
}) => {
  const api = process.env.NEXT_PUBLIC_API_URL!;
  const violations: string[] = [];
  page.on('console', (message) => {
    if (message.type() === 'error' && /security policy/i.test(message.text()))
      violations.push(message.text());
  });
  await page.setViewportSize({ width: 375, height: 800 });
  const login = await page.goto('/login');
  const headers = login!.headers();
  const policy = headers['content-security-policy'];
  expect(policy).toContain("frame-ancestors 'none'");
  expect(policy).toMatch(/script-src 'nonce-[^']+' 'strict-dynamic'/);
  expect(policy).not.toContain('unsafe-eval');
  expect(headers['x-content-type-options']).toBe('nosniff');
  expect(headers['referrer-policy']).toBe('no-referrer');
  expect(headers['x-frame-options']).toBe('DENY');
  const email = page.getByRole('textbox', { name: 'Email' });
  await expect(email).toBeEnabled();
  if (process.env.BROWSER_CAPTURE) {
    await page.screenshot({
      path: process.env.BROWSER_CAPTURE + '/login-mobile.png',
    });
  }
  await page.keyboard.press('Tab');
  await expect(email).toBeFocused();
  await page.keyboard.type('browser@example.invalid');
  await page.keyboard.press('Tab');
  const password = page.getByLabel('Password', { exact: true });
  await expect(password).toBeFocused();
  let refreshes = 0;
  const refreshURL = api + '/api/v1/auth/refresh';
  context.on('request', (request) => {
    if (request.method() === 'POST' && request.url() === refreshURL)
      refreshes++;
  });
  await password.fill('Incorrect!123');
  await page.keyboard.press('Enter');
  await expect(page.locator('form').getByRole('alert')).toContainText(
    /invalid email or password/i,
  );
  expect(refreshes).toBe(0);
  await password.fill('Synthetic!234');
  await page.keyboard.press('Enter');
  const heading = page.getByRole('heading', { name: 'Dashboard' });
  await expect(heading).toBeVisible();
  await expect(page.getByText('Welcome back, <b>Sample</b>!')).toBeVisible();
  await expect(page.locator('b')).toHaveCount(0);
  await expect(page.locator('img[src^="javascript:"]')).toHaveCount(0);
  expect(
    await page.evaluate(
      () => document.documentElement.scrollWidth <= innerWidth,
    ),
  ).toBe(true);
  expect(
    (await context.cookies())
      .filter((c) => c.name.endsWith('Token'))
      .map((c) => c.httpOnly),
  ).toEqual([true, true]);
  expect(await page.evaluate(() => document.cookie.includes('Token='))).toBe(
    false,
  );
  const denied = await page.evaluate(
    async (api) =>
      (
        await fetch(api + '/api/v1/auth/logout', {
          method: 'POST',
          credentials: 'include',
        })
      ).status,
    api,
  );
  expect(denied).toBe(403);
  expect(violations).toEqual([]);
  await context.clearCookies({ name: 'accessToken' });
  const other = await context.newPage();
  // Hold the first rotation until both tabs have seen the actual expired session.
  const bothDenied = Promise.all(
    [page, other].map((tab) =>
      tab.waitForResponse(
        (response) =>
          response.url() === api + '/api/v1/users/me' &&
          response.status() === 401,
      ),
    ),
  );
  await context.route(
    refreshURL,
    async (route) => {
      await bothDenied;
      await route.continue();
    },
    { times: 1 },
  );
  const [first] = await Promise.all([page.reload(), other.goto('/dashboard')]);
  expect(first!.headers()['content-security-policy']).not.toBe(policy);
  await expect(heading).toBeVisible();
  await expect(other.getByRole('heading', { name: 'Dashboard' })).toBeVisible();
  await bothDenied;
  expect(refreshes).toBe(1);
  if (process.env.BROWSER_CAPTURE) {
    await other.screenshot({
      path: process.env.BROWSER_CAPTURE + '/dashboard.png',
      fullPage: true,
    });
  }
  await page.getByRole('button', { name: 'Logout' }).click();
  await expect(page).toHaveURL(/\/login$/);
  expect(
    (await context.cookies()).filter((c) => c.name.endsWith('Token')).length,
  ).toBe(0);
  await other.reload();
  await expect(other).toHaveURL(/\/login$/);
});

test('registration privacy and single-use password recovery', async ({
  page,
}) => {
  for (let attempt = 0; attempt < 2; attempt++) {
    await page.goto('/register');
    const submit = page.getByRole('button', { name: 'Create Account' });
    await expect(submit).toBeEnabled();
    for (const [label, value] of Object.entries({
      'First Name': 'Sample',
      'Last Name': 'Passenger',
      'Birth Date': '1990-01-01',
      CIN: '87654321',
      Address: 'Sample',
      Email: 'new@example.invalid',
      'Phone Number': '12345678',
      Password: 'synthetic phrase for registration',
      'Confirm Password': 'synthetic phrase for registration',
    }))
      await page.getByLabel(label, { exact: true }).fill(value);
    await submit.click();
    await expect(page.getByText(/if registration is available/i)).toBeVisible();
    if (process.env.BROWSER_CAPTURE && !attempt) {
      await page.screenshot({
        path: process.env.BROWSER_CAPTURE + '/registration.png',
        fullPage: true,
      });
    }
  }

  for (const status of [200, 400]) {
    await page.goto('/reset-password#token=synthetic-recovery');
    const submit = page.getByRole('button', { name: 'Submit' });
    await expect(submit).toBeEnabled();
    for (const label of ['New Password', 'Confirm Password']) {
      await page
        .getByLabel(label, { exact: true })
        .fill(
          status === 200
            ? 'updated synthetic passphrase'
            : 'rejected second passphrase',
        );
    }
    const result = page.waitForResponse(
      (response) =>
        response.url().endsWith('/api/v1/auth/reset-password') &&
        response.request().method() === 'POST',
    );
    await submit.click();
    expect((await result).status()).toBe(status);
    if (status === 200) {
      await expect(
        page.getByText(/password has been reset successfully/i),
      ).toBeVisible();
      if (process.env.BROWSER_CAPTURE)
        await page.screenshot({
          path: process.env.BROWSER_CAPTURE + '/recovery.png',
        });
    }
    await page.goto('/login');
  }
});
