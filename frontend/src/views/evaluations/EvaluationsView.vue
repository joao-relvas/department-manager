<template>
  <v-card>
    <v-card-title class="pt-4 px-5 d-flex align-center flex-wrap ga-2">
      Avaliações
      <v-chip size="small" variant="tonal" :color="totalWeight > 100 ? 'error' : totalWeight === 100 ? 'success' : 'warning'" class="ml-2">
        Pesos: {{ totalWeight }}%
      </v-chip>
      <v-spacer />
      <v-btn v-if="isRegente" color="primary" variant="flat" prepend-icon="mdi-plus" @click="openForm()">Nova avaliação</v-btn>
    </v-card-title>

    <v-data-table
      :headers="headers"
      :items="evaluations"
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
            <div class="text-caption text-medium-emphasis">{{ evaluationTypeLabel(item.type) }}<span v-if="item.notes"> · {{ item.notes }}</span></div>
          </div>
        </div>
      </template>
      <template #[`item.dateTime`]="{ item }">
        <div>{{ formatDateTime(item.dateTime) }}</div>
        <div class="text-caption text-medium-emphasis">{{ relativeTime(item.dateTime) }}</div>
      </template>
      <template #[`item.weight`]="{ item }">{{ item.weight }}%</template>
      <template #[`item.progress`]="{ item }">
        <div v-if="stats[item.id]" style="min-width: 120px">
          <div class="text-caption mb-1">{{ stats[item.id].corrected }}/{{ stats[item.id].total }} com nota</div>
          <v-progress-linear :model-value="stats[item.id].total ? (stats[item.id].corrected / stats[item.id].total) * 100 : 0"
            color="success" bg-color="surface-variant" bg-opacity="1" rounded height="6" />
        </div>
      </template>
      <template #[`item.actions`]="{ item }">
        <div class="d-flex justify-end ga-1 text-no-wrap">
          <v-btn v-if="item.type === 'TESTE'" size="small" variant="tonal" color="primary" prepend-icon="mdi-pencil-box-outline" @click="openGrading(item)">Corrigir</v-btn>
          <v-btn v-else size="small" variant="tonal" color="primary" prepend-icon="mdi-tray-full" to="/submissions">Entregas</v-btn>
          <template v-if="isRegente">
            <v-btn icon="mdi-pencil-outline" size="small" variant="text" title="Editar" @click="openForm(item)" />
            <v-btn icon="mdi-delete-outline" size="small" variant="text" color="error" title="Remover" @click="toDelete = item" />
          </template>
        </div>
      </template>
    </v-data-table>
  </v-card>

  <!-- Criar / editar -->
  <v-dialog v-model="formDialog" max-width="560">
    <v-card>
      <v-card-title class="pt-5 px-6">{{ form.id ? 'Editar avaliação' : 'Nova avaliação' }}</v-card-title>
      <v-card-text class="px-6">
        <v-form ref="formRef" @submit.prevent="save">
          <v-text-field v-model="form.title" label="Título" :rules="[req]" class="mb-2" />
          <v-btn-toggle v-model="form.type" mandatory color="primary" variant="outlined" divided class="mb-5" density="comfortable">
            <v-btn value="TESTE" prepend-icon="mdi-file-document-outline">Teste</v-btn>
            <v-btn value="PROJETO" prepend-icon="mdi-folder-zip-outline">Projeto</v-btn>
          </v-btn-toggle>
          <v-row dense>
            <v-col cols="12" sm="7">
              <v-text-field v-model="form.dateTime" type="datetime-local" :label="form.type === 'PROJETO' ? 'Prazo de entrega' : 'Data e hora'" :rules="[req]" />
            </v-col>
            <v-col cols="12" sm="5">
              <v-text-field v-model.number="form.weight" type="number" label="Peso (%)" min="1" max="100" suffix="%"
                :rules="[(v: number) => (v > 0 && v <= 100) || 'Entre 1 e 100']" :hint="`Disponível: ${100 - weightExcluding(form.id)}%`" persistent-hint />
            </v-col>
          </v-row>
          <v-textarea v-model="form.notes" label="Notas (opcional)" rows="2" class="mt-2" />
        </v-form>
      </v-card-text>
      <v-card-actions class="px-6 pb-5">
        <v-spacer />
        <v-btn variant="text" @click="formDialog = false">Cancelar</v-btn>
        <v-btn color="primary" variant="flat" :loading="saving" @click="save">Guardar</v-btn>
      </v-card-actions>
    </v-card>
  </v-dialog>

  <!-- Remover -->
  <v-dialog :model-value="!!toDelete" max-width="440" @update:model-value="toDelete = null">
    <v-card v-if="toDelete">
      <v-card-title class="pt-5 px-6">Remover avaliação?</v-card-title>
      <v-card-text class="px-6">
        "<strong>{{ toDelete.title }}</strong>" será removida, juntamente com notas, entregas, grupos e pedidos de revisão associados. Esta ação não pode ser anulada.
      </v-card-text>
      <v-card-actions class="px-6 pb-5">
        <v-spacer />
        <v-btn variant="text" @click="toDelete = null">Cancelar</v-btn>
        <v-btn color="error" variant="flat" :loading="saving" @click="remove">Remover</v-btn>
      </v-card-actions>
    </v-card>
  </v-dialog>

  <!-- Correção de teste -->
  <v-dialog v-model="gradingDialog" max-width="900" scrollable>
    <v-card v-if="grading">
      <v-card-title class="pt-5 px-6 d-flex align-center">
        Corrigir: {{ grading.title }}
        <v-spacer />
        <v-text-field v-model="studentSearch" placeholder="Procurar aluno" prepend-inner-icon="mdi-magnify" density="compact" hide-details style="max-width: 240px" />
      </v-card-title>
      <v-divider />
      <v-card-text class="px-6">
        <v-skeleton-loader v-if="gradingLoading" type="list-item-two-line@4" />
        <EmptyState v-else-if="!students.length" icon="mdi-account-off-outline" title="Sem alunos inscritos" />
        <div v-for="s in filteredStudents" v-else :key="s.id" class="student-row">
          <div class="d-flex align-center ga-3 mb-3">
            <v-avatar size="34" color="primary" variant="tonal"><span class="text-caption font-weight-bold">{{ initials(s.name) }}</span></v-avatar>
            <div class="flex-grow-1">
              <div class="font-weight-medium">{{ s.name }}</div>
              <div class="text-caption text-medium-emphasis">{{ s.username }}</div>
            </div>
            <v-chip v-if="corrections[s.id]" :color="gradeColor(corrections[s.id].grade)" variant="flat" size="small" class="font-weight-bold">
              {{ formatGrade(corrections[s.id].grade) }}
            </v-chip>
            <v-chip v-else size="small" variant="tonal">Por corrigir</v-chip>
          </div>
          <v-row dense>
            <v-col cols="4" sm="2">
              <v-text-field v-model="drafts[s.id].grade" type="number" min="0" max="20" step="0.1" label="Nota" density="compact" hide-details />
            </v-col>
            <v-col cols="8" sm="5">
              <v-text-field v-model="drafts[s.id].comments" label="Comentário" density="compact" hide-details />
            </v-col>
            <v-col cols="9" sm="3">
              <v-file-input v-model="drafts[s.id].pdf" accept=".pdf" label="PDF corrigido" density="compact" hide-details prepend-icon="" prepend-inner-icon="mdi-file-pdf-box" />
            </v-col>
            <v-col cols="3" sm="2" class="d-flex align-center">
              <v-btn block color="primary" variant="flat" :loading="drafts[s.id].saving" :disabled="!validDraft(s.id)" @click="saveCorrection(s)">Guardar</v-btn>
            </v-col>
          </v-row>
        </div>
      </v-card-text>
      <v-divider />
      <v-card-actions class="px-6 py-3">
        <span class="text-body-2 text-medium-emphasis">{{ Object.keys(corrections).length }}/{{ students.length }} corrigidos</span>
        <v-spacer />
        <v-btn variant="text" @click="gradingDialog = false">Fechar</v-btn>
      </v-card-actions>
    </v-card>
  </v-dialog>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import RemoteService from '@/services/RemoteService'
