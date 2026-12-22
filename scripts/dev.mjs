import { spawn, execFileSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';
import { localConfig, readLocalEnv } from './dev-config.mjs';

process.chdir(fileURLToPath(new URL('../', import.meta.url)));
const backendOnly = process.argv.includes('--backend-only');
const { compose, backend, frontend } = localConfig(readLocalEnv());

// Keep credentials scoped to the process that needs them. Never source .env as a shell script.
const host = {};
for (const key of [
  'PATH',
  'HOME',
  'JAVA_HOME',
  'LANG',
  'TERM',
  'TMPDIR',
  'USER',
  'XDG_RUNTIME_DIR',
]) {
  if (process.env[key]) host[key] = process.env[key];
}

execFileSync('docker', ['compose', 'up', '-d', '--wait'], {
  env: { ...process.env, ...compose },
  stdio: 'inherit',
});

console.log(
  backend.SPRING_MAIL_PROPERTIES_MAIL_SMTP_AUTH === 'false'
    ? `Inbox: http://127.0.0.1:${compose.MAILPIT_UI_PORT}`
    : 'Real SMTP delivery enabled for new messages.',
);
console.log(backend.GOOGLE_CLIENT_ID ? 'Google login enabled.' : 'Google login disabled locally.');

const children = new Set();
let stopping = false;
function stop(code) {
  if (stopping) return;
  stopping = true;
  process.exitCode = code;
  for (const child of children) {
    // Maven and npm each launch a second process. Stop the entire group on Unix.
    try {
      process.kill(-child.pid, 'SIGTERM');
    } catch (error) {
      if (error.code !== 'ESRCH') throw error;
    }
  }
}

function start(cwd, command, args, env) {
  const child = spawn(command, args, {
    cwd,
    env: { ...host, ...env },
    stdio: 'inherit',
    detached: true,
  });
  children.add(child);
  child.on('error', (error) => {
    console.error(error.message);
    children.delete(child);
    stop(1);
  });
  child.on('exit', (code) => {
    children.delete(child);
    if (!stopping) console.error(`${cwd} stopped unexpectedly. Check the output above.`);
    stop(code || 1);
  });
}

process.on('SIGINT', () => stop(0));
process.on('SIGTERM', () => stop(0));
start('backend', './mvnw', ['spring-boot:run'], backend);
if (!backendOnly) {
  start(
    'frontend',
    'npm',
    ['run', 'dev', '--', '--hostname', '127.0.0.1', '--port', '3000'],
    frontend,
  );
}
