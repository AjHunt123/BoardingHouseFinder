import { defineConfig } from 'vitest/config';
import react from '@vitejs/plugin-react';

// In GitHub Codespaces the browser reaches this server through an https address on port 443.
const inCodespaces = Boolean(process.env.CODESPACES);

export default defineConfig({
  plugins: [react()],
  server: {
    host: true, // listen on all addresses so Codespaces can forward the port
    port: 5173,
    strictPort: true,
    allowedHosts: true, // Codespaces uses addresses like <name>-5173.app.github.dev
    // The browser calls /api/... on this same address and Vite forwards it to the Spring Boot backend,
    // so there is no CORS setup and no backend address to configure.
    proxy: { '/api': { target: 'http://localhost:8080', changeOrigin: true } },
    hmr: inCodespaces ? { clientPort: 443 } : undefined,
  },
  build: {
    // Leaflet (map) and Firebase (login) are large libraries; one ~170 kB gzip bundle is fine for this project.
    chunkSizeWarningLimit: 900,
  },
  test: {
    environment: 'jsdom',
    setupFiles: './src/test/setup.ts',
    globals: true,
    css: false,
  },
});
