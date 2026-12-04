<template>
  <div>
    <PageHeader
      title="Painel"
      :subtitle="`${userStore.user?.name} · ${role.roleLabel}`"
    >
      <template #actions>
        <v-btn variant="outlined" prepend-icon="mdi-chart-box-outline" to="/statistics">Estatísticas</v-btn>
      </template>
    </PageHeader>

    <v-row>
      <v-col cols="6" lg="3">
        <StatCard label="Unidades curriculares" :value="ucs.length" icon="mdi-book-open-page-variant-outline" color="info" to="/ucs" :loading="loading" />
      </v-col>
      <v-col cols="6" lg="3">
        <StatCard label="Alunos" :value="totalStudents" icon="mdi-account-school-outline" color="primary" :loading="loading" />
      </v-col>
      <v-col cols="6" lg="3">
        <StatCard label="Entregas por avaliar" :value="ungraded.length" icon="mdi-tray-full" color="warning" to="/submissions" :loading="loading" />
      </v-col>
      <v-col cols="6" lg="3">
        <StatCard label="Revisões a tratar" :value="revisionsToHandle.length" icon="mdi-file-document-edit-outline" color="error" to="/revision" :loading="loading" />
      </v-col>
    </v-row>

    <v-row class="mt-1">
      <v-col cols="12" lg="8">
        <v-card class="h-100">
          <v-card-title class="pt-4 px-5">As minhas UCs</v-card-title>
          <v-card-text>
            <v-skeleton-loader v-if="loading" type="list-item-two-line@3" />
            <EmptyState v-else-if="!ucs.length" icon="mdi-book-off-outline" title="Sem UCs atribuídas" text="Peça ao administrador para o associar a uma UC." />
            <v-row v-else dense>
              <v-col v-for="uc in ucRows" :key="uc.id" cols="12" md="6">
                <v-card :to="`/ucs/${uc.id}`" class="pa-4 uc-card" variant="outlined">
                  <div class="d-flex align-center justify-space-between mb-2">
                    <span class="uc-code mono">{{ uc.code }}</span>
                    <v-chip size="x-small" :color="uc.isRegente ? 'accent' : 'secondary'" variant="tonal">
                      {{ uc.isRegente ? 'Regente' : 'Assistente' }}
                    </v-chip>
                  </div>
                  <div class="text-subtitle-1 font-weight-semibold mb-3 text-truncate">{{ uc.name }}</div>
                  <div class="d-flex ga-4 text-body-2 text-medium-emphasis">
                    <span><v-icon icon="mdi-account-multiple-outline" size="16" /> {{ uc.students }}</span>
                    <span><v-icon icon="mdi-clipboard-text-outline" size="16" /> {{ uc.evaluations }} avaliações</span>
                    <span v-if="uc.pending" class="text-warning"><v-icon icon="mdi-tray-full" size="16" /> {{ uc.pending }}</span>
                  </div>
                </v-card>
              </v-col>
            </v-row>
          </v-card-text>
        </v-card>
      </v-col>

      <v-col cols="12" lg="4">
        <v-card class="h-100">
          <v-card-title class="pt-4 px-5">Próximas avaliações</v-card-title>
          <v-card-text>
            <v-skeleton-loader v-if="loading" type="list-item-two-line@3" />
            <EmptyState v-else-if="!upcoming.length" icon="mdi-calendar-blank-outline" title="Nada agendado" />
            <v-timeline v-else density="compact" side="end" truncate-line="both">
              <v-timeline-item
                v-for="e in upcoming.slice(0, 5)"
                :key="e.id"
                :dot-color="e.type === 'PROJETO' ? 'accent' : 'info'"
                size="x-small"
              >
                <div class="text-body-2 font-weight-medium">{{ e.title }}</div>
                <div class="text-caption text-medium-emphasis">{{ e.ucCode }} · {{ formatDateTime(e.dateTime) }} · {{ relativeTime(e.dateTime) }}</div>
              </v-timeline-item>
            </v-timeline>
          </v-card-text>
        </v-card>
      </v-col>
    </v-row>

    <v-row class="mt-1">
      <v-col cols="12" md="6">
        <v-card class="h-100">
          <v-card-title class="d-flex align-center pt-4 px-5">
            Entregas recentes por avaliar
            <v-spacer />
            <v-btn variant="text" size="small" to="/submissions" append-icon="mdi-arrow-right">Ver todas</v-btn>
          </v-card-title>
          <v-card-text>
            <EmptyState v-if="!loading && !ungraded.length" icon="mdi-check-all" title="Tudo avaliado" text="Não há entregas à espera de nota." />
            <v-list v-else lines="two" class="py-0">
              <v-list-item v-for="s in ungraded.slice(0, 5)" :key="s.id" prepend-icon="mdi-file-outline" to="/submissions" rounded="lg">
                <v-list-item-title>{{ s.groupName ? `${s.groupName} (${s.studentName})` : s.studentName }}</v-list-item-title>
                <v-list-item-subtitle>{{ evalTitle(s.evaluationId) }} · {{ relativeTime(s.submissionDateTime) }}</v-list-item-subtitle>
                <template #append>
                  <v-chip v-if="s.status === 'LATE'" size="x-small" color="error" variant="tonal">Atrasada</v-chip>
                </template>
              </v-list-item>
            </v-list>
          </v-card-text>
        </v-card>
      </v-col>
      <v-col cols="12" md="6">
        <v-card class="h-100">
          <v-card-title class="d-flex align-center pt-4 px-5">
            Pedidos de revisão
            <v-spacer />
            <v-btn variant="text" size="small" to="/revision" append-icon="mdi-arrow-right">Tratar</v-btn>
          </v-card-title>
          <v-card-text>
            <EmptyState v-if="!loading && !revisionsToHandle.length" icon="mdi-check-all" title="Sem pedidos pendentes" />
            <v-list v-else lines="two" class="py-0">
              <v-list-item v-for="r in revisionsToHandle.slice(0, 5)" :key="r.id" prepend-icon="mdi-file-document-edit-outline" to="/revision" rounded="lg">
                <v-list-item-title>{{ r.studentName }} — {{ r.evaluationTitle }}</v-list-item-title>
                <v-list-item-subtitle>{{ r.ucName }} · {{ relativeTime(r.createdAt) }}</v-list-item-subtitle>
                <template #append>
                  <v-chip size="x-small" :color="r.status === 'PENDING' ? 'warning' : 'info'" variant="tonal">
                    {{ r.status === 'PENDING' ? 'Por analisar' : 'Atribuir nota' }}
                  </v-chip>
                </template>
              </v-list-item>
            </v-list>
          </v-card-text>
        </v-card>
      </v-col>
    </v-row>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import RemoteService from '@/services/RemoteService'