import { useUserStore } from '@/stores/user'
import EmptyState from '@/components/EmptyState.vue'
import { notify } from '@/services/notify'
import { evaluationTypeIcon, evaluationTypeLabel, formatDateTime, formatGrade, gradeColor, relativeTime } from '@/services/format'

const route = useRoute()
const userStore = useUserStore()
const ucId = Number(route.params.id)

const loading = ref(true)
const saving = ref(false)
const uc = ref<any>(null)
const evaluations = ref<any[]>([])
const stats = reactive<Record<number, { corrected: number; total: number }>>({})

const isRegente = computed(() => uc.value?.profRegente?.id === userStore.user?.id)
const isStaff = computed(() => isRegente.value || (uc.value?.profAssist ?? []).some((a: any) => a.id === userStore.user?.id))
const totalWeight = computed(() => evaluations.value.reduce((s, e) => s + (e.weight || 0), 0))
const weightExcluding = (id?: number | null) => evaluations.value.filter((e) => e.id !== id).reduce((s, e) => s + (e.weight || 0), 0)

const headers = computed(() => [
  { title: 'Avaliação', key: 'title' },
  { title: 'Data', key: 'dateTime' },
  { title: 'Peso', key: 'weight', align: 'end' as const },
  ...(isStaff.value ? [{ title: 'Progresso', key: 'progress', sortable: false }] : []),
  ...(isStaff.value ? [{ title: '', key: 'actions', sortable: false, align: 'end' as const }] : [])
])

