<template>
  <div>
    <PageHeader
      title="Revisões de nota"
      :subtitle="role.isStudent ? 'Peça a revisão de uma nota e acompanhe o estado' : 'Analise pedidos e atribua novas notas'"
      icon="mdi-file-document-edit-outline"
    >
      <template v-if="role.isStudent" #actions>
        <v-btn color="primary" variant="flat" prepend-icon="mdi-plus" @click="openCreate">Novo pedido</v-btn>
      </template>
    </PageHeader>

    <v-card>
      <v-tabs v-model="tab" class="px-3">
        <v-tab v-for="t in tabs" :key="t.value" :value="t.value">
          {{ t.label }}
          <v-chip v-if="t.count" size="x-small" class="ml-2" :color="t.color" variant="tonal">{{ t.count }}</v-chip>
        </v-tab>
      </v-tabs>
      <v-divider />
      <v-data-table
        :headers="headers"
        :items="visible"
        :loading="loading"
        items-per-page="15"
        no-data-text="Sem pedidos nesta categoria."
        loading-text="A carregar…"
      >
        <template #[`item.evaluationTitle`]="{ item }">
          <div class="cell-main">{{ item.evaluationTitle }}</div>
          <div class="cell-sub">{{ item.ucCode ?? item.ucName }}</div>
        </template>
        <template #[`item.studentName`]="{ item }">
          <div class="cell-main">{{ item.studentName }}</div>
          <div class="cell-sub mono">{{ item.studentUsername }}</div>
        </template>
        <template #[`item.reason`]="{ item }">
          <div class="reason">{{ item.reason }}</div>
        </template>
        <template #[`item.grades`]="{ item }">
          <span class="text-medium-emphasis">{{ formatGrade(item.originalGrade) }}</span>
          <template v-if="item.revisedGrade != null">
            <v-icon icon="mdi-arrow-right" size="14" class="mx-1" />
            <strong :class="`text-${gradeColor(item.revisedGrade)}`">{{ formatGrade(item.revisedGrade) }}</strong>
          </template>
        </template>
        <template #[`item.status`]="{ item }">
          <v-chip size="small" variant="tonal" :color="statusInfo(item.status).color">{{ statusInfo(item.status).label }}</v-chip>
        </template>
        <template #[`item.createdAt`]="{ item }">{{ formatDate(item.createdAt) }}</template>
        <template #[`item.actions`]="{ item }">
          <div class="d-flex justify-end ga-1">
            <template v-if="!role.isStudent && item.status === 'PENDING'">
              <v-btn size="small" color="success" variant="tonal" @click="openReview(item, true)">Aprovar</v-btn>
              <v-btn size="small" color="error" variant="text" @click="openReview(item, false)">Rejeitar</v-btn>
            </template>
            <v-btn v-else-if="canComplete(item)" size="small" color="primary" variant="flat" @click="openGrade(item)">Atribuir nota</v-btn>
            <v-btn v-else icon="mdi-information-outline" size="small" variant="text" @click="details = item" />
          </div>
        </template>
      </v-data-table>
    </v-card>

    <!-- Novo pedido (aluno) -->
    <v-dialog v-model="createDialog" max-width="520">
      <v-card>
        <v-card-title class="pt-5 px-6">Pedir revisão de nota</v-card-title>
        <v-card-text class="px-6">
          <v-select
            v-model="form.evaluationId"
            :items="eligible"
            item-title="label"
            item-value="id"
            label="Avaliação"
            no-data-text="Não tem notas elegíveis para revisão."
            class="mb-2"
          />
          <v-textarea v-model="form.reason" label="Motivo" rows="4" counter="1000" maxlength="1000"
            hint="Explique objetivamente o que deve ser revisto." persistent-hint />
        </v-card-text>
        <v-card-actions class="px-6 pb-5">
          <v-spacer />
          <v-btn variant="text" @click="createDialog = false">Cancelar</v-btn>
          <v-btn color="primary" variant="flat" :loading="saving" :disabled="!form.evaluationId || !form.reason.trim()" @click="create">Enviar pedido</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>

    <!-- Aprovar / rejeitar -->
    <v-dialog v-model="reviewDialog" max-width="520">
      <v-card v-if="selected">
        <v-card-title class="pt-5 px-6">{{ reviewApprove ? 'Aprovar pedido' : 'Rejeitar pedido' }}</v-card-title>
        <v-card-text class="px-6">
          <RequestSummary :r="selected" />
          <v-textarea v-model="comments" :label="reviewApprove ? 'Comentários para o regente (opcional)' : 'Motivo da rejeição'" rows="3" />
        </v-card-text>
        <v-card-actions class="px-6 pb-5">
          <v-spacer />
          <v-btn variant="text" @click="reviewDialog = false">Cancelar</v-btn>
          <v-btn :color="reviewApprove ? 'success' : 'error'" variant="flat" :loading="saving" @click="submitReview">
            {{ reviewApprove ? 'Aprovar' : 'Rejeitar' }}
          </v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>

    <!-- Atribuir nova nota (regente) -->
    <v-dialog v-model="gradeDialog" max-width="520">
      <v-card v-if="selected">
        <v-card-title class="pt-5 px-6">Atribuir nova nota</v-card-title>
        <v-card-text class="px-6">
          <RequestSummary :r="selected" />
          <v-text-field v-model.number="newGrade" type="number" min="0" max="20" step="0.1" label="Nova nota (0–20)"
            :rules="[(v: number) => (v >= 0 && v <= 20) || 'Entre 0 e 20']" class="mb-2" />
          <v-textarea v-model="comments" label="Comentários (opcional)" rows="3" />
        </v-card-text>
        <v-card-actions class="px-6 pb-5">
          <v-spacer />
          <v-btn variant="text" @click="gradeDialog = false">Cancelar</v-btn>
          <v-btn color="primary" variant="flat" :loading="saving" :disabled="!(newGrade >= 0 && newGrade <= 20)" @click="submitGrade">Guardar nota</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>

    <!-- Detalhes -->
    <v-dialog :model-value="!!details" max-width="520" @update:model-value="details = null">
      <v-card v-if="details">
        <v-card-title class="pt-5 px-6">Detalhes do pedido</v-card-title>
        <v-card-text class="px-6">
          <RequestSummary :r="details" />
          <div v-if="details.assistantComments" class="mb-3">
            <div class="text-caption text-medium-emphasis">Análise ({{ details.approvedByAssistantName }})</div>
            <div>{{ details.assistantComments }}</div>
          </div>
          <div v-if="details.teacherComments">
            <div class="text-caption text-medium-emphasis">Decisão do regente ({{ details.revisedByTeacherName }})</div>
            <div>{{ details.teacherComments }}</div>
          </div>
        </v-card-text>
        <v-card-actions class="px-6 pb-5"><v-spacer /><v-btn variant="text" @click="details = null">Fechar</v-btn></v-card-actions>
      </v-card>
    </v-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, defineComponent, h, onMounted, ref } from 'vue'
