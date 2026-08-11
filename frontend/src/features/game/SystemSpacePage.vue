<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { storeToRefs } from 'pinia'

import CombatTimeline from '../combat/CombatTimeline.vue'
import { findCharacter, readEntrySession } from '../entry/session'
import { createLocalSpaceCanvas, type LocalSpaceCanvasApi } from './createLocalSpaceCanvas'
import { itemDisplayName } from './itemDisplayName'
import StarMapModal from './StarMapModal.vue'
import StationShell from './StationShell.vue'
import { useAssetsStore } from '../../stores/assets'
import { useCombatStore } from '../../stores/combat'
import { useIndustryStore } from '../../stores/industry'
import { useLocalSpaceStore } from '../../stores/local-space'
import { useNavigationStore } from '../../stores/navigation'
import { useUniverseStore } from '../../stores/universe'
import { CelestialSeed } from '../../stores/local-space-constants'
import type { Celestial } from '../../api/local-space-types'

const router = useRouter()
const route = useRoute()
const { t, te } = useI18n()
const local = useLocalSpaceStore()
const navigation = useNavigationStore()
const universe = useUniverseStore()
const industry = useIndustryStore()
const combat = useCombatStore()
const assets = useAssetsStore()

const { celestials, state, selectedCelestial, selectedCelestialId, isDocked, busy, errorCode } = storeToRefs(local)
const { fuelUnits } = storeToRefs(navigation)
const { lastResult: combatResult, busy: combatBusy } = storeToRefs(combat)
const { lastMine } = storeToRefs(industry)

const callsign = ref('')
const characterNameKey = ref('')
const mapOpen = ref(false)
const actionMessage = ref<string | null>(null)
const menu = ref<{ celestialId: string; x: number; y: number } | null>(null)
type CommandNavId = 'starmap' | 'ships' | 'industry' | 'planets' | 'social' | 'market' | 'skills'
const activeCommand = ref<CommandNavId>('starmap')
const selectedModule = ref(2)
const stageRef = ref<HTMLElement | null>(null)
const canvasRef = ref<HTMLCanvasElement | null>(null)
let canvasApi: LocalSpaceCanvasApi | null = null
let resizeObserver: ResizeObserver | null = null

const characterLabelKey = computed(() => characterNameKey.value || 'app.title')
const systemName = computed(() => {
  const systemId = state.value?.systemId
  if (!systemId) {
    return '—'
  }
  const found = universe.systems.find((s) => s.systemId === systemId)
  return found ? t(found.nameKey) : systemId
})

function celestialLabel(celestial: Celestial): string {
  if (celestial.kind === 'GATE' && celestial.targetSystemId) {
    const dest = universe.systems.find((s) => s.systemId === celestial.targetSystemId)
    const destName = dest ? t(dest.nameKey) : celestial.targetSystemId
    return t('local.gateTo', { dest: destName })
  }
  return t(celestial.nameKey)
}

const labels = computed(() => {
  const map: Record<string, string> = {}
  for (const celestial of celestials.value) {
    map[celestial.celestialId] = celestialLabel(celestial)
  }
  return map
})

const statusLabel = computed(() => {
  if (!state.value) {
    return '—'
  }
  return t(`local.status.${state.value.status}`)
})

const nearSelected = computed(() => {
  if (!state.value || !selectedCelestial.value) {
    return false
  }
  const dx = state.value.x - selectedCelestial.value.x
  const dy = state.value.y - selectedCelestial.value.y
  return Math.hypot(dx, dy) <= 40
})

const canMine = computed(
  () =>
    !isDocked.value &&
    selectedCelestial.value?.kind === 'BELT' &&
    Boolean(selectedCelestial.value.resourceNodeId) &&
    nearSelected.value,
)

const canFight = computed(
  () => !isDocked.value && selectedCelestial.value?.services.includes('HOSTILES') && nearSelected.value,
)

const canJump = computed(
  () =>
    !isDocked.value &&
    selectedCelestial.value?.kind === 'GATE' &&
    Boolean(selectedCelestial.value.linkId) &&
    nearSelected.value,
)

function activateCommand(command: CommandNavId): void {
  activeCommand.value = command
  if (command === 'starmap') {
    mapOpen.value = true
    return
  }
  actionMessage.value = t(`flightDeck.navMessage.${command}`)
}

