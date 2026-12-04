<template>
  <div>
    <PageHeader title="Painel" :subtitle="userStore.user?.name" />

    <div v-if="nextDeadline" class="deadline mb-5" :class="{ 'deadline--urgent': deadlineUrgent }">
      <v-icon :icon="nextDeadline.type === 'PROJETO' ? 'mdi-clock-alert-outline' : 'mdi-calendar-alert'" size="22" />
      <div class="deadline__text">
        <strong>{{ nextDeadline.type === 'PROJETO' ? 'Próxima entrega' : 'Próximo teste' }}:</strong>
        {{ nextDeadline.title }} <span class="text-medium-emphasis">({{ nextDeadline.ucCode ?? nextDeadline.ucName }})</span>
        · {{ formatDateTime(nextDeadline.dateTime) }}
      </div>
      <div class="deadline__count mono">{{ countdown }}</div>
      <v-btn v-if="nextDeadline.type === 'PROJETO'" size="small" color="primary" variant="flat" to="/submissions">Entregar</v-btn>
    </div>

    <v-row>
      <v-col cols="6" lg="3">
        <StatCard label="Média global" :value="formatGrade(average)" icon="mdi-chart-line" :color="gradeColor(average)" hint="Ponderada por ECTS" :loading="loading" />
      </v-col>
      <v-col cols="6" lg="3">
        <StatCard label="Unidades curriculares" :value="ucs.length" icon="mdi-book-open-page-variant-outline" color="info" to="/ucs" :loading="loading" />
      </v-col>
      <v-col cols="6" lg="3">
        <StatCard label="Próximas avaliações" :value="upcoming.length" icon="mdi-calendar-clock-outline" color="warning" to="/calendar" :loading="loading" />
      </v-col>
      <v-col cols="6" lg="3">
        <StatCard label="Avaliações com nota" :value="`${graded.length}/${evaluations.length}`" icon="mdi-check-decagram-outline" color="success" :loading="loading" />
      </v-col>
    </v-row>

    <v-row class="mt-1">
      <v-col cols="12" lg="7">
        <v-card class="h-100">
          <v-card-title class="d-flex align-center pt-4 px-5">
            Próximas avaliações
            <v-spacer />
            <v-btn variant="text" size="small" to="/calendar" append-icon="mdi-arrow-right">Calendário</v-btn>
          </v-card-title>
          <v-card-text class="pt-1">
            <v-skeleton-loader v-if="loading" type="list-item-two-line@3" />
            <EmptyState v-else-if="!upcoming.length" icon="mdi-calendar-blank-outline" title="Sem avaliações marcadas" text="Quando houver testes ou entregas, aparecem aqui." />
            <v-list v-else lines="two" class="py-0">
              <v-list-item v-for="e in upcoming.slice(0, 6)" :key="e.id" class="px-2" rounded="lg"
                :to="e.type === 'PROJETO' ? '/submissions' : `/ucs/${e.ucId}`">
                <template #prepend>
                  <div class="date-badge mr-4">
                    <div class="date-day">{{ new Date(e.dateTime).getDate() }}</div>
                    <div class="date-month">{{ monthShort(e.dateTime) }}</div>
                  </div>
                </template>
                <v-list-item-title class="font-weight-medium">{{ e.title }}</v-list-item-title>
                <v-list-item-subtitle>{{ e.ucName }} · {{ formatDateTime(e.dateTime) }}</v-list-item-subtitle>
                <template #append>
                  <div class="text-right">
                    <v-chip size="small" :color="e.type === 'PROJETO' ? 'accent' : 'info'" variant="tonal" :prepend-icon="evaluationTypeIcon(e.type)">
                      {{ evaluationTypeLabel(e.type) }}
                    </v-chip>
                    <div class="text-caption text-medium-emphasis mt-1">{{ relativeTime(e.dateTime) }}</div>
                  </div>
                </template>
              </v-list-item>
            </v-list>
          </v-card-text>
        </v-card>
      </v-col>

      <v-col cols="12" lg="5">
        <v-card class="h-100">
          <v-card-title class="pt-4 px-5">Média por UC</v-card-title>
          <v-card-text>
            <v-skeleton-loader v-if="loading" type="list-item@4" />
            <EmptyState v-else-if="!ucs.length" icon="mdi-book-off-outline" title="Sem inscrições" text="Ainda não está inscrito em nenhuma UC." />
            <div v-for="uc in ucRows" v-else :key="uc.id" class="mb-4">
              <div class="d-flex justify-space-between align-center mb-1">
                <router-link :to="`/ucs/${uc.id}`" class="text-body-2 font-weight-medium text-high-emphasis">{{ uc.name }}</router-link>
                <span class="text-body-2 font-weight-bold" :class="`text-${gradeColor(uc.avg)}`">{{ formatGrade(uc.avg) }}</span>
              </div>
              <v-progress-linear :model-value="uc.avg ? (uc.avg / 20) * 100 : 0" :color="gradeColor(uc.avg)" bg-color="surface-variant" bg-opacity="1" rounded height="8" />
              <div class="text-caption text-medium-emphasis mt-1">{{ uc.code }} · {{ uc.ects }} ECTS · {{ uc.gradedCount }}/{{ uc.total }} avaliações com nota</div>
            </div>
          </v-card-text>
        </v-card>
      </v-col>
    </v-row>

    <v-card class="mt-6">
      <v-card-title class="pt-4 px-5 d-flex align-center">
        Notas
        <v-spacer />
        <v-btn variant="text" size="small" to="/revision" prepend-icon="mdi-file-document-edit-outline">Pedir revisão</v-btn>
      </v-card-title>
      <v-data-table
        :headers="headers"
        :items="graded"
        :loading="loading"
        density="comfortable"
        items-per-page="10"
        no-data-text="Ainda não tem notas lançadas."
        loading-text="A carregar…"
      >
        <template #[`item.type`]="{ item }">
          <v-chip size="small" variant="tonal" :color="item.type === 'PROJETO' ? 'accent' : 'info'">{{ evaluationTypeLabel(item.type) }}</v-chip>
        </template>
        <template #[`item.dateTime`]="{ item }">{{ formatDate(item.dateTime) }}</template>
        <template #[`item.weight`]="{ item }">{{ item.weight }}%</template>
        <template #[`item.grade`]="{ item }">
          <v-chip :color="gradeColor(item.grade)" variant="flat" size="small" class="font-weight-bold">{{ formatGrade(item.grade) }}</v-chip>
          <v-tooltip v-if="item.revisionGrade != null" location="top">
            <template #activator="{ props }"><v-icon v-bind="props" icon="mdi-file-document-edit-outline" size="16" class="ml-1 text-medium-emphasis" /></template>
            Original {{ formatGrade(item.originalGrade) }} · Revisão {{ formatGrade(item.revisionGrade) }}
          </v-tooltip>
        </template>
      </v-data-table>
    </v-card>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import RemoteService from '@/services/RemoteService'
