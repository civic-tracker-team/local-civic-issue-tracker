import { defineConfig, loadEnv } from 'vite';
import react from '@vitejs/plugin-react';

/**
 * Development API routing (infra/api-routing). `/api/v1/search` goes to search-service and every
 * other `/api/v1` path to the analysis-service page routes. Targets come from
 * `LCIT_SEARCH_URL` and `LCIT_PAGES_URL`; without them no proxy is set up.
 */
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, '.', 'LCIT_');
  const proxy: Record<string, { target: string; changeOrigin: boolean }> = {};
  if (env.LCIT_SEARCH_URL) proxy['/api/v1/search'] = { target: env.LCIT_SEARCH_URL, changeOrigin: true };
  if (env.LCIT_PAGES_URL) proxy['/api/v1'] = { target: env.LCIT_PAGES_URL, changeOrigin: true };
  return { plugins: [react()], server: { proxy }, preview: { proxy } };
});