function showUtility(utility: 'mail' | 'log' | 'settings'): void {
  actionMessage.value = t(`flightDeck.utilityMessage.${utility}`)
}

function selectObjectGroup(kind: Celestial['kind']): void {
  const target = celestials.value.find((celestial) => celestial.kind === kind)
  if (target) {
    local.selectCelestial(target.celestialId)
  }
}

function selectModule(index: number): void {
  selectedModule.value = index
  actionMessage.value = t('flightDeck.moduleSelected', { slot: index })
}

onMounted(async () => {
  const session = readEntrySession()
  if (!session?.characterId) {
    void router.replace({ name: 'login' })
    return
  }
  const character = findCharacter(session.characterId)
  if (!character) {
    void router.replace({ name: 'characters' })
    return
  }
  callsign.value = session.callsign
  characterNameKey.value = character.nameKey

  if (canvasRef.value && stageRef.value) {
    canvasApi = createLocalSpaceCanvas(
      canvasRef.value,
      (celestialId) => {
        local.selectCelestial(celestialId)
        menu.value = null
      },
      (celestialId, x, y) => {
        local.selectCelestial(celestialId)
        menu.value = { celestialId, x, y }
      },
    )
    resizeObserver = new ResizeObserver((entries) => {
      const entry = entries[0]
      if (!entry || !canvasApi) {
        return
      }
      canvasApi.resize(entry.contentRect.width, entry.contentRect.height)
    })
    resizeObserver.observe(stageRef.value)
    canvasApi.resize(stageRef.value.clientWidth, stageRef.value.clientHeight)
  }

  try {
    await universe.loadFullMap()
    await local.bootstrap(CelestialSeed.HOME_SYSTEM)
    universe.setCenter(local.state?.systemId ?? CelestialSeed.HOME_SYSTEM)
    await navigation.syncLocation(local.state?.systemId ?? CelestialSeed.HOME_SYSTEM)
    await assets.loadCatalog()
  } catch {
    // banners
  }

  if (route.query.map === '1') {
    mapOpen.value = true
  }

  window.addEventListener('click', closeMenu)
})

watch(
  [celestials, state, selectedCelestialId, labels],
  () => {
    canvasApi?.setScene(celestials.value, state.value, selectedCelestialId.value, labels.value)
  },
  { deep: true },
)

onUnmounted(() => {
  resizeObserver?.disconnect()
  canvasApi?.dispose()
  canvasApi = null
  window.removeEventListener('click', closeMenu)
})

function closeMenu(): void {
  menu.value = null
}

async function warp(): Promise<void> {
  menu.value = null
  try {
    await local.warpToSelected()
    actionMessage.value = null
  } catch {
    /* banner */
  }
}

async function dock(): Promise<void> {
  menu.value = null
  try {
    await local.dockSelected()
  } catch {
    /* banner */
  }
}

async function mine(): Promise<void> {
  menu.value = null
  const nodeId = selectedCelestial.value?.resourceNodeId
  if (!nodeId || !nearSelected.value) {
    actionMessage.value = t('local.nearAction')
    return
  }
  try {
    const result = await industry.mineNode({
      ownerId: assets.ownerId,
      nodeId,
      containerId: assets.holdContainer,
    })
    await assets.refreshInventory()
    actionMessage.value = t('local.mineResult', {
      item: itemDisplayName(t, te, result.oreItemId, assets.hulls, assets.modules),
      qty: result.quantity,
    })
  } catch {
    errorCode.value = 'local.error.mine'
  }
}

async function fight(): Promise<void> {
  menu.value = null
  if (!nearSelected.value) {
    actionMessage.value = t('local.nearAction')
    return
  }
  try {
    await combat.runDemo(`belt-fight-${Date.now()}`)
    actionMessage.value = t('local.fightResult')
  } catch {
    errorCode.value = 'local.error.fight'
  }
}

async function jumpGate(): Promise<void> {
  menu.value = null
  const linkId = selectedCelestial.value?.linkId
  if (!linkId || !nearSelected.value) {
    actionMessage.value = t('local.nearAction')
    return
  }
  try {
    const result = await navigation.transitLink(linkId)
    await local.afterSystemTransit(result.toSystemId)
    universe.setCenter(result.toSystemId)
    await universe.loadSector(result.toSystemId, 2)
    actionMessage.value = null
  } catch {
    errorCode.value = 'local.error.jump'
  }
}