import { useUserStore } from '@/stores/user'
import PageHeader from '@/components/PageHeader.vue'
import StatCard from '@/components/StatCard.vue'
import EmptyState from '@/components/EmptyState.vue'
import { evaluationTypeIcon, evaluationTypeLabel, formatDate, formatDateTime, formatGrade, gradeColor, relativeTime } from '@/services/format'

const userStore = useUserStore()
const loading = ref(true)
const ucs = ref<any[]>([])
const evaluations = ref<any[]>([])
const average = ref<number | null>(null)

const headers = [
  { title: 'Avaliação', key: 'title' },
  { title: 'UC', key: 'ucName' },
  { title: 'Tipo', key: 'type' },
  { title: 'Data', key: 'dateTime' },
  { title: 'Peso', key: 'weight', align: 'end' as const },
  { title: 'Nota', key: 'grade', align: 'end' as const }
]

const monthShort = (d: string) => new Intl.DateTimeFormat('pt-PT', { month: 'short' }).format(new Date(d)).replace('.', '')

const now = ref(Date.now())
const tick = window.setInterval(() => (now.value = Date.now()), 30_000)
onUnmounted(() => window.clearInterval(tick))

/** Aviso no topo quando há uma avaliação nos próximos 7 dias. */
const nextDeadline = computed(() => {
  const e = upcoming.value[0]
  return e && +new Date(e.dateTime) - now.value < 7 * 86400000 ? e : null
})
const deadlineUrgent = computed(() => !!nextDeadline.value && +new Date(nextDeadline.value.dateTime) - now.value < 48 * 3600000)
const countdown = computed(() => {
  if (!nextDeadline.value) return ''
  const ms = Math.max(0, +new Date(nextDeadline.value.dateTime) - now.value)
  const d = Math.floor(ms / 86400000)
  const h = Math.floor((ms % 86400000) / 3600000)
  const m = Math.floor((ms % 3600000) / 60000)
  return d ? `${d}d ${h}h` : `${h}h ${String(m).padStart(2, '0')}m`
})

const upcoming = computed(() =>
  evaluations.value.filter((e) => e.dateTime && new Date(e.dateTime) >= new Date()).sort((a, b) => +new Date(a.dateTime) - +new Date(b.dateTime))
)
const graded = computed(() => evaluations.value.filter((e) => e.grade != null))

const ucRows = computed(() =>
  ucs.value.map((uc) => {
    const evs = evaluations.value.filter((e) => e.ucId === uc.id)
    const withGrade = evs.filter((e) => e.grade != null && e.weight > 0)
    const w = withGrade.reduce((s, e) => s + e.weight, 0)
    const avg = w ? withGrade.reduce((s, e) => s + e.grade * e.weight, 0) / w : null
    return { ...uc, avg, gradedCount: evs.filter((e) => e.grade != null).length, total: evs.length }
  })
)

onMounted(async () => {
  const id = userStore.user!.id
  try {
    const [u, e, a] = await Promise.all([
      RemoteService.getMyUCs(),
      RemoteService.getEvaluationsWithGrades(id),
      RemoteService.getStudentAverage(id)
    ])
    ucs.value = u as any[]
    evaluations.value = e
    average.value = a || null
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.deadline {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  padding: 12px 16px;
  border-radius: 8px;
  border: 1px solid rgba(var(--v-theme-primary), 0.25);
  background: rgba(var(--v-theme-primary), 0.06);
  color: rgb(var(--v-theme-primary));
  font-size: 0.9rem;
}
.deadline--urgent {
  border-color: rgba(var(--v-theme-warning), 0.4);
  background: rgba(var(--v-theme-warning), 0.08);
  color: rgb(var(--v-theme-warning));
}
.deadline__text {
  flex: 1;
  min-width: 200px;
  color: rgb(var(--v-theme-on-background));
}
.deadline__count {
  font-size: 1rem !important;
  font-weight: 500;
}
.date-badge {
  width: 46px;
  height: 50px;
  border-radius: 10px;
  border: var(--hairline);
  background: rgb(var(--v-theme-background));
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  line-height: 1;
}
.date-day {
  font-size: 1.1rem;
  font-weight: 600;
}
.date-month {
  font-size: 0.7rem;
  text-transform: uppercase;
  margin-top: 3px;
  font-weight: 500;
  letter-spacing: 0.06em;
  color: rgb(var(--v-theme-primary));
}
</style>
