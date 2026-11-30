import {defineConfig} from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig(({command, isPreview}) => ({
    plugins: [react()],
    base: command === 'serve' && !isPreview ? '/' : '/lab1/',
    server: {
        proxy: {
            '/lab1/api': {
                target: 'http://127.0.0.1:8080',
                changeOrigin: false,
            },
            '/lab1/ws': {
                target: 'http://127.0.0.1:8080',
                changeOrigin: false,
                ws: true,
            },
        },
    },
}))
