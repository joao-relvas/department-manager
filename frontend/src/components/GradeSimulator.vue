<template>
  <v-card>
    <v-card-title class="pt-4 px-5 d-flex align-center flex-wrap ga-2">
      Simulador de nota final
      <v-spacer />
      <span class="text-body-2 text-medium-emphasis mr-1">Objetivo</span>
      <v-btn-toggle v-model="target" mandatory density="compact" variant="outlined" divided color="primary">
        <v-btn v-for="t in targets" :key="t" :value="t" size="small">{{ formatGrade(t) }}</v-btn>
      </v-btn-toggle>
    </v-card-title>

    <v-card-text>
      <div v-if="!totalWeight" class="text-medium-emphasis py-4">As avaliações desta UC ainda não têm pesos definidos.</div>
      <template v-else>
        <div class="sim-summary">
          <div>
            <div class="sim-label">Nota final prevista</div>
            <div class="sim-value" :class="`text-${gradeColor(projected)}`">{{ formatGrade(projected) }}</div>
          </div>
          <div class="sim-divider" />
          <div class="flex-grow-1">
            <div class="sim-label">Para chegar a {{ formatGrade(target) }}</div>
            <div class="sim-msg">{{ needMessage }}</div>
          </div>
        </div>

        <v-progress-linear :model-value="(doneWeight / totalWeight) * 100" height="6" color="primary" class="my-4" />
        <div class="text-caption text-medium-emphasis mb-4">
          {{ Math.round((doneWeight / totalWeight) * 100) }}% da avaliação já tem nota
          <template v-if="totalWeight !== 100"> · os pesos somam {{ totalWeight }}%</template>
        </div>

        <div class="sim-rows">
          <div v-for="e in rows" :key="e.id" class="sim-row">
            <div class="sim-row__name">
              <div class="font-weight-medium text-truncate">{{ e.title }}</div>
              <div class="text-caption text-medium-emphasis">peso {{ e.weight }}%</div>
            </div>
            <template v-if="e.grade != null">
              <div class="sim-row__fixed text-caption text-medium-emphasis">nota lançada</div>
              <div class="sim-row__grade font-weight-semibold">{{ formatGrade(e.grade) }}</div>
            </template>
            <template v-else>
              <v-slider
                v-model="guesses[e.id]"
                :min="0"
                :max="20"
                :step="0.5"
                hide-details
                color="primary"
                track-color="surface-variant"
                class="sim-row__slider"
              />
              <div class="sim-row__grade text-primary font-weight-semibold">{{ formatGrade(guesses[e.id]) }}</div>
            </template>
          </div>
        </div>
        <div v-if="pending.length" class="d-flex justify-end mt-2">
          <v-btn size="small" variant="text" @click="fillNeeded" :disabled="needed == null || needed > 20 || needed <= 0">
            Preencher com o mínimo necessário
          </v-btn>
        </div>
      </template>
    </v-card-text>
  </v-card>
</template>

<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { formatGrade, gradeColor } from '@/services/format'

interface Ev {
  id: number
  title: string
  weight?: number | null
  grade?: number | null
}
const props = defineProps<{ evaluations: Ev[] }>()

const targets = [9.5, 12, 14, 16, 18]
const target = ref(9.5)
const guesses = reactive<Record<number, number>>({})

const rows = computed(() => props.evaluations.filter((e) => (e.weight ?? 0) > 0))
const done = computed(() => rows.value.filter((e) => e.grade != null))
const pending = computed(() => rows.value.filter((e) => e.grade == null))
const totalWeight = computed(() => rows.value.reduce((a, e) => a + (e.weight ?? 0), 0))
const doneWeight = computed(() => done.value.reduce((a, e) => a + (e.weight ?? 0), 0))
const pendingWeight = computed(() => totalWeight.value - doneWeight.value)
const donePoints = computed(() => done.value.reduce((a, e) => a + e.grade! * e.weight!, 0))
const currentAvg = computed(() => (doneWeight.value ? donePoints.value / doneWeight.value : null))

// Valor inicial dos cursores: a média atual (ou 10 se ainda não houver notas).
watch(
  pending,
  (list) => {
    for (const e of list) if (guesses[e.id] === undefined) guesses[e.id] = Math.round((currentAvg.value ?? 10) * 2) / 2
  },
  { immediate: true }
)

const projected = computed(() => {
  if (!totalWeight.value) return null
  const guessed = pending.value.reduce((a, e) => a + (guesses[e.id] ?? 0) * e.weight!, 0)
  return (donePoints.value + guessed) / totalWeight.value
})

/** Média necessária nas avaliações em falta para atingir o objetivo. */
const needed = computed(() => {
  if (!pendingWeight.value) return null
  return (target.value * totalWeight.value - donePoints.value) / pendingWeight.value
})

const needMessage = computed(() => {
  if (!pending.value.length) {
    const final = currentAvg.value ?? 0
    return final >= target.value ? 'Objetivo atingido com as notas lançadas.' : 'Todas as notas estão lançadas; o objetivo não foi atingido.'
  }
  const n = needed.value!
  if (n <= 0) return 'Já está garantido, mesmo com 0 no que falta.'
  if (n > 20) return 'Já não é possível com as avaliações que faltam.'
  return `Precisa de média ${formatGrade(Math.ceil(n * 10) / 10)} nas avaliações em falta (${pendingWeight.value}% da nota).`
})

function fillNeeded() {
  const n = Math.min(20, Math.ceil(needed.value! * 2) / 2)
  for (const e of pending.value) guesses[e.id] = n
}
</script>

<style scoped>
.sim-summary {
  display: flex;
  align-items: center;
  gap: 20px;
  padding: 14px 16px;
  border-radius: 8px;
  background: rgba(var(--v-theme-primary), 0.06);
}
.sim-label {
  font-size: 0.8rem;
  color: rgb(var(--v-theme-muted));
}
.sim-value {
  font-size: 2rem;
  font-weight: 600;
  line-height: 1.1;
  font-variant-numeric: tabular-nums;
}
.sim-divider {
  width: 1px;
  align-self: stretch;
  background: rgba(var(--v-border-color), var(--v-border-opacity));
}
.sim-msg {
  font-size: 0.95rem;
  font-weight: 500;
  margin-top: 2px;
}
.sim-rows {
  display: grid;
  gap: 4px;
}
.sim-row {
  display: grid;
  grid-template-columns: minmax(140px, 1fr) minmax(160px, 2fr) 48px;
  align-items: center;
  gap: 16px;
  padding: 6px 0;
  border-bottom: var(--hairline);
}
.sim-row:last-child {
  border-bottom: none;
}
.sim-row__name {
  min-width: 0;
}
.sim-row__fixed {
  padding-left: 4px;
}
.sim-row__grade {
  text-align: right;
  font-variant-numeric: tabular-nums;
}
@media (max-width: 600px) {
  .sim-summary {
    flex-direction: column;
    align-items: flex-start;
    gap: 10px;
  }
  .sim-divider {
    display: none;
  }
  .sim-row {
    grid-template-columns: 1fr 44px;
  }
  .sim-row__slider,
  .sim-row__fixed {
    grid-column: 1 / -1;
    grid-row: 2;
  }
}
</style>
