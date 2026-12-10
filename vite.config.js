import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// Vite configuration with development proxy to the Core Java HttpServer backend.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      // Forward /api requests during development to the Java HttpServer (default port 8080)
      '/api': {
        target: process.env.VITE_BACKEND_PROXY_TARGET || 'http://localhost:8080',
        changeOrigin: true,
        secure: false,
      },
    },
  },
});
