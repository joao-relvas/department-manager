<template>
  <div>
    <PageHeader title="Administração" :subtitle="BRAND.department" />

    <v-row>
      <v-col v-for="s in stats" :key="s.label" cols="6" lg="3">
        <StatCard :label="s.label" :value="s.value" :icon="s.icon" :color="s.color" :to="s.to" :loading="loading" />
      </v-col>
    </v-row>

    <v-row class="mt-2">
      <v-col cols="12" md="7">
        <v-card class="h-100">
          <v-card-title class="d-flex align-center pt-4 px-5">
            UCs sem regente
            <v-chip class="ml-2" size="small" :color="ucsWithoutRegente.length ? 'warning' : 'success'">
              {{ ucsWithoutRegente.length }}
            </v-chip>
          </v-card-title>
          <v-card-text>
            <div v-if="!loading && !ucsWithoutRegente.length" class="text-medium-emphasis py-6 text-center">
              <v-icon icon="mdi-check-circle-outline" color="success" class="mb-2" size="32" /><br />
              Todas as UCs têm regente atribuído.
            </div>
            <v-list v-else density="comfortable">
              <v-list-item
                v-for="uc in ucsWithoutRegente"
                :key="uc.id"
                :to="`/ucs/${uc.id}`"
                :title="uc.name"
                :subtitle="`${uc.code} · ${uc.ects} ECTS · ${uc.semester}º semestre`"
                append-icon="mdi-chevron-right"
              />
            </v-list>
          </v-card-text>
        </v-card>
      </v-col>
      <v-col cols="12" md="5">
        <v-card class="h-100">
          <v-card-title class="pt-4 px-5">Pessoas por perfil</v-card-title>
          <v-card-text>
            <div v-for="r in roleBreakdown" :key="r.label" class="mb-4">
              <div class="d-flex justify-space-between text-body-2 mb-1">
                <span>{{ r.label }}</span><span class="font-weight-medium">{{ r.count }}</span>
              </div>
              <v-progress-linear :model-value="people.length ? (r.count / people.length) * 100 : 0" :color="r.color" height="6" />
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
import StatCard from '@/components/StatCard.vue'
import { BRAND } from '@/brand'

const loading = ref(true)
const people = ref<any[]>([])
const ucs = ref<any[]>([])
const courses = ref<any[]>([])

onMounted(async () => {
  try {
    ;[people.value, ucs.value, courses.value] = await Promise.all([
      RemoteService.getPeople() as Promise<any[]>,
      RemoteService.getUCs() as Promise<any[]>,
      RemoteService.getCourses() as Promise<any[]>
    ])
  } finally {
    loading.value = false
  }
})

const count = (t: string) => people.value.filter((p) => p.type === t).length
const ucsWithoutRegente = computed(() => ucs.value.filter((u) => !u.profRegente))
const stats = computed(() => [
  { label: 'Alunos', value: count('STUDENT'), icon: 'mdi-account-school-outline', color: 'primary', to: '/people' },
  { label: 'Docentes', value: count('MAIN_TEACHER') + count('TEACHING_ASSISTANT'), icon: 'mdi-human-male-board', color: 'accent', to: '/people' },
  { label: 'Unidades curriculares', value: ucs.value.length, icon: 'mdi-book-open-page-variant-outline', color: 'info', to: '/ucs' },
  { label: 'Cursos', value: courses.value.length, icon: 'mdi-school-outline', color: 'success', to: '/courses' }
])
const roleBreakdown = computed(() => [
  { label: 'Alunos', count: count('STUDENT'), color: 'primary' },
  { label: 'Professores regentes', count: count('MAIN_TEACHER'), color: 'accent' },
  { label: 'Professores assistentes', count: count('TEACHING_ASSISTANT'), color: 'info' },
  { label: 'Administradores', count: count('ADMINISTRATOR'), color: 'secondary' }
])
</script>
