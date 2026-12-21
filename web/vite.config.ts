import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

export default defineConfig({
  plugins: [react()],
  // The Java server serves the build, so running the app does not need Node.
  build: { outDir: '../Waseda-SE/webroot', emptyOutDir: true },
  server: { proxy: { '/api': 'http://localhost:8080' } },
})