async function load() {
  loading.value = true
  try {
    ;[uc.value, evaluations.value] = await Promise.all([RemoteService.getUCById(ucId), RemoteService.getEvaluationsByUC(ucId)])
    if (isStaff.value) {
      await Promise.all(evaluations.value.map(async (e) => (stats[e.id] = await RemoteService.getEvaluationStats(e.id))))
    }
  } finally {
    loading.value = false
  }
}
onMounted(load)

// ---- formulário ----
const req = (v: any) => !!v || 'Obrigatório'
const formDialog = ref(false)
const formRef = ref()
const form = ref<any>({})
const toLocalInput = (d?: string) => {
  if (!d) return ''
  const dt = new Date(d)
  return new Date(dt.getTime() - dt.getTimezoneOffset() * 60000).toISOString().slice(0, 16)
}
function openForm(e?: any) {
  form.value = e
    ? { id: e.id, title: e.title, type: e.type, dateTime: toLocalInput(e.dateTime), weight: e.weight, notes: e.notes }
    : { id: null, title: '', type: 'TESTE', dateTime: '', weight: Math.max(1, 100 - totalWeight.value), notes: '' }
  formDialog.value = true
}
async function save() {
  const { valid } = await formRef.value.validate()
  if (!valid) return
  saving.value = true
  // datetime-local está na hora local; o backend guarda em UTC
  const body = { ...form.value, dateTime: new Date(form.value.dateTime).toISOString() }
  try {
    if (form.value.id) await RemoteService.updateEvaluation(ucId, form.value.id, body)
    else await RemoteService.createEvaluation(ucId, body)
    notify.success(form.value.id ? 'Avaliação atualizada.' : 'Avaliação criada. Os alunos foram notificados.')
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
    await RemoteService.deleteEvaluation(ucId, toDelete.value.id)
    notify.success('Avaliação removida.')
    toDelete.value = null
    await load()
  } catch { /* */ } finally {
    saving.value = false
  }
}

// ---- correção de testes ----
const gradingDialog = ref(false)
const gradingLoading = ref(false)
const grading = ref<any>(null)
const students = ref<any[]>([])
const corrections = ref<Record<number, any>>({})
const drafts = reactive<Record<number, { grade: any; comments: string; pdf: any; saving: boolean }>>({})
const studentSearch = ref('')
const filteredStudents = computed(() => {
  const q = studentSearch.value?.toLowerCase().trim()
  return q ? students.value.filter((s) => s.name.toLowerCase().includes(q) || s.username.toLowerCase().includes(q)) : students.value
})
const initials = (n: string) => n.split(/\s+/).filter(Boolean).map((p) => p[0]).slice(0, 2).join('').toUpperCase()
const validDraft = (id: number) => {
  const g = drafts[id]?.grade
  return g !== '' && g !== null && g !== undefined && Number(g) >= 0 && Number(g) <= 20
}

async function openGrading(e: any) {
  grading.value = e
  gradingDialog.value = true
  gradingLoading.value = true
  try {
    const [st, cs] = await Promise.all([RemoteService.getStudentsByUC(ucId), RemoteService.getTestCorrectionsByEvaluation(e.id)])
    students.value = [...st].sort((a, b) => a.name.localeCompare(b.name))
    corrections.value = Object.fromEntries(cs.map((c: any) => [c.studentId, c]))
    for (const s of students.value) {
      const c = corrections.value[s.id]
      drafts[s.id] = { grade: c?.grade ?? '', comments: c?.comments ?? '', pdf: null, saving: false }
    }
  } finally {
    gradingLoading.value = false
  }
}
async function saveCorrection(s: any) {
  const d = drafts[s.id]
  d.saving = true
  try {
    const pdf = Array.isArray(d.pdf) ? d.pdf[0] : d.pdf
    const c = await RemoteService.submitTestCorrection(grading.value.id, s.id, ucId, Number(d.grade), d.comments, pdf || undefined)
    corrections.value = { ...corrections.value, [s.id]: c }
    d.pdf = null
    stats[grading.value.id] = await RemoteService.getEvaluationStats(grading.value.id)
    notify.success(`Nota de ${s.name} guardada.`)
  } catch { /* */ } finally {
    d.saving = false
  }
}
</script>

<style scoped>
.student-row {
  padding: 14px 0;
  border-bottom: 1px solid rgba(var(--v-border-color), var(--v-border-opacity));
}
</style>