async function onTransited(systemId: string): Promise<void> {
  mapOpen.value = false
  try {
    await local.afterSystemTransit(systemId)
    universe.setCenter(systemId)
  } catch {
    /* banner */
  }
}

const menuCelestial = computed(
  () => celestials.value.find((c) => c.celestialId === menu.value?.celestialId) ?? null,
)

const spaceObjects = computed(() => {
  const groups: Array<{ kind: Celestial['kind']; label: string; count: number }> = [
    { kind: 'STATION', label: t('flightDeck.objects.station'), count: 0 },
    { kind: 'STRUCTURE', label: t('flightDeck.objects.structure'), count: 0 },
    { kind: 'PLANET', label: t('flightDeck.objects.planet'), count: 0 },
    { kind: 'BELT', label: t('flightDeck.objects.belt'), count: 0 },
    { kind: 'GATE', label: t('flightDeck.objects.gate'), count: 0 },
  ]
  for (const celestial of celestials.value) {
    const group = groups.find((item) => item.kind === celestial.kind)
    if (group) group.count += 1
  }
  return groups.filter((item) => item.count > 0)
})
</script>

<template>
  <main class="flight-deck" data-testid="game-page">
    <aside class="flight-deck__command-deck" data-testid="game-command-deck">
      <div class="flight-deck__brand">
        <span class="flight-deck__brand-mark">✦</span>
        <div><strong>{{ $t('app.title') }}</strong><small>{{ $t('flightDeck.command') }}</small></div>
      </div>
      <nav class="flight-deck__nav" :aria-label="$t('flightDeck.command')">
        <button class="flight-deck__nav-item" :class="{ 'flight-deck__nav-item--active': activeCommand === 'starmap' }" type="button" data-testid="command-nav-starmap" @click="activateCommand('starmap')"><img class="flight-deck__nav-icon" src="/assets/icons/hud/hud-route.webp" alt="" />{{ $t('flightDeck.nav.starmap') }}</button>
        <button class="flight-deck__nav-item" :class="{ 'flight-deck__nav-item--active': activeCommand === 'ships' }" type="button" data-testid="command-nav-ships" @click="activateCommand('ships')"><img class="flight-deck__nav-icon" src="/assets/icons/hud/hud-cargo.webp" alt="" />{{ $t('flightDeck.nav.ships') }}</button>
        <button class="flight-deck__nav-item" :class="{ 'flight-deck__nav-item--active': activeCommand === 'industry' }" type="button" data-testid="command-nav-industry" @click="activateCommand('industry')"><img class="flight-deck__nav-icon" src="/assets/icons/hud/hud-industry.webp" alt="" />{{ $t('flightDeck.nav.industry') }}</button>
        <button class="flight-deck__nav-item" :class="{ 'flight-deck__nav-item--active': activeCommand === 'planets' }" type="button" data-testid="command-nav-planets" @click="activateCommand('planets')"><img class="flight-deck__nav-icon" src="/assets/icons/hud/hud-structure.webp" alt="" />{{ $t('flightDeck.nav.planets') }}</button>
        <button class="flight-deck__nav-item" :class="{ 'flight-deck__nav-item--active': activeCommand === 'social' }" type="button" data-testid="command-nav-social" @click="activateCommand('social')"><img class="flight-deck__nav-icon" src="/assets/icons/hud/hud-contract.webp" alt="" />{{ $t('flightDeck.nav.social') }}</button>
        <button class="flight-deck__nav-item" :class="{ 'flight-deck__nav-item--active': activeCommand === 'market' }" type="button" data-testid="command-nav-market" @click="activateCommand('market')"><img class="flight-deck__nav-icon" src="/assets/icons/hud/hud-market.webp" alt="" />{{ $t('flightDeck.nav.market') }}</button>
        <button class="flight-deck__nav-item" :class="{ 'flight-deck__nav-item--active': activeCommand === 'skills' }" type="button" data-testid="command-nav-skills" @click="activateCommand('skills')"><img class="flight-deck__nav-icon" src="/assets/icons/hud/hud-heat.webp" alt="" />{{ $t('flightDeck.nav.skills') }}</button>
      </nav>
      <div class="flight-deck__pilot">
        <span class="flight-deck__portrait">{{ callsign.slice(0, 1) || '舰' }}</span>
        <div>
          <strong>{{ callsign }}</strong>
          <small>{{ $t(characterLabelKey) }}</small>
          <span class="flight-deck__pilot-clearance">{{ $t('flightDeck.pilot.clearance') }}</span>
        </div>
      </div>
      <div class="flight-deck__utilities" aria-label="舰桥工具">
        <button type="button" :aria-label="$t('flightDeck.utilities.mail')" @click="showUtility('mail')">✉</button>
        <button type="button" :aria-label="$t('flightDeck.utilities.log')" @click="showUtility('log')">▣</button>
        <button type="button" :aria-label="$t('flightDeck.utilities.settings')" @click="showUtility('settings')">⚙</button>
      </div>
    </aside>

    <section class="flight-deck__workspace">
      <header class="flight-deck__topbar" data-testid="flight-prototype-topbar">
        <div class="flight-deck__system"><span class="flight-deck__eyebrow">{{ $t('local.system') }}</span><h1>{{ systemName }}</h1><small>{{ $t('flightDeck.security', { value: '0.9' }) }} · {{ $t('flightDeck.region') }}</small></div>
        <div class="flight-deck__top-metrics"><div><span>{{ $t('navigation.fuel') }}</span><strong>{{ fuelUnits }}</strong></div><div data-testid="local-status"><span>{{ $t('local.statusLabel') }}</span><strong>{{ statusLabel }}</strong></div></div>
      </header>

      <section ref="stageRef" class="flight-deck__stage" data-testid="local-space-stage">
      <img class="flight-deck__space-backdrop" data-testid="local-space-backdrop" src="/assets/textures/sky/sky-belt-asteroid-field.webp" alt="" />
      <canvas ref="canvasRef" class="game-shell__canvas" data-testid="local-space-canvas" />
      <p v-if="busy" class="universe-stage__banner">{{ $t('local.syncing') }}</p>
      <p v-if="errorCode" class="universe-stage__banner universe-stage__banner--error">{{ $t(errorCode) }}</p>
      <p v-if="actionMessage" class="universe-stage__banner" data-testid="local-action-msg">{{ actionMessage }}</p>

      <div class="flight-deck__object-list" data-testid="game-space-objects">
        <div class="flight-deck__panel-heading"><span>{{ $t('flightDeck.objects.title') }}</span><small>{{ celestials.length }}</small></div>
        <button v-for="item in spaceObjects" :key="item.kind" type="button" class="flight-deck__object-row" @click="selectObjectGroup(item.kind)"><span>{{ item.label }}</span><strong>{{ item.count }}</strong></button>
      </div>

      <div v-if="selectedCelestial" class="flight-deck__selection" data-testid="flight-target-panel">
        <span class="flight-deck__eyebrow">{{ $t('flightDeck.selected') }}</span>
        <strong>{{ celestialLabel(selectedCelestial) }}</strong>
        <span>{{ $t(`local.kind.${selectedCelestial.kind}`) }}</span>
        <span v-if="!nearSelected && !isDocked" class="game-shell__hint">{{ $t('local.nearAction') }}</span>
      </div>

      <div
        v-if="menu && menuCelestial"
        class="game-context-menu"
        data-testid="local-context-menu"
        :style="{ left: `${menu.x}px`, top: `${menu.y}px` }"
        @click.stop
      >
        <button type="button" @click="warp">{{ $t('local.context.warp') }}</button>
        <button
          v-if="menuCelestial.services.includes('DOCKING')"
          type="button"
          :disabled="!nearSelected"
          @click="dock"
        >
          {{ $t('local.context.dock') }}
        </button>
        <button v-if="menuCelestial.kind === 'GATE' && menuCelestial.linkId" type="button" :disabled="!nearSelected" @click="jumpGate">
          {{ $t('local.context.jump') }}
        </button>
        <button v-if="menuCelestial.kind === 'BELT' && menuCelestial.resourceNodeId" type="button" :disabled="!nearSelected" @click="mine">
          {{ $t('local.context.mine') }}
        </button>
        <button v-if="menuCelestial.services.includes('HOSTILES')" type="button" :disabled="!nearSelected" @click="fight">
          {{ $t('local.context.fight') }}
        </button>
      </div>
      </section>

      <footer class="flight-deck__actions" data-testid="flight-action-strip">
      <button class="flight-deck__action" type="button" data-testid="local-warp" :disabled="!selectedCelestial || isDocked" @click="warp">
        {{ $t('local.actions.warp') }}
      </button>
      <button
        class="flight-deck__action"
        type="button"
        data-testid="local-dock"
        :disabled="!selectedCelestial || isDocked || !selectedCelestial.services.includes('DOCKING') || !nearSelected"
        @click="dock"
      >
        {{ $t('local.actions.dock') }}
      </button>
      <button class="flight-deck__action" type="button" data-testid="local-mine" :disabled="!canMine" @click="mine">
        {{ $t('local.actions.mine') }}
      </button>
      <button class="flight-deck__action" type="button" data-testid="local-fight" :disabled="!canFight" @click="fight">
        {{ $t('local.actions.fight') }}
      </button>
      <button class="flight-deck__action" type="button" data-testid="local-jump" :disabled="!canJump" @click="jumpGate">
        {{ $t('local.actions.jump') }}
      </button>
      <button class="flight-deck__action flight-deck__action--accent" type="button" data-testid="open-starmap" @click="mapOpen = true">
        {{ $t('local.actions.starmap') }}
      </button>
      </footer>
    </section>

    <aside class="flight-deck__ship-status" data-testid="game-ship-status">
      <div class="flight-deck__panel-heading"><span>{{ $t('flightDeck.ship.title') }}</span><small>{{ $t('flightDeck.ship.online') }}</small></div>
      <div class="flight-deck__ship-visual">
        <img data-testid="flight-ship-portrait" src="/assets/portraits/ships/ship-starter-yaohuan-portrait.webp" :alt="$t('flightDeck.ship.name')" />
        <i></i><i></i><i></i>
      </div>
      <h2>{{ $t('flightDeck.ship.name') }}</h2><p>{{ $t('flightDeck.ship.class') }}</p>
      <div class="flight-deck__readout"><img data-testid="flight-hud-icon" src="/assets/icons/hud/hud-shield.webp" alt="" /><span>{{ $t('flightDeck.ship.shield') }}</span><strong>100%</strong><i style="--value: 100%"></i></div>
      <div class="flight-deck__readout"><img data-testid="flight-hud-icon" src="/assets/icons/hud/hud-armor.webp" alt="" /><span>{{ $t('flightDeck.ship.armor') }}</span><strong>100%</strong><i style="--value: 100%"></i></div>
      <div class="flight-deck__readout"><img data-testid="flight-hud-icon" src="/assets/icons/hud/hud-capacitor.webp" alt="" /><span>{{ $t('flightDeck.ship.capacitor') }}</span><strong>86%</strong><i style="--value: 86%"></i></div>
      <div class="flight-deck__modules">
        <span>{{ $t('flightDeck.ship.modules') }}</span>
        <div data-testid="flight-module-grid">
          <button
            v-for="index in 8"
            :key="index"
            type="button"
            class="flight-deck__module-slot"
            :class="{ 'is-hot': selectedModule === index }"
            :data-slot="index"
            :style="{ '--column': String((index - 1) % 4), '--row': String(Math.floor((index - 1) / 4)) }"
            @click="selectModule(index)"
          >
            <img data-testid="flight-module-texture" src="/assets/icons/modules/module-atlas-v1.png" alt="" />
          </button>
        </div>
      </div>
    </aside>

    <div v-if="combatResult" class="game-shell__combat">
      <CombatTimeline :result="combatResult" :busy="combatBusy" />
    </div>
    <p v-if="lastMine" class="universe-shell__meta game-shell__mine">
      {{
        $t('local.mineResult', {
          item: itemDisplayName(t, te, lastMine.oreItemId, assets.hulls, assets.modules),
          qty: lastMine.quantity,
        })
      }}
    </p>

    <StationShell v-if="isDocked" @undocked="() => undefined" />
    <StarMapModal v-if="mapOpen" @close="mapOpen = false" @transited="onTransited" />
  </main>
</template>
