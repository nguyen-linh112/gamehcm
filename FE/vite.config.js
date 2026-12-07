import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig({
  plugins: [react()],
  // sockjs-client dùng biến "global" của Node
  define: { global: 'globalThis' },
  server: {
    port: 5180,
    host: true,
    proxy: {
      '/api': 'http://localhost:8090',
      '/ws': { target: 'http://localhost:8090', ws: true },
    },
  },
});
