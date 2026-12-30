import { randomBytes } from 'node:crypto';
import { readFileSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';
import { parseEnv } from 'node:util';

export function readLocalEnv(directory = '.') {
  const path = join(directory, '.env');
  try {
    return parseEnv(readFileSync(path, 'utf8'));
  } catch (error) {
    if (error.code !== 'ENOENT') throw error;
  }

  const initial = readFileSync(join(directory, '.env.example'), 'utf8').replace(
    /^(JWT_ACCESS|JWT_REFRESH|MAIL_TOKEN)_SECRET=$/gm,
    (key) => key + randomBytes(48).toString('hex'),
  );
  writeFileSync(path, initial, { flag: 'wx', mode: 0o600 });
  console.log('Created private .env with new local signing keys. Mail goes to Mailpit.');
  return parseEnv(initial);
}

export function localConfig(env) {
  function required(key) {
    if (!env[key]?.trim()) throw new Error(`Missing ${key} in .env`);
    return env[key];
  }

  const mode = required('MAIL_MODE');
  if (!['mailpit', 'smtp'].includes(mode)) throw new Error('MAIL_MODE must be mailpit or smtp');
  const smtp = mode === 'smtp';
  const google = Boolean(env.GOOGLE_CLIENT_ID || env.GOOGLE_CLIENT_SECRET);
  const queue = `rideconnect:local:${mode}:queue`;
  const compose = {
    POSTGRES_PORT: required('POSTGRES_PORT'),
    SPRING_DATASOURCE_USERNAME: required('SPRING_DATASOURCE_USERNAME'),
    SPRING_DATASOURCE_PASSWORD: required('SPRING_DATASOURCE_PASSWORD'),
    REDIS_PORT: required('REDIS_PORT'),
    REDIS_PASSWORD: required('REDIS_PASSWORD'),
    MAILPIT_SMTP_PORT: required('MAILPIT_SMTP_PORT'),
    MAILPIT_UI_PORT: required('MAILPIT_UI_PORT'),
  };

  const backend = {
    ...compose,
    SERVER_ADDRESS: '127.0.0.1',
    SPRING_DATASOURCE_URL: `jdbc:postgresql://127.0.0.1:${compose.POSTGRES_PORT}/rideconnect`,
    REDIS_HOST: '127.0.0.1',
    JWT_ACCESS_SECRET: required('JWT_ACCESS_SECRET'),
    MAIL_TOKEN_SECRET: required("MAIL_TOKEN_SECRET"),
    JWT_REFRESH_SECRET: required('JWT_REFRESH_SECRET'),
    FRONTEND_URL: 'http://localhost:3000',
    APP_COOKIE_SECURE: 'false',
    REDIRECT_URI: 'http://localhost:3000/oauth2/callback',
    APP_CLEANUP_REFRESHTOKENCRON: '-',
    APP_CLEANUP_PASSWORDRESETTOKENCRON: '-',
    APP_EMAILQUEUE_WORKER_ENABLED: 'true',
    APP_EMAILQUEUE_QUEUEKEY: queue,
    MAIL_FROM_NAME: required('MAIL_FROM_NAME'),
    MAIL_HOST: smtp ? required('MAIL_HOST') : '127.0.0.1',
    MAIL_PORT: smtp ? required('MAIL_PORT') : compose.MAILPIT_SMTP_PORT,
    MAIL_USERNAME: smtp ? required('MAIL_USERNAME') : 'local@example.invalid',
    MAIL_PASSWORD: smtp ? required('MAIL_PASSWORD') : 'mailpit',
    SPRING_MAIL_TESTCONNECTION: 'true',
    SPRING_MAIL_PROPERTIES_MAIL_SMTP_AUTH: String(smtp),
    SPRING_MAIL_PROPERTIES_MAIL_SMTP_STARTTLS_ENABLE: String(smtp),
    SPRING_MAIL_PROPERTIES_MAIL_SMTP_STARTTLS_REQUIRED: String(smtp),
    SPRING_MAIL_PROPERTIES_MAIL_SMTP_SSL_CHECKSERVERIDENTITY: 'true',
  };

  if (google) {
    backend.GOOGLE_CLIENT_ID = required('GOOGLE_CLIENT_ID');
    backend.GOOGLE_CLIENT_SECRET = required('GOOGLE_CLIENT_SECRET');
    if ([backend.GOOGLE_CLIENT_ID, backend.GOOGLE_CLIENT_SECRET].includes('local-disabled')) {
      throw new Error('Remove the obsolete Google placeholders or provide both credentials.');
    }
  } else {
    backend.SPRING_PROFILES_ACTIVE = 'local-no-google';
  }

  return { compose, backend, frontend: { NEXT_PUBLIC_GOOGLE_ENABLED: String(google) } };
}
