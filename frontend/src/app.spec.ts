import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'

import App from './App.vue'
import { createStarseaI18n } from './locales'

describe('Starsea app', () => {
  it('renders the Chinese application root', () => {
    const wrapper = mount(App, { global: { plugins: [createStarseaI18n()] } })

    expect(wrapper.get('[data-testid="app-root"]').text()).toContain('星海纪元')
  })
})
