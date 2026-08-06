<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'

import ParticleReveal from '../../components/canvasui/ParticleReveal/ParticleReveal.vue'
import EffectShell from './EffectShell.vue'
import { writeEntrySession } from './session'

const router = useRouter()
const callsign = ref('')
const errorKey = ref<string | null>(null)

function submit(): void {
  const trimmed = callsign.value.trim()
  if (trimmed.length < 2 || trimmed.length > 24) {
    errorKey.value = 'entry.login.errorCallsign'
    return
  }
  errorKey.value = null
  writeEntrySession({ callsign: trimmed, characterId: null })
  void router.push({ name: 'characters' })
}
</script>

<template>
  <main class="entry-page" data-testid="login-page">
    <div class="entry-frame">
      <section class="entry-hero">
        <p class="entry-kicker">{{ $t('entry.login.kicker') }}</p>
        <h1 class="entry-brand" data-testid="brand-title">{{ $t('app.title') }}</h1>
        <p class="entry-lead">{{ $t('entry.login.lead') }}</p>
        <p class="entry-hint entry-hint--motion">{{ $t('entry.login.motionHint') }}</p>
      </section>

      <EffectShell>
        <template #effect>
          <ParticleReveal
            class="entry-effect entry-effect--panel"
            :radius="360"
            :softness="0.7"
            :scatter="16"
            :aberration="14"
            :bend="22"
            background="#070B14"
          >
            <form class="entry-form entry-panel" @submit.prevent="submit">
              <label class="entry-label" for="callsign">{{ $t('entry.login.callsignLabel') }}</label>
              <input
                id="callsign"
                v-model="callsign"
                class="entry-input"
                data-testid="callsign-input"
                autocomplete="username"
                maxlength="24"
                :placeholder="$t('entry.login.callsignPlaceholder')"
              />
              <p v-if="errorKey" class="entry-error" data-testid="login-error">{{ $t(errorKey) }}</p>
              <button class="entry-cta" type="submit" data-testid="login-submit">
                {{ $t('entry.login.submit') }}
              </button>
              <p class="entry-hint">{{ $t('entry.login.localHint') }}</p>
            </form>
          </ParticleReveal>
        </template>
        <template #plain>
          <form class="entry-form entry-panel" @submit.prevent="submit">
            <label class="entry-label" for="callsign-plain">{{ $t('entry.login.callsignLabel') }}</label>
            <input
              id="callsign-plain"
              v-model="callsign"
              class="entry-input"
              data-testid="callsign-input"
              autocomplete="username"
              maxlength="24"
              :placeholder="$t('entry.login.callsignPlaceholder')"
            />
            <p v-if="errorKey" class="entry-error" data-testid="login-error">{{ $t(errorKey) }}</p>
            <button class="entry-cta" type="submit" data-testid="login-submit">
              {{ $t('entry.login.submit') }}
            </button>
            <p class="entry-hint">{{ $t('entry.login.localHint') }}</p>
          </form>
        </template>
      </EffectShell>
    </div>
  </main>
</template>
