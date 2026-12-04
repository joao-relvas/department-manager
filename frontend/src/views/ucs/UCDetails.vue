<template>
  <div>
    <v-btn variant="text" size="small" prepend-icon="mdi-arrow-left" class="mb-3 ml-n2" to="/ucs">Unidades curriculares</v-btn>

    <v-skeleton-loader v-if="!uc" type="card" />
    <template v-else>
      <v-card class="uc-hero mb-6">
        <div class="pa-6 d-flex flex-wrap ga-6 align-center">
          <div class="flex-grow-1" style="min-width: 240px">
            <div class="uc-code mono mb-2">{{ uc.code }}</div>
            <h1 class="uc-title mb-3">{{ uc.name }}</h1>
            <div class="d-flex flex-wrap ga-2">
              <v-chip size="small" variant="outlined" prepend-icon="mdi-calendar-range">{{ uc.semester }}º semestre</v-chip>
              <v-chip size="small" variant="outlined" prepend-icon="mdi-star-four-points-outline">{{ uc.ects }} ECTS</v-chip>
              <v-chip v-for="c in uc.cursos" :key="c.id" size="small" variant="tonal" color="primary">{{ c.code || c.name }}</v-chip>
            </div>
          </div>
          <dl class="uc-people">
            <div>
              <dt class="uc-people__label">Regente</dt>
              <dd>{{ uc.profRegente?.name ?? 'Por atribuir' }}</dd>
            </div>
            <div v-if="uc.profAssist?.length">
              <dt class="uc-people__label">Assistentes</dt>
              <dd>{{ uc.profAssist.map((a: any) => a.name).join(', ') }}</dd>
            </div>
          </dl>
        </div>
        <v-divider />
        <v-tabs v-model="activeTab" class="px-4" show-arrows>
          <v-tab v-for="t in tabs" :key="t.value" :value="t.value" :prepend-icon="t.icon">{{ t.label }}</v-tab>
        </v-tabs>
      </v-card>

      <component :is="currentPage" />
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import RemoteService from '@/services/RemoteService'
import { useRoleStore } from '@/stores/role'
import { useUserStore } from '@/stores/user'
import MembersView from '../members/MembersView.vue'
import EvaluationsView from '../evaluations/EvaluationsView.vue'
import EvaluationsStudentView from '../evaluations/EvaluationsStudentView.vue'
import GroupsView from '../groups/GroupsView.vue'
import ResourcesView from '../resources/ResourcesView.vue'
import UCStatisticsView from '../statistics/UCStatisticsView.vue'

const role = useRoleStore()
const userStore = useUserStore()
const route = useRoute()
const uc = ref<any>(null)
const activeTab = ref(role.isStudent ? 'avaliacoes' : 'membros')

const isStaff = computed(
  () =>
    !!uc.value &&
    (uc.value.profRegente?.id === userStore.user?.id || (uc.value.profAssist ?? []).some((a: any) => a.id === userStore.user?.id))
)

const tabs = computed(() => [
  { label: 'Avaliações', value: 'avaliacoes', icon: 'mdi-clipboard-text-outline' },
  { label: 'Membros', value: 'membros', icon: 'mdi-account-multiple-outline' },
  { label: 'Grupos', value: 'grupos', icon: 'mdi-account-group-outline' },
  { label: 'Recursos', value: 'recursos', icon: 'mdi-folder-outline' },
  ...(isStaff.value || role.isAdministrator ? [{ label: 'Estatísticas', value: 'estatisticas', icon: 'mdi-chart-box-outline' }] : [])
])

const currentPage = computed(() => {
  switch (activeTab.value) {
    case 'avaliacoes':
      return role.isStudent ? EvaluationsStudentView : EvaluationsView
    case 'grupos':
      return GroupsView
    case 'recursos':
      return ResourcesView
    case 'estatisticas':
      return UCStatisticsView
    default:
      return MembersView
  }
})

onMounted(async () => {
  uc.value = await RemoteService.getUCById(route.params.id as string)
})
</script>

<style scoped>
.uc-hero {
  background: rgb(var(--v-theme-surface));
}
.uc-code {
  display: inline-block;
  font-size: 0.75rem !important;
  font-weight: 500;
  padding: 3px 8px;
  border-radius: 4px;
  color: #fff;
  background: rgb(var(--v-theme-primary));
}
.uc-title {
  font-size: 1.5rem;
  font-weight: 600;
  letter-spacing: -0.01em;
  line-height: 1.25;
  margin: 0;
}
.uc-people__label {
  font-size: 0.78rem;
  color: rgb(var(--v-theme-muted));
}
.uc-people {
  display: grid;
  gap: 12px;
  margin: 0;
  padding-left: 24px;
  border-left: var(--hairline);
  font-size: 0.9rem;
}
.uc-people dd {
  margin: 2px 0 0;
  font-weight: 500;
}
</style>
