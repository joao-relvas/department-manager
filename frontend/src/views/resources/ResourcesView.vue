<template>
  <v-card>
    <v-card-title class="pt-4 px-5 d-flex align-center">
      Recursos
      <v-spacer />
      <v-btn v-if="isStaff" color="primary" variant="flat" prepend-icon="mdi-upload" @click="openUpload">Adicionar recurso</v-btn>
    </v-card-title>
    <v-card-text>
      <v-skeleton-loader v-if="loading" type="list-item-two-line@3" />
      <EmptyState v-else-if="!resources.length" icon="mdi-folder-open-outline" title="Sem recursos" :text="isStaff ? 'Partilhe slides, enunciados ou outros materiais com os alunos.' : 'Os docentes ainda não partilharam materiais.'" />
      <v-row v-else dense>
        <v-col v-for="r in resources" :key="r.id" cols="12" sm="6" lg="4">
          <v-card variant="outlined" class="pa-4 resource-card h-100">
            <div class="d-flex ga-3 align-start">
              <v-avatar :color="fileColor(r.fileName)" variant="tonal" rounded="lg"><v-icon :icon="fileIcon(r.fileName)" /></v-avatar>
              <div class="flex-grow-1" style="min-width: 0">
                <div class="font-weight-medium text-truncate">{{ r.title }}</div>
                <div class="text-caption text-medium-emphasis text-truncate">{{ r.fileName }} · {{ formatSize(r.fileSize) }}</div>
                <div class="text-caption text-medium-emphasis">{{ formatDate(r.createdAt) }}</div>
              </div>
            </div>
            <div class="d-flex justify-end ga-1 mt-3">
              <v-btn v-if="isStaff" icon="mdi-delete-outline" size="small" variant="text" color="error" title="Remover" @click="toDelete = r" />
              <v-btn size="small" variant="tonal" color="primary" prepend-icon="mdi-download" :loading="downloading === r.id" @click="download(r)">Descarregar</v-btn>
            </div>
          </v-card>
        </v-col>
      </v-row>
    </v-card-text>
  </v-card>

  <v-dialog v-model="uploadDialog" max-width="480">
    <v-card>
      <v-card-title class="pt-5 px-6">Adicionar recurso</v-card-title>
      <v-card-text class="px-6">
        <v-text-field v-model="title" label="Título" class="mb-2" />
        <v-file-input v-model="file" label="Ficheiro" prepend-icon="" prepend-inner-icon="mdi-paperclip" show-size
          accept=".pdf,.doc,.docx,.ppt,.pptx,.xls,.xlsx,.txt,.md,.zip,.png,.jpg,.jpeg" hint="PDF, Office, imagens, TXT, MD ou ZIP" persistent-hint />
      </v-card-text>
      <v-card-actions class="px-6 pb-5">
        <v-spacer />
        <v-btn variant="text" @click="uploadDialog = false">Cancelar</v-btn>
        <v-btn color="primary" variant="flat" :loading="saving" :disabled="!title.trim() || !pickedFile" @click="upload">Carregar</v-btn>
      </v-card-actions>
    </v-card>
  </v-dialog>

  <v-dialog :model-value="!!toDelete" max-width="420" @update:model-value="toDelete = null">
    <v-card v-if="toDelete">
      <v-card-title class="pt-5 px-6">Remover recurso?</v-card-title>
      <v-card-text class="px-6">"{{ toDelete.title }}" deixará de estar disponível para os alunos.</v-card-text>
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
import { formatDate, formatSize } from '@/services/format'

const route = useRoute()
const userStore = useUserStore()
const ucId = Number(route.params.id)
const loading = ref(true)
const saving = ref(false)
const uc = ref<any>(null)
const resources = ref<any[]>([])
const downloading = ref<number | null>(null)

const isStaff = computed(
  () => !!uc.value && (uc.value.profRegente?.id === userStore.user?.id || (uc.value.profAssist ?? []).some((a: any) => a.id === userStore.user?.id))
)

const ext = (n?: string) => (n ?? '').split('.').pop()?.toLowerCase() ?? ''
const fileIcon = (n?: string) =>
  ({ pdf: 'mdi-file-pdf-box', doc: 'mdi-file-word-outline', docx: 'mdi-file-word-outline', ppt: 'mdi-file-powerpoint-outline', pptx: 'mdi-file-powerpoint-outline',
     xls: 'mdi-file-excel-outline', xlsx: 'mdi-file-excel-outline', zip: 'mdi-folder-zip-outline', png: 'mdi-file-image-outline', jpg: 'mdi-file-image-outline', jpeg: 'mdi-file-image-outline' } as Record<string, string>)[ext(n)] ?? 'mdi-file-outline'
const fileColor = (n?: string) =>
  ({ pdf: 'error', doc: 'info', docx: 'info', ppt: 'warning', pptx: 'warning', xls: 'success', xlsx: 'success' } as Record<string, string>)[ext(n)] ?? 'secondary'

async function load() {
  loading.value = true
  try {
    ;[uc.value, resources.value] = await Promise.all([RemoteService.getUCById(ucId), RemoteService.getResourcesByUC(ucId)])
  } finally {
    loading.value = false
  }
}
onMounted(load)

async function download(r: any) {
  downloading.value = r.id
  try {
    await RemoteService.downloadResource(r)
  } catch { /* */ } finally {
    downloading.value = null
  }
}

const uploadDialog = ref(false)
const title = ref('')
const file = ref<File | File[] | null>(null)
const pickedFile = computed(() => (Array.isArray(file.value) ? file.value[0] : file.value))
function openUpload() {
  title.value = ''
  file.value = null
  uploadDialog.value = true
}
async function upload() {
  saving.value = true
  try {
    const fd = new FormData()
    fd.append('ucId', String(ucId))
    fd.append('title', title.value.trim())
    fd.append('file', pickedFile.value as File)
    await RemoteService.createResource(fd)
    notify.success('Recurso adicionado.')
    uploadDialog.value = false
    await load()
  } catch { /* */ } finally {
    saving.value = false
  }
}

const toDelete = ref<any>(null)
async function remove() {
  saving.value = true
  try {
    await RemoteService.deleteResource(toDelete.value.id)
    notify.success('Recurso removido.')
    toDelete.value = null
    await load()
  } catch { /* */ } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.resource-card {
  border-color: rgba(var(--v-border-color), var(--v-border-opacity)) !important;
}
</style>
