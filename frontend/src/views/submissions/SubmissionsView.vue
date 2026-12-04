<template>
  <div>
    <PageHeader
      :title="role.isStudent ? 'Entregas de projetos' : 'Entregas e correções'"
      :subtitle="role.isStudent ? 'Submeta os ficheiros dos seus projetos e consulte as notas' : 'Descarregue e avalie as entregas das suas UCs'"
      icon="mdi-tray-arrow-up"
    >
      <template #actions>
        <v-select v-model="ucFilter" :items="ucOptions" item-title="label" item-value="id" label="UC" density="compact"
          hide-details clearable style="min-width: 240px" />
      </template>
    </PageHeader>

    <v-skeleton-loader v-if="loading" type="card@2" />
    <v-card v-else-if="!projects.length">
      <EmptyState icon="mdi-folder-open-outline" title="Sem projetos" text="Não há projetos nas suas unidades curriculares." />
    </v-card>

    <v-expansion-panels v-else v-model="openPanels" multiple variant="accordion" class="projects">
      <v-expansion-panel v-for="p in projects" :key="p.id" :value="p.id" rounded="lg" elevation="0" class="project-panel">
        <v-expansion-panel-title>
          <div class="d-flex align-center ga-4 flex-grow-1 flex-wrap pr-2">
            <v-avatar color="accent" variant="tonal" rounded="lg"><v-icon icon="mdi-folder-zip-outline" /></v-avatar>
            <div class="flex-grow-1" style="min-width: 200px">
              <div class="text-subtitle-1 font-weight-medium">{{ p.title }}</div>
              <div class="text-caption text-medium-emphasis">{{ p.ucCode }} · {{ p.ucName }} · peso {{ p.weight }}%</div>
            </div>
            <div class="text-right">
              <v-chip size="small" variant="tonal" :color="isPast(p.dateTime) ? 'secondary' : 'warning'" prepend-icon="mdi-clock-outline">
                {{ isPast(p.dateTime) ? 'Prazo terminou' : 'Prazo' }} {{ formatDateTime(p.dateTime) }}
              </v-chip>
            </div>
            <template v-if="role.isStudent">
              <v-chip v-if="bestGrade(p.id) != null" :color="gradeColor(bestGrade(p.id))" variant="flat" size="small" class="font-weight-bold">
                {{ formatGrade(bestGrade(p.id)) }}
              </v-chip>
              <v-chip v-else-if="subsFor(p.id).length" color="success" variant="tonal" size="small" prepend-icon="mdi-check">Entregue</v-chip>
              <v-chip v-else color="secondary" variant="tonal" size="small">Por entregar</v-chip>
            </template>
            <v-chip v-else size="small" variant="tonal" :color="ungradedFor(p.id) ? 'warning' : 'success'">
              {{ subsFor(p.id).length }} entregas · {{ ungradedFor(p.id) }} por avaliar
            </v-chip>
          </div>
        </v-expansion-panel-title>

        <v-expansion-panel-text>
          <div v-if="p.notes" class="notes mb-4"><v-icon icon="mdi-information-outline" size="16" class="mr-1" />{{ p.notes }}</div>

          <!-- Upload (aluno) -->
          <div v-if="role.isStudent" class="upload-box mb-5">
            <div class="d-flex align-center ga-2 mb-3 text-body-2">
              <v-icon :icon="groupOf(p.id) ? 'mdi-account-group-outline' : 'mdi-account-outline'" size="18" />
              <span v-if="groupOf(p.id)">Entrega do grupo <strong>{{ groupOf(p.id).groupName }}</strong>
                ({{ groupOf(p.id).members.map((m: any) => m.name).join(', ') }})</span>
              <span v-else>Entrega individual</span>
            </div>
            <div class="d-flex ga-3 align-start flex-wrap">
              <v-file-input
                v-model="files[p.id]"
                label="Escolher ficheiro"
                prepend-icon=""
                prepend-inner-icon="mdi-paperclip"
                accept=".pdf,.zip,.rar,.7z,.tar,.gz,.doc,.docx,.txt,.md"
                hint="PDF, ZIP, RAR, 7Z, TAR, GZ, DOC(X), TXT ou MD"
                persistent-hint
                show-size
                style="min-width: 280px"
                class="flex-grow-1"
              />
              <v-btn color="primary" variant="flat" height="48" prepend-icon="mdi-upload" :loading="uploading[p.id]"
                :disabled="!pickFile(p.id)" @click="upload(p)">
                {{ subsFor(p.id).length ? 'Entregar nova versão' : 'Entregar' }}
              </v-btn>
            </div>
            <v-alert v-if="isPast(p.dateTime)" type="warning" density="compact" class="mt-3">
              O prazo já terminou — novas entregas ficam marcadas como atrasadas.
            </v-alert>
          </div>

          <v-table density="comfortable" class="subs-table">
            <thead>
              <tr>
                <th>Ficheiro</th>
                <th v-if="!role.isStudent">Aluno / grupo</th>
                <th>Entregue</th>
                <th>Estado</th>
                <th class="text-right">Nota</th>
                <th class="text-right"></th>
              </tr>
            </thead>
            <tbody>
              <tr v-if="!subsFor(p.id).length">
                <td :colspan="role.isStudent ? 5 : 6" class="text-center text-medium-emphasis py-6">Ainda não há entregas.</td>
              </tr>
              <tr v-for="s in subsFor(p.id)" :key="s.id">
                <td>
                  <div class="d-flex align-center ga-2">
                    <v-icon icon="mdi-file-outline" size="18" class="text-medium-emphasis" />
                    <span class="font-weight-medium">{{ s.fileName }}</span>
                    <span class="text-caption text-medium-emphasis">{{ formatSize(s.fileSize) }}</span>
                  </div>
                </td>
                <td v-if="!role.isStudent">
                  <div>{{ s.studentName }}</div>
                  <div v-if="s.groupName" class="text-caption text-medium-emphasis">Grupo {{ s.groupName }}</div>
                </td>
                <td>{{ formatDateTime(s.submissionDateTime) }}</td>
                <td><v-chip size="small" variant="tonal" :color="statusColor(s)">{{ statusLabel(s) }}</v-chip></td>
                <td class="text-right">
                  <v-chip v-if="s.grade != null" :color="gradeColor(s.grade)" variant="flat" size="small" class="font-weight-bold">{{ formatGrade(s.grade) }}</v-chip>
                  <span v-else class="text-medium-emphasis">—</span>
                </td>
                <td class="text-right text-no-wrap">
                  <v-btn icon="mdi-download" size="small" variant="text" title="Descarregar" @click="RemoteService.saveSubmission(s)" />
                  <v-btn v-if="!role.isStudent" size="small" variant="tonal" color="primary" class="ml-1" @click="openGrade(s, p)">
                    {{ s.grade != null ? 'Editar nota' : 'Avaliar' }}
                  </v-btn>
                  <v-tooltip v-else-if="s.comments" location="top" max-width="320">
                    <template #activator="{ props }"><v-btn v-bind="props" icon="mdi-comment-text-outline" size="small" variant="text" /></template>
                    {{ s.comments }}
                  </v-tooltip>
                </td>
              </tr>
            </tbody>
          </v-table>
        </v-expansion-panel-text>
      </v-expansion-panel>
    </v-expansion-panels>

    <v-dialog v-model="gradeDialog" max-width="480">
      <v-card v-if="grading">
        <v-card-title class="pt-5 px-6">Avaliar entrega</v-card-title>
        <v-card-subtitle class="px-6">{{ grading.project.title }} · {{ grading.sub.groupName ? `Grupo ${grading.sub.groupName}` : grading.sub.studentName }}</v-card-subtitle>
        <v-card-text class="px-6 pt-4">
          <v-text-field v-model.number="gradeValue" type="number" label="Nota (0–20)" min="0" max="20" step="0.1"
            :rules="[(v: number) => (v !== null && (v as any) !== '' && v >= 0 && v <= 20) || 'Entre 0 e 20']" class="mb-2" />
          <v-textarea v-model="gradeComments" label="Comentários para o aluno" rows="3" />
          <div v-if="grading.sub.groupName" class="text-caption text-medium-emphasis">A nota é aplicada a todos os membros do grupo.</div>
        </v-card-text>
        <v-card-actions class="px-6 pb-5">
          <v-spacer />
          <v-btn variant="text" @click="gradeDialog = false">Cancelar</v-btn>
          <v-btn color="primary" variant="flat" :loading="savingGrade" :disabled="!validGrade" @click="saveGrade">Guardar</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import RemoteService from '@/services/RemoteService'
