<template>
  <div>
    <PageHeader title="Calendário" subtitle="Testes e prazos de entrega das suas unidades curriculares">
      <template #actions>
        <v-menu>
          <template #activator="{ props }">
            <v-btn v-bind="props" variant="outlined" prepend-icon="mdi-calendar-export-outline" :disabled="!events.length">Exportar</v-btn>
          </template>
          <v-list density="compact" min-width="260">
            <v-list-item title="Avaliações futuras" subtitle="Ficheiro .ics" @click="exportIcs(true)" />
            <v-list-item title="Todas as avaliações" subtitle="Ficheiro .ics" @click="exportIcs(false)" />
            <v-divider class="my-1" />
            <div class="px-4 py-2 text-caption text-medium-emphasis" style="max-width: 280px">
              Importe o ficheiro no Google Calendar, Outlook ou Apple Calendar. Inclui lembretes antes de cada prazo.
            </div>
          </v-list>
        </v-menu>
        <v-divider vertical class="mx-1" />
        <v-btn variant="outlined" @click="goToday">Hoje</v-btn>
        <v-btn icon="mdi-chevron-left" variant="text" @click="shift(-1)" />
        <div class="text-subtitle-1 font-weight-medium month-label">{{ monthLabel }}</div>
        <v-btn icon="mdi-chevron-right" variant="text" @click="shift(1)" />
      </template>
    </PageHeader>

    <v-row>
      <v-col cols="12" lg="9">
        <v-card>
          <div class="cal-grid cal-head">
            <div v-for="d in weekDays" :key="d" class="cal-head-cell">{{ d }}</div>
          </div>
          <div class="cal-grid">
            <div
              v-for="day in days"
              :key="day.key"
              class="cal-cell"
              :class="{ 'cal-cell--other': !day.inMonth, 'cal-cell--today': day.isToday, 'cal-cell--selected': day.key === selectedKey }"
              @click="selectedKey = day.key"
            >
              <div class="cal-day">{{ day.date.getDate() }}</div>
              <div
                v-for="e in day.events.slice(0, 3)"
                :key="e.id"
                class="cal-event"
                :class="e.type === 'PROJETO' ? 'cal-event--proj' : 'cal-event--test'"
                :title="`${e.ucCode} · ${e.title}`"
              >
                <span class="cal-time">{{ time(e.dateTime) }}</span> {{ e.ucCode }} · {{ e.title }}
              </div>
              <div v-if="day.events.length > 3" class="text-caption text-medium-emphasis pl-1">+{{ day.events.length - 3 }}</div>
            </div>
          </div>
        </v-card>
        <div class="d-flex ga-4 mt-3 text-caption text-medium-emphasis">
          <span class="d-flex align-center ga-1"><span class="legend legend--test" /> Teste</span>
          <span class="d-flex align-center ga-1"><span class="legend legend--proj" /> Prazo de projeto</span>
        </div>
      </v-col>

      <v-col cols="12" lg="3">
        <v-card class="h-100">
          <v-card-title class="pt-4 px-5 first-cap">{{ selectedLabel }}</v-card-title>
          <v-card-text>
            <EmptyState v-if="!selectedEvents.length" icon="mdi-calendar-blank-outline" title="Sem avaliações neste dia" />
            <div v-for="e in selectedEvents" :key="e.id" class="day-item">
              <v-chip size="x-small" :color="e.type === 'PROJETO' ? 'accent' : 'info'" variant="tonal" class="mb-1">{{ evaluationTypeLabel(e.type) }}</v-chip>
              <div class="font-weight-medium">{{ e.title }}</div>
              <div class="text-caption text-medium-emphasis">{{ e.ucName }} · {{ time(e.dateTime) }} · peso {{ e.weight }}%</div>
              <div v-if="e.notes" class="text-body-2 mt-1">{{ e.notes }}</div>
              <v-btn size="small" variant="text" class="mt-1 ml-n3" :to="e.type === 'PROJETO' ? '/submissions' : `/ucs/${e.ucId}`" append-icon="mdi-arrow-right">Abrir</v-btn>
            </div>
          </v-card-text>
        </v-card>
      </v-col>
    </v-row>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import RemoteService from '@/services/RemoteService'
import PageHeader from '@/components/PageHeader.vue'
import EmptyState from '@/components/EmptyState.vue'
import { evaluationTypeLabel } from '@/services/format'
import { exportCalendar } from '@/services/exporters'
import { notify } from '@/services/notify'

const events = ref<any[]>([])

function exportIcs(onlyFuture: boolean) {
  const list = onlyFuture ? events.value.filter((e) => new Date(e.dateTime) >= new Date()) : events.value
  if (!list.length) return notify.info('Não há avaliações para exportar.')
  exportCalendar(list, onlyFuture ? 'avaliacoes-futuras.ics' : 'avaliacoes.ics')
  notify.success(`${list.length} avaliações exportadas.`)
}
const cursor = ref(new Date(new Date().getFullYear(), new Date().getMonth(), 1))
const weekDays = ['Seg', 'Ter', 'Qua', 'Qui', 'Sex', 'Sáb', 'Dom']

