const dateFmt = new Intl.DateTimeFormat('pt-PT', { day: '2-digit', month: 'short', year: 'numeric' })
const dateTimeFmt = new Intl.DateTimeFormat('pt-PT', { day: '2-digit', month: 'short', hour: '2-digit', minute: '2-digit' })
const rtf = new Intl.RelativeTimeFormat('pt-PT', { numeric: 'auto' })

export const formatDate = (d?: string | Date | null) => (d ? dateFmt.format(new Date(d)) : '—')
export const formatDateTime = (d?: string | Date | null) => (d ? dateTimeFmt.format(new Date(d)) : '—')

export function relativeTime(d?: string | Date | null): string {
  if (!d) return '—'
  const diff = new Date(d).getTime() - Date.now()
  const abs = Math.abs(diff)
  const units: [Intl.RelativeTimeFormatUnit, number][] = [
    ['day', 86_400_000],
    ['hour', 3_600_000],
    ['minute', 60_000]
  ]
  for (const [unit, ms] of units) if (abs >= ms) return rtf.format(Math.round(diff / ms), unit)
  return 'agora'
}

export const formatGrade = (g?: number | null) =>
  g === null || g === undefined ? '—' : (Math.round(g * 10) / 10).toLocaleString('pt-PT', { maximumFractionDigits: 1 })

export const gradeColor = (g?: number | null) =>
  g === null || g === undefined ? 'secondary' : g >= 9.5 ? (g >= 16 ? 'success' : 'primary') : 'error'

export const formatSize = (bytes?: number | null) => {
  if (!bytes) return ''
  const u = ['B', 'KB', 'MB', 'GB']
  let i = 0
  let n = bytes
  while (n >= 1024 && i < u.length - 1) { n /= 1024; i++ }
  return `${n.toFixed(i ? 1 : 0)} ${u[i]}`
}

export const evaluationTypeLabel = (t?: string) => (t === 'PROJETO' ? 'Projeto' : t === 'TESTE' ? 'Teste' : t ?? '')
export const evaluationTypeIcon = (t?: string) => (t === 'PROJETO' ? 'mdi-folder-zip-outline' : 'mdi-file-document-outline')

