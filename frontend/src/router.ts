import { createRouter, createWebHistory } from 'vue-router'

import CharacterSelectPage from './features/entry/CharacterSelectPage.vue'
import LaunchPage from './features/entry/LaunchPage.vue'
import LoginPage from './features/entry/LoginPage.vue'
import SystemSpacePage from './features/game/SystemSpacePage.vue'

export const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', redirect: { name: 'login' } },
    { path: '/login', name: 'login', component: LoginPage },
    { path: '/characters', name: 'characters', component: CharacterSelectPage },
    { path: '/launch', name: 'launch', component: LaunchPage },
    { path: '/game', name: 'game', component: SystemSpacePage },
    { path: '/universe', redirect: { name: 'game', query: { map: '1' } } },
  ],
  scrollBehavior() {
    return { top: 0 }
  },
})
