import { mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createMemoryHistory, createRouter, RouterView } from 'vue-router'
import { defineComponent, h } from 'vue'

import { createStarseaI18n } from './locales'
import LoginPage from './features/entry/LoginPage.vue'

describe('Starsea app', () => {
  beforeEach(() => {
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
  })

  it('renders the Chinese application root through the login route', async () => {
    const router = createRouter({
      history: createMemoryHistory(),
      routes: [{ path: '/', name: 'login', component: LoginPage }],
    })
    await router.push('/')
    await router.isReady()

    const Root = defineComponent({
      setup() {
        return () => h('div', { 'data-testid': 'app-root' }, [h(RouterView)])
      },
    })

    const wrapper = mount(Root, {
      global: {
        plugins: [createStarseaI18n(), router],
      },
    })

    expect(wrapper.get('[data-testid="app-root"]').text()).toContain('星海纪元')
  })
})
