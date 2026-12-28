import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { fileURLToPath, URL } from 'node:url'
import { defineConfig } from 'vitest/config'

export default defineConfig({
  plugins: [react(), tailwindcss()],
  resolve: { alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) } },
  // The gateway only accepts calls from this port, so fail instead of moving to the next free one.
  server: { port: 5173, strictPort: true },
  build: {
    rolldownOptions: {
      output: {
        // Libraries change rarely: in their own files, browsers keep them when only our code changes.
        codeSplitting: {
          groups: [
            { name: 'react', test: /node_modules\/(react|react-dom|react-router|scheduler)\//, priority: 1 },
            { name: 'libraries', test: /node_modules\/(formik|yup|lodash|lodash-es|@reduxjs|redux|react-redux|immer)\// },
          ],
        },
      },
    },
  },
  test: { environment: 'jsdom', setupFiles: './src/test/setup.js', globals: true },
})