// Chave do dia na hora LOCAL (toISOString usaria UTC e trocava o dia perto da meia-noite)
const keyOf = (d: Date) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
const todayKey = keyOf(new Date())
const selectedKey = ref(todayKey)
const time = (d: string) => new Date(d).toLocaleTimeString('pt-PT', { hour: '2-digit', minute: '2-digit' })

const byDay = computed(() => {
  const map: Record<string, any[]> = {}
  for (const e of events.value) {
    if (!e.dateTime) continue
    ;(map[keyOf(new Date(e.dateTime))] ??= []).push(e)
  }
  Object.values(map).forEach((l) => l.sort((a, b) => +new Date(a.dateTime) - +new Date(b.dateTime)))
  return map
})

const days = computed(() => {
  const first = cursor.value
  const offset = (first.getDay() + 6) % 7 // semana começa à segunda
  const start = new Date(first.getFullYear(), first.getMonth(), 1 - offset)
  return Array.from({ length: 42 }, (_, i) => {
    const date = new Date(start.getFullYear(), start.getMonth(), start.getDate() + i)
    const key = keyOf(date)
    return { key, date, inMonth: date.getMonth() === first.getMonth(), isToday: key === todayKey, events: byDay.value[key] ?? [] }
  })
})

const monthLabel = computed(() => new Intl.DateTimeFormat('pt-PT', { month: 'long', year: 'numeric' }).format(cursor.value))
const selectedEvents = computed(() => byDay.value[selectedKey.value] ?? [])
const selectedLabel = computed(() => {
  const [y, m, d] = selectedKey.value.split('-').map(Number)
  return new Intl.DateTimeFormat('pt-PT', { weekday: 'long', day: 'numeric', month: 'long' }).format(new Date(y, m - 1, d))
})

function shift(n: number) {
  cursor.value = new Date(cursor.value.getFullYear(), cursor.value.getMonth() + n, 1)
}
function goToday() {
  const t = new Date()
  cursor.value = new Date(t.getFullYear(), t.getMonth(), 1)
  selectedKey.value = todayKey
}

onMounted(async () => {
  events.value = await RemoteService.getAllEvaluations()
})
</script>

<style scoped>
.month-label {
  min-width: 150px;
  text-align: center;
}
.month-label::first-letter,
.first-cap::first-letter {
  text-transform: uppercase;
}
.cal-grid {
  display: grid;
  grid-template-columns: repeat(7, minmax(0, 1fr));
}
.cal-head {
  border-bottom: 1px solid rgba(var(--v-border-color), var(--v-border-opacity));
}
.cal-head-cell {
  padding: 10px 12px;
  font-size: 0.72rem;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 0.05em;
  color: rgb(var(--v-theme-muted));
}
.cal-cell {
  min-height: 108px;
  padding: 6px;
  border-right: 1px solid rgba(var(--v-border-color), var(--v-border-opacity));
  border-bottom: 1px solid rgba(var(--v-border-color), var(--v-border-opacity));
  cursor: pointer;
  transition: background 0.15s;
  overflow: hidden;
}
.cal-cell:nth-child(7n) { border-right: none; }
.cal-cell:hover { background: rgba(var(--v-theme-primary), 0.04); }
.cal-cell--other { background: rgba(var(--v-theme-on-surface), 0.02); }
.cal-cell--other .cal-day { opacity: 0.4; }
.cal-cell--selected { background: rgba(var(--v-theme-primary), 0.07) !important; }
.cal-day {
  font-size: 0.82rem;
  font-weight: 600;
  width: 26px;
  height: 26px;
  display: grid;
  place-items: center;
  border-radius: 50%;
  margin-bottom: 4px;
}
.cal-cell--today .cal-day {
  background: rgb(var(--v-theme-primary));
  color: white;
}
.cal-event {
  font-size: 0.72rem;
  line-height: 1.3;
  padding: 2px 6px;
  border-radius: 6px;
  margin-bottom: 3px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  border-left: 3px solid;
}
.cal-event--test { background: rgba(var(--v-theme-info), 0.12); border-color: rgb(var(--v-theme-info)); }
.cal-event--proj { background: rgba(var(--v-theme-accent), 0.12); border-color: rgb(var(--v-theme-accent)); }
.cal-time { font-weight: 600; }
.legend { width: 12px; height: 12px; border-radius: 3px; display: inline-block; }
.legend--test { background: rgb(var(--v-theme-info)); }
.legend--proj { background: rgb(var(--v-theme-accent)); }
.day-item {
  padding: 12px 0;
  border-bottom: 1px solid rgba(var(--v-border-color), var(--v-border-opacity));
}
.day-item:last-child { border-bottom: none; }
@media (max-width: 700px) {
  .cal-cell { min-height: 64px; }
  .cal-event { font-size: 0; padding: 0; height: 6px; border-left-width: 0; }
}
</style>
