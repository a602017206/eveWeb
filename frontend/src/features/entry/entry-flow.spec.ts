import { flushPromises, mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'

import App from '../../App.vue'
import CharacterSelectPage from './CharacterSelectPage.vue'
import LaunchPage from './LaunchPage.vue'
import LoginPage from './LoginPage.vue'
import UniverseMapPage from '../universe/UniverseMapPage.vue'
import { createStarseaI18n } from '../../locales'
import { clearEntrySession, writeEntrySession } from './session'

function mockReducedMotion(): void {
  Object.defineProperty(window, 'matchMedia', {
    writable: true,
    value: vi.fn().mockImplementation((query: string) => ({
      matches: query.includes('prefers-reduced-motion'),
      media: query,
      onchange: null,
      addListener: vi.fn(),
      removeListener: vi.fn(),
      addEventListener: vi.fn(),
      removeEventListener: vi.fn(),
      dispatchEvent: vi.fn(),
    })),
  })
}

async function mountFlow(initialPath = '/login') {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/', redirect: { name: 'login' } },
      { path: '/login', name: 'login', component: LoginPage },
      { path: '/characters', name: 'characters', component: CharacterSelectPage },
      { path: '/launch', name: 'launch', component: LaunchPage },
      { path: '/universe', name: 'universe', component: UniverseMapPage },
    ],
  })
  await router.push(initialPath)
  await router.isReady()
  const wrapper = mount(App, {
    global: {
      plugins: [createStarseaI18n(), createPinia(), router],
    },
  })
  return { wrapper, router }
}

describe('entry flow', () => {
  beforeEach(() => {
    clearEntrySession()
    mockReducedMotion()
  })

  it('shows the brand on the login page', async () => {
    const { wrapper } = await mountFlow('/login')
    expect(wrapper.get('[data-testid="brand-title"]').text()).toContain('星海纪元')
  })

  it('walks login → characters → launch → universe', async () => {
    const { wrapper, router } = await mountFlow('/login')

    await wrapper.get('[data-testid="callsign-input"]').setValue('寒潮航迹')
    await wrapper.get('form.entry-form').trigger('submit')
    await flushPromises()
    expect(router.currentRoute.value.name).toBe('characters')

    await wrapper.get('[data-testid="character-char-scout-01"]').trigger('click')
    await wrapper.get('[data-testid="characters-continue"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.name).toBe('launch')

    await wrapper.get('[data-testid="launch-enter"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.name).toBe('universe')
    expect(wrapper.find('[data-testid="universe-page"]').exists()).toBe(true)
  })

  it('rejects an empty callsign', async () => {
    const { wrapper, router } = await mountFlow('/login')
    await wrapper.get('form.entry-form').trigger('submit')
    await flushPromises()
    expect(router.currentRoute.value.name).toBe('login')
    expect(wrapper.get('[data-testid="login-error"]').text()).toContain('2–24')
  })

  it('sends visitors without a session back to login', async () => {
    const { router } = await mountFlow('/characters')
    await flushPromises()
    expect(router.currentRoute.value.name).toBe('login')
  })

  it('keeps a selected character when opening launch with a session', async () => {
    writeEntrySession({ callsign: '寒潮航迹', characterId: 'char-hauler-01' })
    const { wrapper } = await mountFlow('/launch')
    await flushPromises()
    expect(wrapper.get('[data-testid="launch-page"]').text()).toContain('驳船长')
  })
})
