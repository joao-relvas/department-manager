import { BRAND } from '@/brand'

function download(name: string, content: string, type: string) {
  const url = URL.createObjectURL(new Blob([content], { type }))
  const a = Object.assign(document.createElement('a'), { href: url, download: name })
  document.body.appendChild(a)
  a.click()
  a.remove()
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}

/* ---------- iCalendar (.ics) ---------- */

const icsDate = (d: Date) => d.toISOString().replace(/[-:]/g, '').replace(/\.\d{3}/, '')
const icsText = (s: string) => s.replace(/\\/g, '\\\\').replace(/\n/g, '\\n').replace(/[,;]/g, (m) => '\\' + m)
/** Linhas com mais de 75 octetos têm de ser dobradas (RFC 5545). */
const enc = new TextEncoder()
function fold(line: string) {
  const out: string[] = []
  let cur = ''
  for (const ch of line) {
    if (enc.encode(cur + ch).length > (out.length ? 74 : 75)) {
      out.push(cur)
      cur = ''
    }
    cur += ch
  }
  out.push(cur)
  return out.join('\r\n ')
}

export interface CalendarEvent {
  id: number | string
  title: string
  type?: string
  dateTime: string
  ucCode?: string
  ucName?: string
  notes?: string | null
}

/**
 * Exporta avaliações para um ficheiro .ics que abre no Google Calendar, Outlook ou Apple Calendar.
 * Testes ficam com 2h de duração; entregas de projeto ficam como prazo (30 min antes da hora limite).
 */
export function exportCalendar(events: CalendarEvent[], filename = 'avaliacoes.ics') {
  const stamp = icsDate(new Date())
  const lines = ['BEGIN:VCALENDAR', 'VERSION:2.0', `PRODID:-//${BRAND.name}//PT`, 'CALSCALE:GREGORIAN', `X-WR-CALNAME:${icsText(BRAND.name)} — avaliações`]
  for (const e of events) {
    const at = new Date(e.dateTime)
    const isProject = e.type === 'PROJETO'
    const start = isProject ? new Date(at.getTime() - 30 * 60000) : at
    const end = isProject ? at : new Date(at.getTime() + 2 * 3600000)
    const summary = `${e.ucCode ? e.ucCode + ' · ' : ''}${isProject ? 'Entrega: ' : ''}${e.title}`
    const desc = [e.ucName, e.notes].filter(Boolean).join('\n')
    lines.push(
      'BEGIN:VEVENT',
      `UID:evaluation-${e.id}@${BRAND.short.toLowerCase()}`,
      `DTSTAMP:${stamp}`,
      `DTSTART:${icsDate(start)}`,
      `DTEND:${icsDate(end)}`,
      fold(`SUMMARY:${icsText(summary)}`),
      ...(desc ? [fold(`DESCRIPTION:${icsText(desc)}`)] : []),
      'BEGIN:VALARM',
      'ACTION:DISPLAY',
      `DESCRIPTION:${icsText(summary)}`,
      `TRIGGER:${isProject ? '-P1D' : '-P2D'}`,
      'END:VALARM',
      'END:VEVENT'
    )
  }
  lines.push('END:VCALENDAR')
  download(filename, lines.join('\r\n'), 'text/calendar;charset=utf-8')
}

/* ---------- CSV (abre diretamente no Excel em PT) ---------- */

export function exportCsv(filename: string, headers: string[], rows: (string | number | null | undefined)[][]) {
  const cell = (v: string | number | null | undefined) => {
    if (v === null || v === undefined) return ''
    const s = typeof v === 'number' ? String(v).replace('.', ',') : v
    return /[";\n]/.test(s) ? `"${s.replace(/"/g, '""')}"` : s
  }
  // Excel em português usa ";" como separador; o BOM garante os acentos.
  const body = [headers, ...rows].map((r) => r.map(cell).join(';')).join('\r\n')
  download(filename, '\ufeff' + body, 'text/csv;charset=utf-8')
}
