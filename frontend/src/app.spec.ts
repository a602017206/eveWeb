import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'

import App from './App.vue'

describe('Starsea app', () => {
  it('renders the Chinese application root', () => {
    expect(mount(App).get('[data-testid="app-root"]').text()).toContain('星海纪元')
  })
})
