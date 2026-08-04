import { createApp } from 'vue'
import App from './App.vue'
import { createStarseaI18n } from './locales'

// Vue 仅管理 DOM UI；未来的 Three.js 星图渲染器会在独立模块中挂载，不能把领域状态放进渲染对象。
createApp(App).use(createStarseaI18n()).mount('#app')
