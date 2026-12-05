<template>
  <v-row>
    <v-col cols="12" lg="4">
      <v-card class="h-100">
        <v-card-title class="pt-4 px-5">Equipa docente</v-card-title>
        <v-card-text>
          <div class="text-overline text-medium-emphasis">Regente</div>
          <div class="d-flex align-center ga-3 py-2">
            <template v-if="uc?.profRegente">
              <PersonAvatar :name="uc.profRegente.name" color="accent" />
              <div class="flex-grow-1">
                <div class="font-weight-medium">{{ uc.profRegente.name }}</div>
                <div class="text-caption text-medium-emphasis">{{ uc.profRegente.email || uc.profRegente.username }}</div>
              </div>
            </template>
            <span v-else class="text-medium-emphasis text-body-2">Por atribuir</span>
            <v-spacer />
            <v-btn v-if="role.isAdministrator" size="small" variant="tonal" @click="openPicker('regente')">{{ uc?.profRegente ? 'Alterar' : 'Atribuir' }}</v-btn>
          </div>

          <div class="d-flex align-center mt-4">
            <div class="text-overline text-medium-emphasis">Assistentes</div>
            <v-spacer />
            <v-btn v-if="isRegente" size="small" variant="text" prepend-icon="mdi-plus" @click="openPicker('assistant')">Adicionar</v-btn>
          </div>
          <div v-if="!uc?.profAssist?.length" class="text-body-2 text-medium-emphasis py-2">Sem assistentes.</div>
          <div v-for="a in uc?.profAssist ?? []" :key="a.id" class="d-flex align-center ga-3 py-2">
            <PersonAvatar :name="a.name" color="info" />
            <div class="flex-grow-1">
              <div class="font-weight-medium">{{ a.name }}</div>
              <div class="text-caption text-medium-emphasis">{{ a.email || a.username }}</div>
            </div>
            <v-btn v-if="isRegente" icon="mdi-close" size="x-small" variant="text" title="Remover" @click="removeAssistant(a)" />
          </div>
        </v-card-text>
      </v-card>
    </v-col>

    <v-col cols="12" lg="8">
      <v-card class="h-100">
        <v-card-title class="pt-4 px-5 d-flex align-center flex-wrap ga-2">
          Alunos inscritos
          <v-chip size="small" variant="tonal" class="ml-1">{{ enrollments.length }}</v-chip>
          <v-spacer />
          <v-text-field v-model="search" placeholder="Pesquisar" prepend-inner-icon="mdi-magnify" density="compact" hide-details clearable style="max-width: 220px" />
          <v-btn v-if="isStaff || role.isAdministrator" variant="outlined" prepend-icon="mdi-download-outline" :disabled="!rows.length" @click="exportStudents">CSV</v-btn>
          <v-btn v-if="isRegente" color="primary" variant="flat" prepend-icon="mdi-account-plus-outline" @click="openPicker('students')">Inscrever</v-btn>
        </v-card-title>
        <v-data-table
          :headers="headers"
          :items="rows"
          :search="search"
          :loading="loading"
          items-per-page="15"
          no-data-text="Ainda não há alunos inscritos."
          loading-text="A carregar…"
        >
          <template #[`item.name`]="{ item }">
            <div class="d-flex align-center ga-3 py-1">
              <PersonAvatar :name="item.name" size="30" />
              <div>
                <div class="font-weight-medium">{{ item.name }}</div>
                <div class="text-caption text-medium-emphasis">{{ item.username }}</div>
              </div>
            </div>
          </template>
          <template #[`item.average`]="{ item }">
            <v-chip v-if="item.average != null" :color="gradeColor(item.average)" variant="flat" size="small" class="font-weight-bold">{{ formatGrade(item.average) }}</v-chip>
            <span v-else class="text-medium-emphasis">—</span>
          </template>
          <template #[`item.actions`]="{ item }">
            <v-btn icon="mdi-account-remove-outline" size="small" variant="text" color="error" title="Remover da UC" @click="toRemove = item" />
          </template>
        </v-data-table>
      </v-card>
    </v-col>
  </v-row>

  <v-dialog v-model="pickerDialog" max-width="520">
    <v-card>
      <v-card-title class="pt-5 px-6">{{ pickerTitle }}</v-card-title>
      <v-card-text class="px-6">
        <v-autocomplete v-model="picked" :items="pickerOptions" item-title="label" item-value="id" :label="pickerMode === 'students' ? 'Alunos' : 'Docente'"
          :multiple="pickerMode === 'students'" :chips="pickerMode === 'students'" closable-chips :loading="pickerLoading" no-data-text="Sem resultados" />
      </v-card-text>
      <v-card-actions class="px-6 pb-5">
        <v-spacer />
        <v-btn variant="text" @click="pickerDialog = false">Cancelar</v-btn>
        <v-btn color="primary" variant="flat" :loading="saving" :disabled="!picked || (Array.isArray(picked) && !picked.length)" @click="confirmPicker">Confirmar</v-btn>
      </v-card-actions>
    </v-card>
  </v-dialog>

  <v-dialog :model-value="!!toRemove" max-width="420" @update:model-value="toRemove = null">
    <v-card v-if="toRemove">
      <v-card-title class="pt-5 px-6">Remover aluno da UC?</v-card-title>
      <v-card-text class="px-6">{{ toRemove.name }} deixa de estar inscrito em {{ uc?.name }}.</v-card-text>
      <v-card-actions class="px-6 pb-5">
        <v-spacer />
        <v-btn variant="text" @click="toRemove = null">Cancelar</v-btn>
        <v-btn color="error" variant="flat" :loading="saving" @click="removeStudent">Remover</v-btn>
      </v-card-actions>
    </v-card>
  </v-dialog>
</template>

