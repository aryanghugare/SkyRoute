import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { fileURLToPath, URL } from 'node:url'
import { defineConfig } from 'vitest/config'

export default defineConfig({
  plugins: [react(), tailwindcss()],
  resolve: { alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) } },
  // The gateway only accepts calls from this port, so fail instead of moving to the next free one.
  server: { port: 5173, strictPort: true },
  test: { environment: 'jsdom', setupFiles: './src/test/setup.js', globals: true },
})