import { useRoleStore } from '@/stores/role'
import { useUserStore } from '@/stores/user'
import PageHeader from '@/components/PageHeader.vue'
import EmptyState from '@/components/EmptyState.vue'
import { notify } from '@/services/notify'
import { formatDateTime, formatGrade, formatSize, gradeColor } from '@/services/format'

const role = useRoleStore()
const userStore = useUserStore()
const me = computed(() => userStore.user!.id)

const loading = ref(true)
const ucs = ref<any[]>([])
const evaluations = ref<any[]>([])
const submissions = ref<any[]>([])
const groups = ref<any[]>([])
const ucFilter = ref<number | null>(null)
const openPanels = ref<number[]>([])
const files = reactive<Record<number, File | File[] | null>>({})
const uploading = reactive<Record<number, boolean>>({})

const ucOptions = computed(() => ucs.value.map((u) => ({ id: u.id, label: `${u.code} — ${u.name}` })))
const projects = computed(() =>
  evaluations.value
    .filter((e) => e.type === 'PROJETO' && (!ucFilter.value || e.ucId === ucFilter.value))
    .sort((a, b) => +new Date(a.dateTime) - +new Date(b.dateTime))
)
const subsFor = (id: number) => submissions.value.filter((s) => s.evaluationId === id)
const ungradedFor = (id: number) => subsFor(id).filter((s) => s.grade == null).length
const bestGrade = (id: number) => {
  const g = subsFor(id).map((s) => s.grade).filter((x) => x != null)
  return g.length ? Math.max(...g) : null
}
const groupOf = (evaluationId: number) => groups.value.find((g) => g.evaluationId === evaluationId)
const isPast = (d: string) => new Date(d) < new Date()
const pickFile = (id: number): File | null => {
  const f = files[id]
  return Array.isArray(f) ? f[0] ?? null : f ?? null
}
const statusLabel = (s: any) => (s.grade != null ? 'Avaliada' : s.status === 'LATE' ? 'Atrasada' : 'Entregue')
const statusColor = (s: any) => (s.grade != null ? 'success' : s.status === 'LATE' ? 'error' : 'info')

