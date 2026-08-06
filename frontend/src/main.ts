import { createApp } from 'vue'
import { createPinia } from 'pinia'

import App from './App.vue'
import { createStarseaI18n } from './locales'
import { router } from './router'
import './styles/entry.css'

// Vue 仅管理 DOM UI；Three.js 星图不得挂在局外过场页。
createApp(App).use(createStarseaI18n()).use(createPinia()).use(router).mount('#app')