import { useUserStore } from '@/stores/user'
import { useRoleStore } from '@/stores/role'
import PageHeader from '@/components/PageHeader.vue'
import StatCard from '@/components/StatCard.vue'
import EmptyState from '@/components/EmptyState.vue'
import { formatDateTime, relativeTime } from '@/services/format'

const userStore = useUserStore()
const role = useRoleStore()
const loading = ref(true)
const ucs = ref<any[]>([])
const studentsByUc = ref<Record<number, number>>({})
const evaluations = ref<any[]>([])
const submissions = ref<any[]>([])
const revisions = ref<any[]>([])

const me = computed(() => userStore.user!.id)
const totalStudents = computed(() => Object.values(studentsByUc.value).reduce((a, b) => a + b, 0))
const ungraded = computed(() => submissions.value.filter((s) => s.grade == null))
const upcoming = computed(() =>
  evaluations.value.filter((e) => new Date(e.dateTime) >= new Date()).sort((a, b) => +new Date(a.dateTime) - +new Date(b.dateTime))
)
const revisionsToHandle = computed(() =>
  revisions.value.filter((r) => {
    const uc = ucs.value.find((u) => u.id === r.ucId)
    const regente = uc?.profRegente?.id === me.value
    return r.status === 'PENDING' || (regente && r.status === 'APPROVED_BY_ASSISTANT')
  })
)
const evalTitle = (id: number) => evaluations.value.find((e) => e.id === id)?.title ?? 'Avaliação'

const ucRows = computed(() =>
  ucs.value.map((uc) => {
    const evIds = new Set(evaluations.value.filter((e) => e.ucId === uc.id).map((e) => e.id))
    return {
      ...uc,
      isRegente: uc.profRegente?.id === me.value,
      students: studentsByUc.value[uc.id] ?? 0,
      evaluations: evIds.size,
      pending: ungraded.value.filter((s) => evIds.has(s.evaluationId)).length
    }
  })
)

onMounted(async () => {
  try {
    ucs.value = (await RemoteService.getMyUCs()) as any[]
    const per = await Promise.all(
      ucs.value.map(async (uc) => {
        const [students, evs, revs] = await Promise.all([
          RemoteService.getStudentsByUC(uc.id),
          RemoteService.getEvaluationsByUC(uc.id),
          RemoteService.getRevisionsByUC(uc.id)
        ])
        return { uc, students, evs, revs }
      })
    )
    studentsByUc.value = Object.fromEntries(per.map((p) => [p.uc.id, p.students.length]))
    evaluations.value = per.flatMap((p) => p.evs)
    revisions.value = per.flatMap((p) => p.revs)
    submissions.value = await RemoteService.getSubmissionsForTeacher(me.value)
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.uc-card {
  border-color: rgba(var(--v-border-color), var(--v-border-opacity)) !important;
}
.uc-code {
  font-size: 0.72rem !important;
  font-weight: 500;
  padding: 2px 7px;
  border-radius: 6px;
  color: rgb(var(--v-theme-primary));
  background: rgba(var(--v-theme-primary), 0.08);
}
</style>
