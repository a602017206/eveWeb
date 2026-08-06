<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'

import Laser from '../../components/canvasui/Laser/Laser.vue'
import EffectShell from './EffectShell.vue'
import { findCharacter, readEntrySession } from './session'

const router = useRouter()
const callsign = ref('')
const characterNameKey = ref('')

const logKeys = [
  'entry.launch.log1',
  'entry.launch.log2',
  'entry.launch.log3',
  'entry.launch.log4',
] as const

const canEnter = computed(() => Boolean(callsign.value && characterNameKey.value))
const characterLabelKey = computed(() => characterNameKey.value || 'app.title')

onMounted(() => {
  const session = readEntrySession()
  if (!session?.characterId) {
    void router.replace({ name: session ? 'characters' : 'login' })
    return
  }
  const character = findCharacter(session.characterId)
  if (!character) {
    void router.replace({ name: 'characters' })
    return
  }
  callsign.value = session.callsign
  characterNameKey.value = character.nameKey
})

function enterUniverse(): void {
  void router.push({ name: 'universe' })
}
</script>

<template>
  <main class="entry-page entry-page--scroll" data-testid="launch-page">
    <div class="entry-frame entry-frame--scroll">
      <header class="entry-header">
        <p class="entry-kicker">{{ $t('entry.launch.kicker') }}</p>
        <h1 class="entry-title">{{ $t('entry.launch.title') }}</h1>
        <p class="entry-lead">
          {{ $t('entry.launch.lead', { callsign, character: $t(characterLabelKey) }) }}
        </p>
      </header>

      <EffectShell>
        <template #effect>
          <Laser
            class="entry-effect entry-effect--panel"
            :speed="0.35"
            :offset="120"
            :color="[0.24, 0.72, 0.63]"
            :width="0.62"
            :reveal="360"
            :heat="1.1"
            :glow="1.6"
          >
            <div class="entry-panel">
              <ol class="launch-log">
                <li v-for="key in logKeys" :key="key" class="launch-log__item">
                  {{ $t(key) }}
                </li>
              </ol>
              <button
                class="entry-cta"
                type="button"
                data-testid="launch-enter"
                :disabled="!canEnter"
                @click="enterUniverse"
              >
                {{ $t('entry.launch.enter') }}
              </button>
            </div>
          </Laser>
        </template>
        <template #plain>
          <div class="entry-panel">
            <ol class="launch-log">
              <li v-for="key in logKeys" :key="key" class="launch-log__item">
                {{ $t(key) }}
              </li>
            </ol>
            <button
              class="entry-cta"
              type="button"
              data-testid="launch-enter"
              :disabled="!canEnter"
              @click="enterUniverse"
            >
              {{ $t('entry.launch.enter') }}
            </button>
          </div>
        </template>
      </EffectShell>
    </div>
  </main>
</template>
