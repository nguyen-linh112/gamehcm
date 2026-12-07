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
      // xfwd: cho backend biết địa chỉ thật của máy đang truy cập (chỉ laptop này được tạo phòng)
      '/api': { target: 'http://localhost:8090', changeOrigin: true, xfwd: true },
      '/ws': { target: 'http://localhost:8090', ws: true, xfwd: true },
    },
  },
});
