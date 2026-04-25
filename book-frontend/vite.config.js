// Frontend source file for vite.config.
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { resolve } from 'path'

export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': resolve(__dirname, 'src')
    }
  },
  server: {

    host: 'localhost',
    strictPort: true,
    proxy: {
      '/api': {
        target: 'http://localhost:1234',
        changeOrigin: true,
      }
    }
  }
})
