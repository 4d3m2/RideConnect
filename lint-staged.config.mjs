export default {
  'frontend/**/*.{js,jsx,mjs,cjs,ts,tsx,mts,cts}':
    'npm --prefix frontend run lint --',
  'frontend/src/**/*.tsx': 'frontend/node_modules/.bin/prettier --check',
};
