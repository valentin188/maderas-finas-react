import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    strictPort: true,
    proxy: {
      '/maderas-finas-api': { target: 'http://127.0.0.1:8080', changeOrigin: true },
      '/swagger-ui.html': { target: 'http://127.0.0.1:8080', changeOrigin: true },
      '/swagger-ui': { target: 'http://127.0.0.1:8080', changeOrigin: true },
      '/v3/api-docs': { target: 'http://127.0.0.1:8080', changeOrigin: true },
    },
  },
})
