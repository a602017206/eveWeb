<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'

import Clouds from '../../components/canvasui/Clouds/Clouds.vue'
import EffectShell from './EffectShell.vue'
import {
  PLACEHOLDER_CHARACTERS,
  readEntrySession,
  writeEntrySession,
  type EntryCharacter,
} from './session'

const router = useRouter()
const callsign = ref('')
const selectedId = ref<string | null>(null)
const characters = PLACEHOLDER_CHARACTERS

onMounted(() => {
  const session = readEntrySession()
  if (!session) {
    void router.replace({ name: 'login' })
    return
  }
  callsign.value = session.callsign
  selectedId.value = session.characterId
})

function selectCharacter(character: EntryCharacter): void {
  selectedId.value = character.id
}

function continueLaunch(): void {
  if (!selectedId.value) {
    return
  }
  writeEntrySession({ callsign: callsign.value, characterId: selectedId.value })
  void router.push({ name: 'launch' })
}
</script>

<template>
  <main class="entry-page" data-testid="characters-page">
    <div class="entry-frame entry-frame--wide">
      <header class="entry-header">
        <p class="entry-kicker">{{ $t('entry.characters.kicker', { callsign }) }}</p>
        <h1 class="entry-title">{{ $t('entry.characters.title') }}</h1>
        <p class="entry-lead">{{ $t('entry.characters.lead') }}</p>
      </header>

      <EffectShell>
        <template #effect>
          <Clouds
            class="entry-effect entry-effect--panel"
            :cover="0.18"
            :density="2.2"
            :opacity="0.55"
            :speed="0.45"
            :wind="0.7"
            :color="[0.55, 0.68, 0.78]"
          >
            <div class="entry-panel">
              <ul class="character-grid" data-testid="character-list">
                <li v-for="character in characters" :key="character.id">
                  <button
                    type="button"
                    class="character-card"
                    :data-selected="selectedId === character.id ? 'true' : 'false'"
                    :data-testid="`character-${character.id}`"
                    @click="selectCharacter(character)"
                  >
                    <span class="character-name">{{ $t(character.nameKey) }}</span>
                    <span class="character-meta">{{ $t(character.hullKey) }}</span>
                    <span class="character-meta">{{ $t(character.homeSystemKey) }}</span>
                  </button>
                </li>
              </ul>
              <button
                class="entry-cta"
                type="button"
                data-testid="characters-continue"
                :disabled="!selectedId"
                @click="continueLaunch"
              >
                {{ $t('entry.characters.continue') }}
              </button>
            </div>
          </Clouds>
        </template>
        <template #plain>
          <div class="entry-panel">
            <ul class="character-grid" data-testid="character-list">
              <li v-for="character in characters" :key="character.id">
                <button
                  type="button"
                  class="character-card"
                  :data-selected="selectedId === character.id ? 'true' : 'false'"
                  :data-testid="`character-${character.id}`"
                  @click="selectCharacter(character)"
                >
                  <span class="character-name">{{ $t(character.nameKey) }}</span>
                  <span class="character-meta">{{ $t(character.hullKey) }}</span>
                  <span class="character-meta">{{ $t(character.homeSystemKey) }}</span>
                </button>
              </li>
            </ul>
            <button
              class="entry-cta"
              type="button"
              data-testid="characters-continue"
              :disabled="!selectedId"
              @click="continueLaunch"
            >
              {{ $t('entry.characters.continue') }}
            </button>
          </div>
        </template>
      </EffectShell>
    </div>
  </main>
</template>