import RemoteService from '@/services/RemoteService'
import { useRoleStore } from '@/stores/role'
import { useUserStore } from '@/stores/user'
import PageHeader from '@/components/PageHeader.vue'
import { notify } from '@/services/notify'
import { formatDate, formatGrade, gradeColor } from '@/services/format'

const role = useRoleStore()
const userStore = useUserStore()
const me = computed(() => userStore.user!.id)

const loading = ref(true)
const saving = ref(false)
const requests = ref<any[]>([])
const ucs = ref<any[]>([])
const myEvaluations = ref<any[]>([])
const tab = ref('todo')

const STATUS: Record<string, { label: string; color: string }> = {
  PENDING: { label: 'Por analisar', color: 'warning' },
  APPROVED_BY_ASSISTANT: { label: 'Aprovado · aguarda nota', color: 'info' },
  REJECTED: { label: 'Rejeitado', color: 'error' },
  COMPLETED: { label: 'Concluído', color: 'success' }
}
const statusInfo = (s: string) => STATUS[s] ?? { label: s, color: 'secondary' }

const isRegenteOf = (ucId: number) => ucs.value.some((u) => u.id === ucId && u.profRegente?.id === me.value)
const canComplete = (r: any) => !role.isStudent && r.status === 'APPROVED_BY_ASSISTANT' && isRegenteOf(r.ucId)
const needsMe = (r: any) => (!role.isStudent && r.status === 'PENDING') || canComplete(r)
const isOpen = (r: any) => r.status === 'PENDING' || r.status === 'APPROVED_BY_ASSISTANT'

const tabs = computed(() =>
  role.isStudent
    ? [
        { value: 'todo', label: 'Em curso', count: requests.value.filter(isOpen).length, color: 'warning' },
        { value: 'done', label: 'Concluídos', count: 0, color: 'success' }
      ]
    : [
        { value: 'todo', label: 'A tratar', count: requests.value.filter(needsMe).length, color: 'warning' },
        { value: 'open', label: 'Em curso', count: 0, color: 'info' },
        { value: 'done', label: 'Histórico', count: 0, color: 'success' }
      ]
)
const visible = computed(() => {
  const r = requests.value
  if (tab.value === 'todo') return role.isStudent ? r.filter(isOpen) : r.filter(needsMe)
  if (tab.value === 'open') return r.filter(isOpen)
  return r.filter((x) => !isOpen(x))
})

