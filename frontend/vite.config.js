import { defineConfig } from 'vite'

export default defineConfig({
  plugins: [
    {
      name: 'smartcampus-campus-entry',
      configureServer(server) {
        server.middlewares.use((request, response, next) => {
          if (request.method === 'GET' && request.url === '/') {
            response.statusCode = 302
            response.setHeader('Location', '/campus')
            response.end()
            return
          }
          next()
        })
      },
    },
  ],
  server: {
    proxy: { '^/(api/|login|logout|dashboard/)': 'http://127.0.0.1:8080' },
  },
})
