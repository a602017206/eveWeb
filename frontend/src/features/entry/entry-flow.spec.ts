import { flushPromises, mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'

import App from '../../App.vue'
import CharacterSelectPage from './CharacterSelectPage.vue'
import LaunchPage from './LaunchPage.vue'
import LoginPage from './LoginPage.vue'
import SystemSpacePage from '../game/SystemSpacePage.vue'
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

function mockCanvas(): void {
  HTMLCanvasElement.prototype.getContext = vi.fn().mockReturnValue({
    clearRect: vi.fn(),
    fillRect: vi.fn(),
    beginPath: vi.fn(),
    arc: vi.fn(),
    fill: vi.fn(),
    stroke: vi.fn(),
    moveTo: vi.fn(),
    lineTo: vi.fn(),
    closePath: vi.fn(),
    fillText: vi.fn(),
    createRadialGradient: vi.fn().mockReturnValue({ addColorStop: vi.fn() }),
    setTransform: vi.fn(),
  }) as unknown as typeof HTMLCanvasElement.prototype.getContext

  class ResizeObserverStub {
    observe(): void {}
    unobserve(): void {}
    disconnect(): void {}
  }
  vi.stubGlobal('ResizeObserver', ResizeObserverStub)
}

function mockGameApis(): void {
  vi.stubGlobal(
    'fetch',
    vi.fn(async (input: RequestInfo | URL) => {
      const url = String(input)
      if (url.includes('/api/v1/universe/systems')) {
        return {
          ok: true,
          json: async () => ({
            centerSystemId: 'ALL',
            systems: [{ systemId: 'sys-core-01', nameKey: 'universe.system.core01', security: 0.9, regionTier: 'CORE_HIGH', x: 0, y: 0, z: 0 }],
            links: [],
          }),
        }
      }
      if (url.includes('/api/v1/universe/sectors')) {
        return {
          ok: true,
          json: async () => ({
            centerSystemId: 'sys-core-01',
            systems: [{ systemId: 'sys-core-01', nameKey: 'universe.system.core01', security: 0.9, regionTier: 'CORE_HIGH', x: 0, y: 0, z: 0 }],
            links: [],
          }),
        }
      }
      if (url.includes('/local-space/pilots/')) {
        return {
          ok: true,
          json: async () => ({
            pilotId: 'local-pilot',
            systemId: 'sys-core-01',
            status: 'IN_SPACE',
            x: 20,
            y: 10,
            nearCelestialId: 'cel-station-sys-core-01',
            dockedStructureId: null,
            activeShipId: 'local-ship-1',
          }),
        }
      }
      if (url.includes('/celestials')) {
        return {
          ok: true,
          json: async () => [
            {
              celestialId: 'cel-station-sys-core-01',
              systemId: 'sys-core-01',
              kind: 'STATION',
              nameKey: 'local.celestial.station.harbor',
              x: 0,
              y: 0,
              structureId: 'station-core-01',
              resourceNodeId: null,
              services: ['DOCKING'],
            },
          ],
        }
      }
      if (url.includes('/navigation/pilots/')) {
        return { ok: true, json: async () => ({ pilotId: 'local-pilot', systemId: 'sys-core-01' }) }
      }
      return { ok: true, json: async () => ({}) }
    }),
  )
}

async function mountFlow(initialPath = '/login') {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/', redirect: { name: 'login' } },
      { path: '/login', name: 'login', component: LoginPage },
      { path: '/characters', name: 'characters', component: CharacterSelectPage },
      { path: '/launch', name: 'launch', component: LaunchPage },
      { path: '/game', name: 'game', component: SystemSpacePage },
      { path: '/universe', redirect: { name: 'game', query: { map: '1' } } },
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
    mockCanvas()
    mockGameApis()
  })

  it('shows the brand on the login page', async () => {
    const { wrapper } = await mountFlow('/login')
    expect(wrapper.get('[data-testid="brand-title"]').text()).toContain('星海纪元')
  })

  it('walks login → characters → launch → game', async () => {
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
    expect(router.currentRoute.value.name).toBe('game')
    expect(wrapper.find('[data-testid="game-page"]').exists()).toBe(true)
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

  it('presents the flight command deck around the local space view', async () => {
    writeEntrySession({ callsign: '寒潮航迹', characterId: 'char-scout-01' })
    const { wrapper } = await mountFlow('/game')
    await flushPromises()

    expect(wrapper.get('[data-testid="game-command-deck"]').text()).toContain('星图')
    expect(wrapper.get('[data-testid="game-space-objects"]').text()).toContain('空间站')
    expect(wrapper.get('[data-testid="game-ship-status"]').text()).toContain('舰船状态')
  })

  it('renders the desktop cockpit instrumentation from the approved prototype', async () => {
    writeEntrySession({ callsign: '寒潮航迹', characterId: 'char-scout-01' })
    const { wrapper } = await mountFlow('/game')
    await flushPromises()

    expect(wrapper.get('[data-testid="flight-prototype-topbar"]').text()).toContain('安保等级')
    expect(wrapper.get('.flight-deck__object-list').text()).toContain('星域对象')
    expect(wrapper.get('[data-testid="flight-target-panel"]').text()).toContain('选中目标')
    expect(wrapper.findAll('[data-testid="flight-module-grid"] button')).toHaveLength(8)
    expect(wrapper.get('[data-testid="flight-action-strip"]').text()).toContain('跃迁')
  })

  it('uses authored space, ship, and HUD texture assets in the cockpit', async () => {
    writeEntrySession({ callsign: '寒潮航迹', characterId: 'char-scout-01' })
    const { wrapper } = await mountFlow('/game')
    await flushPromises()

    expect(wrapper.get('[data-testid="local-space-backdrop"]').attributes('src')).toContain('sky-belt-asteroid-field.webp')
    expect(wrapper.get('[data-testid="flight-ship-portrait"]').attributes('src')).toContain('ship-starter-yaohuan-portrait.webp')
    expect(wrapper.findAll('[data-testid="flight-hud-icon"]')).toHaveLength(3)
  })

  it('opens the ship command and fills each fitting slot with the generated module atlas', async () => {
    writeEntrySession({ callsign: '寒潮航迹', characterId: 'char-scout-01' })
    const { wrapper } = await mountFlow('/game')
    await flushPromises()

    await wrapper.get('[data-testid="command-nav-ships"]').trigger('click')

    expect(wrapper.get('[data-testid="local-action-msg"]').text()).toContain('舰船')
    const textures = wrapper.findAll('[data-testid="flight-module-texture"]')
    expect(textures).toHaveLength(8)
    expect(textures[0]?.attributes('src')).toContain('module-atlas-v1.png')
  })
})
