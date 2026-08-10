import { defineConfig } from 'vitest/config';
import react from '@vitejs/plugin-react';

export default defineConfig({
  plugins: [react()],
  // Ensure React resolves to its development build (enables act/testing support).
  mode: 'test',
  define: { 'process.env.NODE_ENV': '"test"' },
  test: {
    globals: true,
    environment: 'jsdom',
    setupFiles: ['./src/test/setup.ts'],
    css: false,
    env: { NODE_ENV: 'test' },
  },
});
