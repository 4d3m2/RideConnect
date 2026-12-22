import { fileURLToPath } from 'node:url';
import { defineConfig } from 'vitest/config';

export default defineConfig({
  resolve: { alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) } },
  test: {
    environment: 'jsdom',
    coverage: { reporter: ['text-summary', 'lcov'], include: ['src/**/*.{ts,tsx}'] },
  },
});
