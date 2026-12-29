import assert from 'node:assert/strict';
import { copyFileSync, mkdtempSync, rmSync, statSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import test from 'node:test';
import { localConfig, readLocalEnv } from './dev-config.mjs';

function firstRun(t) {
  const directory = mkdtempSync(join(tmpdir(), 'rideconnect-dev-'));
  t.after(() => rmSync(directory, { recursive: true, force: true }));
  copyFileSync('.env.example', join(directory, '.env.example'));
  return { directory, env: readLocalEnv(directory) };
}

test('first start creates private keys once and preserves existing settings', (t) => {
  const { directory, env } = firstRun(t);
  assert.equal(statSync(join(directory, '.env')).mode & 0o077, 0);
  assert.match(env.JWT_ACCESS_SECRET, /^[a-f0-9]{96}$/);
  assert.match(env.JWT_REFRESH_SECRET, /^[a-f0-9]{96}$/);
  assert.notEqual(env.JWT_ACCESS_SECRET, env.JWT_REFRESH_SECRET);
  assert.match(env.MAIL_TOKEN_SECRET, /^[a-f0-9]{96}$/);
  assert.deepEqual(readLocalEnv(directory), env);
});

test('default launch uses the selected Compose ports, Mailpit and no external provider', (t) => {
  const { env } = firstRun(t);
  const { backend, frontend } = localConfig({
    ...env,
    POSTGRES_PORT: '25432',
    REDIS_PORT: '26379',
    MAILPIT_SMTP_PORT: '21025',
  });
  assert.equal(backend.SPRING_DATASOURCE_URL, 'jdbc:postgresql://127.0.0.1:25432/rideconnect');
  assert.equal(backend.REDIS_PORT, '26379');
  assert.equal(backend.MAIL_HOST, '127.0.0.1');
  assert.equal(backend.MAIL_PORT, '21025');
  assert.equal(backend.SPRING_MAIL_PROPERTIES_MAIL_SMTP_AUTH, 'false');
  assert.equal(backend.SPRING_PROFILES_ACTIVE, 'local-no-google');
  assert.deepEqual(frontend, { NEXT_PUBLIC_GOOGLE_ENABLED: 'false' });
});

test('SMTP uses a separate queue, authenticated STARTTLS and private provider credentials', (t) => {
  const { env } = firstRun(t);
  const { backend, frontend, compose } = localConfig({
    ...env,
    MAIL_MODE: 'smtp',
    MAIL_HOST: 'smtp.example.invalid',
    MAIL_USERNAME: 'local@example.invalid',
    MAIL_PASSWORD: 'synthetic',
    GOOGLE_CLIENT_ID: 'sample',
    GOOGLE_CLIENT_SECRET: 'synthetic',
  });
  assert.equal(backend.MAIL_HOST, 'smtp.example.invalid');
  assert.equal(backend.MAIL_PORT, '587');
  assert.equal(compose.MAILPIT_SMTP_PORT, '11025');
  assert.equal(backend.SPRING_MAIL_TESTCONNECTION, 'true');
  assert.equal(backend.SPRING_MAIL_PROPERTIES_MAIL_SMTP_AUTH, 'true');
  assert.equal(backend.SPRING_MAIL_PROPERTIES_MAIL_SMTP_STARTTLS_REQUIRED, 'true');
  assert.notEqual(
    backend.APP_EMAILQUEUE_QUEUEKEY,
    localConfig(env).backend.APP_EMAILQUEUE_QUEUEKEY,
  );
  assert.equal(backend.GOOGLE_CLIENT_ID, 'sample');
  assert.equal(backend.SPRING_PROFILES_ACTIVE, undefined);
  assert.deepEqual(frontend, { NEXT_PUBLIC_GOOGLE_ENABLED: 'true' });
  for (const key of [
    'JWT_ACCESS_SECRET',
    'JWT_REFRESH_SECRET',
    'GOOGLE_CLIENT_SECRET',
    'MAIL_PASSWORD',
  ]) {
    assert.equal(compose[key], undefined);
  }
});

test('reject incomplete settings before launching services', (t) => {
  const { env } = firstRun(t);
  const configure = (overrides) => () => localConfig({ ...env, ...overrides });
  assert.throws(configure({ MAIL_MODE: 'typo' }), /MAIL_MODE/);
  assert.throws(configure({ MAIL_MODE: 'smtp' }), /MAIL_HOST/);
  assert.throws(configure({ GOOGLE_CLIENT_ID: 'sample' }), /GOOGLE_CLIENT_SECRET/);
  assert.throws(configure({ GOOGLE_CLIENT_SECRET: 'sample' }), /GOOGLE_CLIENT_ID/);
  assert.throws(
    configure({ GOOGLE_CLIENT_ID: 'local-disabled', GOOGLE_CLIENT_SECRET: 'local-disabled' }),
    /placeholder/,
  );
  assert.throws(configure({ JWT_REFRESH_SECRET: ' ' }), /JWT_REFRESH_SECRET/);
});