async function load() {
  loading.value = true
  try {
    ucs.value = (await RemoteService.getMyUCs()) as any[]
    evaluations.value = (await Promise.all(ucs.value.map((u) => RemoteService.getEvaluationsByUC(u.id)))).flat()
    if (role.isStudent) {
      ;[submissions.value, groups.value] = await Promise.all([
        RemoteService.getSubmissionsByStudent(me.value),
        RemoteService.getGroupsOfStudent(me.value)
      ])
    } else {
      submissions.value = await RemoteService.getSubmissionsForTeacher(me.value)
    }
    // abre automaticamente o primeiro projeto com prazo futuro
    const next = projects.value.find((p) => !isPast(p.dateTime)) ?? projects.value[0]
    if (next && !openPanels.value.length) openPanels.value = [next.id]
  } finally {
    loading.value = false
  }
}
onMounted(load)

async function upload(p: any) {
  const file = pickFile(p.id)
  if (!file) return
  uploading[p.id] = true
  try {
    const created = await RemoteService.uploadSubmission(p.id, file)
    submissions.value = [created, ...submissions.value]
    files[p.id] = null
    notify.success(created.status === 'LATE' ? 'Entrega registada (fora do prazo).' : 'Entrega registada com sucesso.')
  } catch { /* erro mostrado */ } finally {
    uploading[p.id] = false
  }
}

// ---- avaliação (docentes) ----
const gradeDialog = ref(false)
const grading = ref<{ sub: any; project: any } | null>(null)
const gradeValue = ref<number | null>(null)
const gradeComments = ref('')
const savingGrade = ref(false)
const validGrade = computed(() => gradeValue.value !== null && (gradeValue.value as any) !== '' && gradeValue.value >= 0 && gradeValue.value <= 20)

function openGrade(sub: any, project: any) {
  grading.value = { sub, project }
  gradeValue.value = sub.grade
  gradeComments.value = sub.comments ?? ''
  gradeDialog.value = true
}
async function saveGrade() {
  if (!grading.value || !validGrade.value) return
  savingGrade.value = true
  try {
    const updated = await RemoteService.gradeSubmission(grading.value.sub.id, Number(gradeValue.value), gradeComments.value)
    submissions.value = submissions.value.map((s) => (s.id === updated.id ? updated : s))
    notify.success('Nota guardada. O aluno foi notificado.')
    gradeDialog.value = false
  } catch { /* */ } finally {
    savingGrade.value = false
  }
}
</script>

<style scoped>
.project-panel {
  border: 1px solid rgba(var(--v-border-color), var(--v-border-opacity));
  margin-bottom: 12px;
}
.project-panel::after {
  display: none;
}
.upload-box {
  padding: 16px;
  border-radius: 12px;
  border: 1px dashed rgba(var(--v-theme-primary), 0.45);
  background: rgba(var(--v-theme-primary), 0.04);
}
.notes {
  font-size: 0.9rem;
  color: rgb(var(--v-theme-on-surface-variant));
}
.subs-table {
  border: 1px solid rgba(var(--v-border-color), var(--v-border-opacity));
  border-radius: 10px;
  overflow: hidden;
}
</style>
