// ESLint for the browser scripts in src/webapp (Sprint 4 static analysis). Run with:
//   npm ci          (once)
//   npm run lint
// CI runs it in the "Static analysis" job. Inline <script> blocks in the .html pages are not
// linted; logic worth checking goes in src/webapp/js (see the README).
const js = require('@eslint/js');
const globals = require('globals');

module.exports = [
  js.configs.recommended,
  {
    files: ['src/webapp/js/**/*.js'],
    languageOptions: {
      ecmaVersion: 2022,
      sourceType: 'script',
      globals: {
        ...globals.browser,
        // Shared helpers that one script defines for the others (see recruiter.js, shell.js and
        // the UMD wrappers that export to module.exports under Node and to window in the browser)
        module: 'readonly',
        RC: 'readonly',
        CC: 'readonly',
        CCNotifications: 'readonly'   // from notificationLogic.js, used by notifications.js and shell.js
      }
    },
    rules: {
      eqeqeq: ['error', 'always', { null: 'ignore' }],
      'no-var': 'error',
      'prefer-const': 'error',
      'no-unused-vars': ['error', { args: 'after-used', caughtErrors: 'none' }]
    }
  },
  {
    files: ['src/webapp/tests/**/*.js'],
    languageOptions: {
      ecmaVersion: 2022,
      sourceType: 'commonjs',
      globals: { ...globals.node }
    }
  }
];