<script setup lang="ts">
import { computed, defineComponent, h, onMounted, ref } from 'vue'
import { exportCsv } from '@/services/exporters'
import { BRAND } from '@/brand'
import { useRoute } from 'vue-router'
import { VAvatar } from 'vuetify/components'
import RemoteService from '@/services/RemoteService'
import { useRoleStore } from '@/stores/role'
import { useUserStore } from '@/stores/user'
import { notify } from '@/services/notify'
import { formatGrade, gradeColor } from '@/services/format'

const PersonAvatar = defineComponent({
  props: { name: { type: String, default: '' }, color: { type: String, default: 'primary' }, size: { type: [String, Number], default: 36 } },
  setup(p) {
    const ini = () => p.name.replace(/^Prof\.?\s+/i, '').split(/\s+/).filter(Boolean).map((x) => x[0]).slice(0, 2).join('').toUpperCase()
    return () => h(VAvatar, { color: p.color, variant: 'tonal', size: p.size }, () => h('span', { class: 'text-caption font-weight-bold' }, ini()))
  }
})

const route = useRoute()
const role = useRoleStore()
const userStore = useUserStore()
const ucId = Number(route.params.id)

const loading = ref(true)
const saving = ref(false)
const uc = ref<any>(null)
const averages = ref<Record<number, number | null>>({})
const search = ref('')

function exportStudents() {
  const withAvg = isStaff.value || role.isAdministrator
  exportCsv(
    `${uc.value?.code ?? 'uc'}-alunos.csv`,
    [BRAND.idLabel, 'Nome', 'Email', ...(withAvg ? ['Média'] : [])],
    rows.value.map((r: any) => [r.username, r.name, r.email, ...(withAvg ? [r.average == null ? null : Math.round(r.average * 10) / 10] : [])])
  )
}

const isRegente = computed(() => uc.value?.profRegente?.id === userStore.user?.id)
const isStaff = computed(() => isRegente.value || (uc.value?.profAssist ?? []).some((a: any) => a.id === userStore.user?.id))
const canManage = computed(() => isRegente.value)
const enrollments = computed(() => uc.value?.students ?? [])
interface StudentRow {
  enrollmentId: number
  id: number
  name: string
  username: string
  email: string
  average: number | null
}
const rows = computed<StudentRow[]>(() =>
  enrollments.value.map((e: any) => ({ enrollmentId: e.id, id: e.person.id, name: e.person.name, username: e.person.username, email: e.person.email, average: averages.value[e.person.id] ?? null }))
)
const headers = computed(() => [
  { title: 'Aluno', key: 'name' },
  { title: 'Email', key: 'email' },
  ...(isStaff.value || role.isAdministrator ? [{ title: 'Média', key: 'average', align: 'end' as const }] : []),
  ...(canManage.value ? [{ title: '', key: 'actions', sortable: false, align: 'end' as const }] : [])
])

async function load() {
  loading.value = true
  try {
    uc.value = await RemoteService.getUCById(ucId)
    if (isStaff.value || role.isAdministrator) {
      const pairs = await Promise.all(enrollments.value.map(async (e: any) => [e.person.id, await RemoteService.getStudentUCAverage(e.person.id, ucId)] as const))
      averages.value = Object.fromEntries(pairs.map(([id, a]) => [id, a || null]))
    }
  } finally {
    loading.value = false
  }
}
onMounted(load)

// ---- seletor de pessoas ----
type Mode = 'students' | 'assistant' | 'regente'
const pickerDialog = ref(false)
const pickerMode = ref<Mode>('students')
const pickerLoading = ref(false)
const people = ref<any[]>([])
const picked = ref<any>(null)
const pickerTitle = computed(() => ({ students: 'Inscrever alunos', assistant: 'Adicionar assistente', regente: 'Atribuir regente' })[pickerMode.value])
const pickerOptions = computed(() => {
  const exclude = new Set<number>(
    pickerMode.value === 'students' ? enrollments.value.map((e: any) => e.person.id) : pickerMode.value === 'assistant' ? (uc.value?.profAssist ?? []).map((a: any) => a.id) : []
  )
  return people.value.filter((p) => !exclude.has(p.id)).map((p) => ({ id: p.id, label: `${p.name} (${p.username})` }))
})
async function openPicker(mode: Mode) {
  pickerMode.value = mode
  picked.value = mode === 'students' ? [] : null
  pickerDialog.value = true
  pickerLoading.value = true
  try {
    people.value = await RemoteService.getPeople({ students: 'STUDENT', assistant: 'TEACHING_ASSISTANT', regente: 'MAIN_TEACHER' }[mode])
  } finally {
    pickerLoading.value = false
  }
}
async function confirmPicker() {
  saving.value = true
  try {
    if (pickerMode.value === 'students') await RemoteService.inscreverAlunosNaUC(ucId, picked.value)
    else if (pickerMode.value === 'assistant') await RemoteService.associateAssistant(ucId, picked.value)
    else await RemoteService.associateRegente(ucId, picked.value)
    notify.success(pickerMode.value === 'students' ? 'Alunos inscritos.' : 'Equipa docente atualizada.')
    pickerDialog.value = false
    await load()
  } catch { /* */ } finally {
    saving.value = false
  }
}

async function removeAssistant(a: any) {
  try {
    await RemoteService.removeAssistant(ucId, a.id)
    notify.success(`${a.name} deixou de ser assistente.`)
    await load()
  } catch { /* */ }
}

const toRemove = ref<any>(null)
async function removeStudent() {
  saving.value = true
  try {
    await RemoteService.deleteStudentFromUC(ucId, toRemove.value.enrollmentId)
    notify.success('Aluno removido da UC.')
    toRemove.value = null
    await load()
  } catch { /* */ } finally {
    saving.value = false
  }
}
</script>
