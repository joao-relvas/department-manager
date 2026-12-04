<template>
  <v-card>
    <v-card-title class="pt-4 px-5 d-flex align-center flex-wrap ga-2">
      Grupos
      <v-spacer />
      <v-select v-model="evalFilter" :items="projects" item-title="title" item-value="id" label="Projeto" density="compact"
        hide-details clearable style="max-width: 260px" />
      <v-btn v-if="isRegente" color="primary" variant="flat" prepend-icon="mdi-plus" :disabled="!projects.length" @click="openForm()">Novo grupo</v-btn>
    </v-card-title>
    <v-card-text>
      <v-skeleton-loader v-if="loading" type="card@2" />
      <EmptyState v-else-if="!projects.length" icon="mdi-folder-off-outline" title="Sem projetos" text="Os grupos são criados para avaliações do tipo projeto." />
      <EmptyState v-else-if="!visibleGroups.length" icon="mdi-account-group-outline" title="Sem grupos" :text="isRegente ? 'Crie grupos para os projetos desta UC.' : 'Ainda não foram criados grupos.'" />
      <v-row v-else dense>
        <v-col v-for="g in visibleGroups" :key="g.id" cols="12" sm="6" lg="4">
          <v-card variant="outlined" class="pa-4 h-100 group-card" :class="{ 'group-card--mine': isMine(g) }">
            <div class="d-flex align-center mb-1">
              <div class="text-subtitle-1 font-weight-medium">{{ g.groupName }}</div>
              <v-chip v-if="isMine(g)" size="x-small" color="primary" variant="flat" class="ml-2">O meu grupo</v-chip>
              <v-spacer />
              <template v-if="isRegente">
                <v-btn icon="mdi-pencil-outline" size="x-small" variant="text" @click="openForm(g)" />
                <v-btn icon="mdi-delete-outline" size="x-small" variant="text" color="error" @click="toDelete = g" />
              </template>
            </div>
            <div class="text-caption text-medium-emphasis mb-3">{{ g.evaluationTitle }}</div>
            <div class="d-flex flex-column ga-2">
              <div v-for="m in g.members" :key="m.id" class="d-flex align-center ga-2 text-body-2">
                <v-avatar size="26" color="primary" variant="tonal"><span style="font-size: 0.65rem" class="font-weight-bold">{{ initials(m.name) }}</span></v-avatar>
                {{ m.name }} <span class="text-caption text-medium-emphasis">{{ m.username }}</span>
              </div>
            </div>
          </v-card>
        </v-col>
      </v-row>
      <div v-if="isRegente && evalFilter && withoutGroup.length" class="mt-5">
        <div class="text-body-2 text-medium-emphasis mb-2">Alunos sem grupo neste projeto ({{ withoutGroup.length }})</div>
        <v-chip v-for="s in withoutGroup" :key="s.id" size="small" class="mr-1 mb-1" variant="tonal">{{ s.name }}</v-chip>
      </div>
    </v-card-text>
  </v-card>

  <v-dialog v-model="formDialog" max-width="520">
    <v-card>
      <v-card-title class="pt-5 px-6">{{ form.id ? 'Editar grupo' : 'Novo grupo' }}</v-card-title>
      <v-card-text class="px-6">
        <v-text-field v-model="form.groupName" label="Nome do grupo" class="mb-2" />
        <v-select v-model="form.evaluationId" :items="projects" item-title="title" item-value="id" label="Projeto" class="mb-2" />
        <v-autocomplete v-model="form.membros" :items="memberOptions" item-title="label" item-value="id" label="Membros" multiple chips closable-chips
          no-data-text="Sem alunos disponíveis" hint="Só aparecem alunos que ainda não têm grupo neste projeto." persistent-hint />
      </v-card-text>
      <v-card-actions class="px-6 pb-5">
        <v-spacer />
        <v-btn variant="text" @click="formDialog = false">Cancelar</v-btn>
        <v-btn color="primary" variant="flat" :loading="saving" :disabled="!form.groupName?.trim() || !form.evaluationId || !form.membros.length" @click="save">Guardar</v-btn>
      </v-card-actions>
    </v-card>
  </v-dialog>

  <v-dialog :model-value="!!toDelete" max-width="420" @update:model-value="toDelete = null">
    <v-card v-if="toDelete">
      <v-card-title class="pt-5 px-6">Remover grupo?</v-card-title>
      <v-card-text class="px-6">O grupo "{{ toDelete.groupName }}" será removido. Grupos que já fizeram entregas não podem ser removidos.</v-card-text>
      <v-card-actions class="px-6 pb-5">
        <v-spacer />
        <v-btn variant="text" @click="toDelete = null">Cancelar</v-btn>
        <v-btn color="error" variant="flat" :loading="saving" @click="remove">Remover</v-btn>
      </v-card-actions>
    </v-card>
  </v-dialog>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import RemoteService from '@/services/RemoteService'
