import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import App from './App.vue'
import router from './router'
import http from './api/http'
import { useAuthStore } from './stores/auth'
import './styles/main.css'

const app = createApp(App)
app.use(createPinia())
app.use(router)
app.use(ElementPlus)

const auth = useAuthStore()
const mount = () => app.mount('#app')

if (auth.refreshToken) {
  http.post('/auth/refresh')
    .then((r: any) => auth.setTokens(r.data.accessToken, r.data.refreshToken || auth.refreshToken))
    .catch(() => auth.logout())
    .finally(mount)
} else {
  mount()
}
