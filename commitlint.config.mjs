export default {
  extends: ['@commitlint/config-conventional'],
  defaultIgnores: false,
  parserPreset: {
    parserOpts: {
      headerPattern: /^(\w+)(?:\(([^()\s]+)\))?!?: (\S.*)$/,
    },
  },
  rules: {
    'scope-empty': [2, 'never'],
    'body-max-line-length': [0],
    'footer-max-line-length': [0],
  },
};
