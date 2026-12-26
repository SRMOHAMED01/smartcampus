import { defineConfig } from 'vite'

export default defineConfig({
  server: {
    proxy: {
      '/login': {
        target: 'http://127.0.0.1:8080',
        bypass: request => request.method === 'GET' ? '/index.html' : undefined,
      },
      '^/(api/|logout|swagger-ui|v3/api-docs|dashboard/)': 'http://127.0.0.1:8080',
    },
  },
})
