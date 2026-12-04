<template>
  <div class="d-flex flex-column ga-4">
  <v-card>
    <v-card-title class="pt-4 px-5 d-flex align-center">
      Avaliações
      <v-spacer />
      <span v-if="ucAverage != null" class="text-body-2 text-medium-emphasis">
        Média atual <v-chip :color="gradeColor(ucAverage)" variant="flat" size="small" class="ml-1 font-weight-bold">{{ formatGrade(ucAverage) }}</v-chip>
      </span>
    </v-card-title>
    <v-data-table
      :headers="headers"
      :items="items"
      :loading="loading"
      items-per-page="-1"
      hide-default-footer
      no-data-text="Ainda não há avaliações nesta UC."
      loading-text="A carregar…"
    >
      <template #[`item.title`]="{ item }">
        <div class="d-flex align-center ga-3 py-2">
          <v-avatar :color="item.type === 'PROJETO' ? 'accent' : 'info'" variant="tonal" rounded="lg" size="36">
            <v-icon :icon="evaluationTypeIcon(item.type)" size="20" />
          </v-avatar>
          <div>
            <div class="font-weight-medium">{{ item.title }}</div>
            <div class="text-caption text-medium-emphasis">{{ evaluationTypeLabel(item.type) }} · peso {{ item.weight }}%</div>
          </div>
        </div>
      </template>
      <template #[`item.dateTime`]="{ item }">
        <div>{{ formatDateTime(item.dateTime) }}</div>
        <div class="text-caption text-medium-emphasis">{{ relativeTime(item.dateTime) }}</div>
      </template>
      <template #[`item.grade`]="{ item }">
        <v-chip v-if="item.grade != null" :color="gradeColor(item.grade)" variant="flat" size="small" class="font-weight-bold">{{ formatGrade(item.grade) }}</v-chip>
        <span v-else class="text-medium-emphasis">Sem nota</span>
      </template>
      <template #[`item.actions`]="{ item }">
        <div class="d-flex justify-end ga-1">
          <v-btn v-if="item.type === 'PROJETO'" size="small" variant="tonal" to="/submissions" prepend-icon="mdi-upload">Entregas</v-btn>
          <v-btn v-if="item.type === 'TESTE' && item.grade != null" size="small" variant="text" prepend-icon="mdi-file-pdf-box"
            :loading="downloading === item.id" @click="downloadCorrection(item)">Correção</v-btn>
          <v-btn v-if="item.grade != null" size="small" variant="text" color="primary" to="/revision">Pedir revisão</v-btn>
        </div>
      </template>
    </v-data-table>
  </v-card>

  <GradeSimulator v-if="!loading && items.length" :evaluations="items" />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import RemoteService from '@/services/RemoteService'
import GradeSimulator from '@/components/GradeSimulator.vue'
import { useUserStore } from '@/stores/user'
import { notify } from '@/services/notify'
import { evaluationTypeIcon, evaluationTypeLabel, formatDateTime, formatGrade, gradeColor, relativeTime } from '@/services/format'

const route = useRoute()
const userStore = useUserStore()
const ucId = Number(route.params.id)
const loading = ref(true)
const all = ref<any[]>([])
const ucAverage = ref<number | null>(null)
const downloading = ref<number | null>(null)

const headers = [
  { title: 'Avaliação', key: 'title' },
  { title: 'Data', key: 'dateTime' },
  { title: 'Nota', key: 'grade', align: 'end' as const },
  { title: '', key: 'actions', sortable: false, align: 'end' as const }
]
const items = computed(() => all.value.filter((e) => e.ucId === ucId))

onMounted(async () => {
  const id = userStore.user!.id
  try {
    const [evs, avg] = await Promise.all([RemoteService.getEvaluationsWithGrades(id), RemoteService.getStudentUCAverage(id, ucId)])
    all.value = evs
    ucAverage.value = avg || null
  } finally {
    loading.value = false
  }
})

async function downloadCorrection(e: any) {
  downloading.value = e.id
  try {
    const c = await RemoteService.getStudentTestCorrection(userStore.user!.id, e.id)
    if (!c?.hasPdf) {
      notify.info(c?.comments ? `Sem PDF de correção. Comentário: ${c.comments}` : 'Esta correção não tem PDF associado.')
      return
    }
    await RemoteService.downloadCorrection(userStore.user!.id, e.id, c.correctedPdfName)
  } catch { /* erro mostrado */ } finally {
    downloading.value = null
  }
}
</script>