const headers = computed(() => [
  { title: 'Avaliação', key: 'evaluationTitle' },
  ...(role.isStudent ? [] : [{ title: 'Aluno', key: 'studentName' }]),
  { title: 'Motivo', key: 'reason', sortable: false },
  { title: 'Nota', key: 'grades', sortable: false },
  { title: 'Estado', key: 'status' },
  { title: 'Pedido', key: 'createdAt' },
  { title: '', key: 'actions', sortable: false, align: 'end' as const }
])

async function load() {
  loading.value = true
  try {
    if (role.isStudent) {
      const [reqs, evs] = await Promise.all([
        RemoteService.getActiveRevisions(me.value),
        RemoteService.getEvaluationsWithGrades(me.value)
      ])
      requests.value = reqs
      myEvaluations.value = evs
    } else {
      ucs.value = (await RemoteService.getMyUCs()) as any[]
      const lists = await Promise.all(ucs.value.map((u) => RemoteService.getRevisionsByUC(u.id)))
      requests.value = lists.flat().sort((a, b) => +new Date(b.createdAt) - +new Date(a.createdAt))
    }
  } finally {
    loading.value = false
  }
}
onMounted(load)

// ---- aluno ----
const createDialog = ref(false)
const form = ref({ evaluationId: null as number | null, reason: '' })
const eligible = computed(() =>
  myEvaluations.value
    .filter((e) => e.grade != null && !requests.value.some((r) => r.evaluationId === e.id && isOpen(r)))
    .map((e) => ({ id: e.id, label: `${e.title} — ${e.ucName} (nota ${formatGrade(e.grade)})` }))
)
function openCreate() {
  form.value = { evaluationId: null, reason: '' }
  createDialog.value = true
}
async function create() {
  saving.value = true
  try {
    await RemoteService.createRevisionRequest({ evaluationId: form.value.evaluationId!, studentId: me.value, reason: form.value.reason })
    notify.success('Pedido de revisão enviado.')
    createDialog.value = false
    await load()
  } catch { /* erro mostrado */ } finally {
    saving.value = false
  }
}

// ---- docentes ----
const selected = ref<any>(null)
const details = ref<any>(null)
const comments = ref('')
const reviewDialog = ref(false)
const reviewApprove = ref(true)
const gradeDialog = ref(false)
const newGrade = ref<number>(0)

function openReview(r: any, approve: boolean) {
  selected.value = r
  reviewApprove.value = approve
  comments.value = ''
  reviewDialog.value = true
}
function openGrade(r: any) {
  selected.value = r
  newGrade.value = r.originalGrade ?? 0
  comments.value = ''
  gradeDialog.value = true
}
async function submitReview() {
  saving.value = true
  try {
    await RemoteService.reviewRevision(selected.value.id, reviewApprove.value, comments.value)
    notify.success(reviewApprove.value ? 'Pedido aprovado — aguarda nota do regente.' : 'Pedido rejeitado.')
    reviewDialog.value = false
    await load()
  } catch { /* */ } finally {
    saving.value = false
  }
}
async function submitGrade() {
  saving.value = true
  try {
    await RemoteService.completeRevision(selected.value.id, newGrade.value, comments.value)
    notify.success('Nova nota atribuída. O aluno foi notificado.')
    gradeDialog.value = false
    await load()
  } catch { /* */ } finally {
    saving.value = false
  }
}

const RequestSummary = defineComponent({
  props: { r: { type: Object, required: true } },
  setup(props) {
    return () =>
      h('div', { class: 'summary mb-4' }, [
        h('div', { class: 'text-subtitle-2' }, `${props.r.evaluationTitle} · ${props.r.ucName}`),
        h('div', { class: 'text-caption text-medium-emphasis mb-2' },
          `${props.r.studentName} (${props.r.studentUsername}) · nota atual ${formatGrade(props.r.originalGrade)}`),
        h('div', { class: 'text-body-2' }, props.r.reason)
      ])
  }
})
</script>

<style scoped>
.cell-main {
  font-weight: 500;
  white-space: nowrap;
}
.cell-sub {
  font-size: 0.78rem;
  color: rgb(var(--v-theme-muted));
  white-space: nowrap;
  max-width: 200px;
  overflow: hidden;
  text-overflow: ellipsis;
}
.reason {
  max-width: 300px;
  color: rgba(var(--v-theme-on-surface), 0.75);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
:deep(.summary) {
  padding: 12px 14px;
  border-radius: 10px;
  background: rgb(var(--v-theme-surface-variant));
}
</style>
