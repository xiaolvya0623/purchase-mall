import { computed, onBeforeUnmount, ref } from 'vue'

export function useCountdown(startTime: string | number, endTime: string | number) {
  const now = ref(Date.now())
  let timer: number | null = null
  const start = new Date(startTime).getTime()
  const end = new Date(endTime).getTime()
  timer = window.setInterval(() => {
    now.value = Date.now()
  }, 1000)
  onBeforeUnmount(() => {
    if (timer) clearInterval(timer)
  })

  const before = computed(() => Math.max(0, start - now.value))
  const during = computed(() => Math.max(0, Math.min(end, now.value) - start))
  const after = computed(() => Math.max(0, end - now.value))

  const phase = computed<'not-started' | 'ongoing' | 'ended'>(() => {
    if (now.value < start) return 'not-started'
    if (now.value < end) return 'ongoing'
    return 'ended'
  })

  function fmt(ms: number) {
    const s = Math.max(0, Math.floor(ms / 1000))
    const d = Math.floor(s / 86400)
    const h = Math.floor((s % 86400) / 3600)
    const m = Math.floor((s % 3600) / 60)
    const ss = s % 60
    const pad = (n: number) => n.toString().padStart(2, '0')
    return { d, h, m, ss, text: `${d ? d + '天 ' : ''}${pad(h)}:${pad(m)}:${pad(ss)}` }
  }

  return {
    phase,
    before,
    during,
    after,
    fmtBefore: computed(() => fmt(before.value)),
    fmtAfter: computed(() => fmt(after.value)),
  }
}
