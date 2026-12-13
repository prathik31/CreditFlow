import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  devtools: {
    // Remove this `apply` property to enable devtools for build as well
    apply: 'serve',
  },
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api/auth': {
        target: 'http://localhost:8081',
        changeOrigin: true,
      },
      '/api/customer': {
        target: 'http://localhost:8082',
        changeOrigin: true,
      },
      '/api/invoices': {
        target: 'http://localhost:8083',
        changeOrigin: true,
      },
      '/api/products': {
        target: 'http://localhost:8083',
        changeOrigin: true,
      },
      '/api/payments': {
        target: 'http://localhost:8084',
        changeOrigin: true,
      },
    },
  },
})
