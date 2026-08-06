import { onMounted, onUnmounted, ref, type Ref } from 'vue'

function readReducedMotionPreference(): boolean {
  if (typeof window === 'undefined' || typeof window.matchMedia !== 'function') {
    return false
  }
  return window.matchMedia('(prefers-reduced-motion: reduce)').matches
}

/** 尊重系统「减少动态效果」；局外 Canvas UI 在此为 true 时不得挂载。 */
export function usePrefersReducedMotion(): Ref<boolean> {
  const reduced = ref(readReducedMotionPreference())
  let media: MediaQueryList | null = null

  const sync = () => {
    reduced.value = Boolean(media?.matches)
  }

  onMounted(() => {
    if (typeof window === 'undefined' || typeof window.matchMedia !== 'function') {
      return
    }
    media = window.matchMedia('(prefers-reduced-motion: reduce)')
    sync()
    media.addEventListener('change', sync)
  })

  onUnmounted(() => {
    media?.removeEventListener('change', sync)
  })

  return reduced
}