import { useUserStore } from '@/stores/user'
import EmptyState from '@/components/EmptyState.vue'
import { notify } from '@/services/notify'

const route = useRoute()
const userStore = useUserStore()
const ucId = Number(route.params.id)
const loading = ref(true)
const saving = ref(false)
const uc = ref<any>(null)
const groups = ref<any[]>([])
const evaluations = ref<any[]>([])
const evalFilter = ref<number | null>(null)

const isRegente = computed(() => uc.value?.profRegente?.id === userStore.user?.id)
const projects = computed(() => evaluations.value.filter((e) => e.type === 'PROJETO'))
const students = computed(() => (uc.value?.students ?? []).map((s: any) => s.person))
const visibleGroups = computed(() => groups.value.filter((g) => !evalFilter.value || g.evaluationId === evalFilter.value))
const isMine = (g: any) => g.membros.includes(userStore.user?.id)
const initials = (n: string) => n.split(/\s+/).filter(Boolean).map((p) => p[0]).slice(0, 2).join('').toUpperCase()
const groupedIn = (evaluationId: number, exceptGroup?: number) =>
  new Set(groups.value.filter((g) => g.evaluationId === evaluationId && g.id !== exceptGroup).flatMap((g) => g.membros))
const withoutGroup = computed(() => {
  if (!evalFilter.value) return []
  const taken = groupedIn(evalFilter.value)
  return students.value.filter((s: any) => !taken.has(s.id))
})

async function load() {
  loading.value = true
  try {
    ;[uc.value, groups.value, evaluations.value] = await Promise.all([
      RemoteService.getUCById(ucId), RemoteService.getGroupsByUC(ucId), RemoteService.getEvaluationsByUC(ucId)
    ])
    if (!evalFilter.value && projects.value.length === 1) evalFilter.value = projects.value[0].id
  } finally {
    loading.value = false
  }
}
onMounted(load)

const formDialog = ref(false)
const form = ref<any>({ membros: [] })
const memberOptions = computed(() => {
  if (!form.value.evaluationId) return []
  const taken = groupedIn(form.value.evaluationId, form.value.id ?? undefined)
  return students.value.filter((s: any) => !taken.has(s.id)).map((s: any) => ({ id: s.id, label: `${s.name} (${s.username})` }))
})
function openForm(g?: any) {
  form.value = g
    ? { id: g.id, groupName: g.groupName, evaluationId: g.evaluationId, membros: [...g.membros] }
    : { id: null, groupName: `Grupo ${groups.value.filter((x) => x.evaluationId === (evalFilter.value ?? projects.value[0]?.id)).length + 1}`, evaluationId: evalFilter.value ?? projects.value[0]?.id, membros: [] }
  formDialog.value = true
}
async function save() {
  saving.value = true
  const body = { groupName: form.value.groupName.trim(), evaluationId: form.value.evaluationId, membros: form.value.membros }
  try {
    if (form.value.id) await RemoteService.updateGroup(form.value.id, body)
    else await RemoteService.createGroup(ucId, body)
    notify.success('Grupo guardado.')
    formDialog.value = false
    await load()
  } catch { /* */ } finally {
    saving.value = false
  }
}

const toDelete = ref<any>(null)
async function remove() {
  saving.value = true
  try {
    await RemoteService.deleteGroup(toDelete.value.id)
    notify.success('Grupo removido.')
    toDelete.value = null
    await load()
  } catch { /* */ } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.group-card {
  border-color: rgba(var(--v-border-color), var(--v-border-opacity)) !important;
}
.group-card--mine {
  border-color: rgba(var(--v-theme-primary), 0.6) !important;
  background: rgba(var(--v-theme-primary), 0.03);
}
</style>
