<template>
  <div>
    <PageHeader title="Estatísticas" subtitle="Desempenho dos alunos nas suas unidades curriculares" icon="mdi-chart-box-outline">
      <template #actions>
        <v-select v-model="ucId" :items="options" item-title="label" item-value="id" label="Unidade curricular"
          density="compact" hide-details style="min-width: 280px" :loading="loading" />
      </template>
    </PageHeader>
    <v-card v-if="!loading && !options.length">
      <EmptyState icon="mdi-book-off-outline" title="Sem UCs" text="Não leciona nenhuma unidade curricular." />
    </v-card>
    <UCStatisticsView v-else-if="ucId" :uc-id="ucId" :key="ucId" />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import RemoteService from '@/services/RemoteService'
import PageHeader from '@/components/PageHeader.vue'
import EmptyState from '@/components/EmptyState.vue'
import UCStatisticsView from './UCStatisticsView.vue'

const loading = ref(true)
const ucs = ref<any[]>([])
const ucId = ref<number | null>(null)
const options = computed(() => ucs.value.map((u) => ({ id: u.id, label: `${u.code} — ${u.name}` })))

onMounted(async () => {
  try {
    ucs.value = (await RemoteService.getMyUCs()) as any[]
    ucId.value = ucs.value[0]?.id ?? null
  } finally {
    loading.value = false
  }
})
</script>
