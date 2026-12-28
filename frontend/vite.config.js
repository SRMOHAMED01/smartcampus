import { defineConfig } from 'vite'
import { routes } from './src/routes.js'

const pages = new Set(['/connexion', '/login', ...Object.values(routes)])
function registerPages(server) {
  server.middlewares.use((req, res, next) => {
    const path = req.url.split('?')[0].replace(/\/$/, '')
    if (['GET', 'HEAD'].includes(req.method) && pages.has(path)) req.url = '/index.html'
    next()
  })
}

export default defineConfig({
  // Only known React routes may resolve to HTML. Missing assets must stay 404.
  appType: 'mpa',
  plugins: [{ name: 'campus-pages', configureServer: registerPages, configurePreviewServer: registerPages }],
  server: {
    proxy: {
      '^/login$': 'http://127.0.0.1:8080',
      '^/(api/|logout$|swagger-ui|v3/api-docs|dashboard/|ready$|health$)': 'http://127.0.0.1:8080',
    },
  },
})
