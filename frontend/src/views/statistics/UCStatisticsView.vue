<template>
  <div>
    <v-skeleton-loader v-if="loading" type="card, card" />
    <EmptyState v-else-if="!stats" icon="mdi-chart-box-outline" title="Sem estatísticas" text="Não foi possível carregar os dados desta UC." />
    <template v-else>
      <v-row>
        <v-col cols="6" md="3"><StatCard label="Alunos inscritos" :value="stats.totalStudents" icon="mdi-account-school-outline" /></v-col>
        <v-col cols="6" md="3"><StatCard label="Média da UC" :value="formatGrade(stats.averageGrade)" icon="mdi-chart-line" :color="gradeColor(stats.averageGrade)" :hint="`${stats.gradedStudents} alunos com nota`" /></v-col>
        <v-col cols="6" md="3"><StatCard label="Taxa de aprovação" :value="pct(stats.approvalRate)" icon="mdi-check-decagram-outline" color="success" hint="Média ponderada ≥ 9,5" /></v-col>
        <v-col cols="6" md="3"><StatCard label="Entregas" :value="stats.totalSubmissions" icon="mdi-tray-full" color="accent" :hint="`${stats.totalEvaluations} avaliações`" /></v-col>
      </v-row>

      <v-row class="mt-1">
        <v-col cols="12" lg="7">
          <v-card class="h-100">
            <v-card-title class="pt-4 px-5">Média por avaliação</v-card-title>
            <v-card-text>
              <EmptyState v-if="!stats.evaluationAverages.length" icon="mdi-clipboard-outline" title="Ainda não há avaliações" />
              <div v-for="e in stats.evaluationAverages" :key="e.evaluationId" class="mb-4">
                <div class="d-flex justify-space-between text-body-2 mb-1">
                  <span>
                    <span class="font-weight-medium">{{ e.evaluationTitle }}</span>
                    <span class="text-medium-emphasis"> · {{ evaluationTypeLabel(e.evaluationType) }} · {{ e.weight }}%</span>
                  </span>
                  <span class="font-weight-bold" :class="`text-${gradeColor(e.average)}`">{{ formatGrade(e.average) }}</span>
                </div>
                <v-progress-linear :model-value="e.average ? (e.average / 20) * 100 : 0" :color="gradeColor(e.average)" bg-color="surface-variant" bg-opacity="1" height="10" rounded />
                <div class="text-caption text-medium-emphasis mt-1">{{ e.graded }} de {{ stats.totalStudents }} alunos com nota</div>
              </div>
            </v-card-text>
          </v-card>
        </v-col>
        <v-col cols="12" lg="5">
          <v-card class="h-100">
            <v-card-title class="pt-4 px-5">Revisões de nota</v-card-title>
            <v-card-text>
              <div class="d-flex align-center ga-6 mb-6">
                <v-progress-circular :model-value="stats.reviewStatistics.approvalPercentage ?? 0" size="96" width="10" color="success">
                  <span class="text-h6 font-weight-bold">{{ pct(stats.reviewStatistics.approvalPercentage) }}</span>
                </v-progress-circular>
                <div class="text-body-2 text-medium-emphasis">dos pedidos decididos foram aceites</div>
              </div>
              <div v-for="r in reviewRows" :key="r.label" class="d-flex align-center justify-space-between py-2 review-row">
                <span class="d-flex align-center ga-2"><v-badge dot inline :color="r.color" />{{ r.label }}</span>
                <span class="font-weight-medium">{{ r.value }}</span>
              </div>
            </v-card-text>
          </v-card>
        </v-col>
      </v-row>

      <v-card class="mt-6">
        <v-card-title class="pt-4 px-5">Distribuição de notas</v-card-title>
        <v-card-text>
          <EmptyState v-if="!stats.gradeDistributions.length" icon="mdi-chart-bar" title="Sem dados" />
          <v-row>
            <v-col v-for="d in stats.gradeDistributions" :key="d.evaluationId" cols="12" sm="6" lg="4">
              <div class="text-body-2 font-weight-medium mb-3">{{ d.evaluationTitle }}</div>
              <div class="histogram">
                <div v-for="(count, range) in d.gradeRanges" :key="range" class="bar-col">
                  <div class="bar-value">{{ count }}</div>
                  <div class="bar" :class="`bar--${barColor(String(range))}`" :style="{ height: barHeight(count, d.gradeRanges) }" />
                  <div class="bar-label">{{ range }}</div>
                </div>
              </div>
            </v-col>
          </v-row>
        </v-card-text>
      </v-card>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import RemoteService from '@/services/RemoteService'
import StatCard from '@/components/StatCard.vue'
import EmptyState from '@/components/EmptyState.vue'
import { evaluationTypeLabel, formatGrade, gradeColor } from '@/services/format'

const props = defineProps<{ ucId?: number | string }>()
const route = useRoute()
const id = computed(() => Number(props.ucId ?? route.params.id))

const loading = ref(true)
const stats = ref<any>(null)

const pct = (v?: number | null) => (v == null ? '—' : `${Math.round(v)}%`)
const reviewRows = computed(() => {
  const r = stats.value?.reviewStatistics ?? {}
  return [
    { label: 'Total de pedidos', value: r.totalReviews ?? 0, color: 'secondary' },
    { label: 'Aceites', value: r.approvedReviews ?? 0, color: 'success' },
    { label: 'Por analisar', value: r.pendingReviews ?? 0, color: 'warning' },
    { label: 'Rejeitados', value: r.rejectedReviews ?? 0, color: 'error' }
  ]
})
const barHeight = (count: number, all: Record<string, number>) => {
  const max = Math.max(1, ...Object.values(all))
  return `${Math.max(4, (count / max) * 100)}%`
}
const barColor = (range: string) => (range.startsWith('0') || range.startsWith('5') ? 'low' : range.startsWith('10') ? 'mid' : 'high')

watch(
  id,
  async (v) => {
    if (!v) return
    loading.value = true
    try {
      stats.value = await RemoteService.getUCStatistics(v)
    } catch {
      stats.value = null
    } finally {
      loading.value = false
    }
  },
  { immediate: true }
)
</script>

<style scoped>
.review-row + .review-row {
  border-top: 1px solid rgba(var(--v-border-color), var(--v-border-opacity));
}
.histogram {
  display: flex;
  align-items: flex-end;
  gap: 10px;
  height: 160px;
  padding: 0 4px;
}
.bar-col {
  flex: 1;
  height: 100%;
  display: flex;
  flex-direction: column;
  justify-content: flex-end;
  align-items: center;
}
.bar {
  width: 100%;
  border-radius: 8px 8px 3px 3px;
  transition: height 0.4s ease;
}
.bar--low { background: rgba(var(--v-theme-error), 0.75); }
.bar--mid { background: rgba(var(--v-theme-primary), 0.75); }
.bar--high { background: rgba(var(--v-theme-success), 0.8); }
.bar-value {
  font-size: 0.8rem;
  font-weight: 600;
  margin-bottom: 4px;
}
.bar-label {
  font-size: 0.72rem;
  color: rgb(var(--v-theme-muted));
  margin-top: 6px;
}
</style>
