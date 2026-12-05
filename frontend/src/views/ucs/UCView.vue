<template>
  <div>
  <v-row class="mb-4">
    <v-col class="d-flex align-center">
      <PageHeader class="mb-0" title="Unidades curriculares" subtitle="Planos, regentes e cursos associados" icon="mdi-book-open-page-variant-outline" />
    </v-col>
    <v-col cols="auto" class="d-flex align-center">
      <CreateUCDialog
        :openDialog="ucDialog"
        :editMode="editMode"
        :uc="selectedUC"
        @close="closeDialog"
        @uc-saved="onUCSaved"
      />
      <DeleteUCDialog
        :openDialog="deleteDialog"
        :uc="ucToDelete"
        @confirm="confirmDeleteUC"
        @close="closeDeleteDialog"
      />
      <v-btn
        v-if="roleStore.currentRole === 'administrator'"
        variant="flat"
        prepend-icon="mdi-plus"
        text="Adicionar UC"
        color="primary"
        @click="openCreateDialog"
      ></v-btn>
    </v-col>
  </v-row>

  <v-card>
    <div class="pa-4 pb-2">
      <v-text-field
        v-model="search"
        placeholder="Pesquisar…"
        prepend-inner-icon="mdi-magnify"
        density="compact"
        hide-details
        clearable
        style="max-width: 360px"
      />
    </div>

  <v-data-table
    :headers="headers"
    :items="ucs"
    :search="search"
    :loading="loading"
    :custom-filter="fuzzySearch"
    item-key="id"
    class="text-left"
    no-data-text="Sem UCs a apresentar."
    @click:row="onRowClick"
  >
    <template v-slot:[`item.cursos`]="{ item }">
      <span v-if="item.cursos && item.cursos.length">
        <v-chip
          v-for="curso in item.cursos"
          :key="curso.id"
          class="ma-1"
          color="primary"
          size="small"
        >
          {{ curso.name }}
        </v-chip>
      </span>
      <span v-else>-</span>
    </template>
    <template v-slot:[`item.profRegente`]="{ item }">
      <span v-if="item.profRegente && item.profRegente.name">
        {{ item.profRegente.name }}
      </span>
      <span v-else>-</span>
    </template>
    <template v-if="roleStore.currentRole === 'administrator'" v-slot:[`item.actions`]="{ item }">
      <v-btn icon="mdi-pencil-outline" size="small" variant="text" title="Editar" @click.stop="editUC(item)" />
      <v-btn icon="mdi-delete-outline" size="small" variant="text" color="error" title="Remover" @click.stop="openDeleteDialog(item)" />
    </template>
  </v-data-table>
  </v-card>
  </div>
</template>

<script setup lang="ts">
import PageHeader from '@/components/PageHeader.vue'
import type UCDto from '../../models/UCDto'
import RemoteService from '../../services/RemoteService'
import CreateUCDialog from './CreateUCDialog.vue'
import DeleteUCDialog from './DeleteUCDialog.vue'
import { reactive, ref, computed } from 'vue'
import { useRouter } from 'vue-router'
import { useRoleStore } from '../../stores/role'
import { useUserStore } from '../../stores/user'

const roleStore = useRoleStore()
const userStore = useUserStore()

let search = ref('')
let loading = ref(true)
const headers = [
  { title: 'Código', key: 'code', value: 'code', sortable: true, filterable: true },
  { title: 'Nome', key: 'name', value: 'name', sortable: true, filterable: true },
  { title: 'Semestre', key: 'semester', value: 'semester', sortable: true, filterable: true },
  { title: 'ECTS', key: 'ects', value: 'ects', sortable: true, filterable: true },
  { title: 'Cursos', key: 'cursos', value: 'cursos', sortable: false, filterable: false },
  { title: 'Professor Regente', key: 'profRegente', value: 'profRegente', sortable: false, filterable: false },
  ...(roleStore.currentRole === 'administrator' ? [{ title: 'Ações', key: 'actions', value: 'actions', sortable: false, filterable: false }] : [])
]

const ucs: UCDto[] = reactive([])
const ucDialog = ref(false)
const editMode = ref(false)
const selectedUC = ref<UCDto | null>(null)
const router = useRouter()

getUCs()
async function getUCs() {
  ucs.splice(0, ucs.length)
  try {
    // Sempre mostra todas as UCs, independente do papel do usuário
    const ucsList = roleStore.isAdministrator ? await RemoteService.getUCs() : await RemoteService.getMyUCs()
    ucs.push(...ucsList)
  } catch (error) {
    console.error('Erro ao buscar UCs:', error)
  }
  loading.value = false
}

function openCreateDialog() {
  selectedUC.value = { code: '', name: '', semester: 1, ects: 6 }
  editMode.value = false
  ucDialog.value = true
}

function editUC(uc: UCDto) {
  selectedUC.value = { ...uc }
  editMode.value = true
  ucDialog.value = true
}

function closeDialog() {
  ucDialog.value = false
}

function onUCSaved() {
  getUCs()
  closeDialog()
}

const deleteDialog = ref(false)
const ucToDelete = ref<UCDto | null>(null)

function openDeleteDialog(uc: UCDto) {
  ucToDelete.value = uc
  deleteDialog.value = true
}
function closeDeleteDialog() {
  deleteDialog.value = false
}
async function confirmDeleteUC() {
  if (ucToDelete.value?.id != null) {
    await RemoteService.deleteUC(ucToDelete.value.id)
    getUCs()
    closeDeleteDialog()
  }
}

const fuzzySearch = (value: string, search: string) => {
  let searchRegex = new RegExp(search.split('').join('.*'), 'i')
  return searchRegex.test(value)
}

const onRowClick = (event: any, row: any) => {
  console.log('Contexto do clique:', row)
  const id = row?.item?.id
  if (id !== undefined) {
    router.push(`/ucs/${id}`)
  } else {
    console.error('ID da UC não encontrado:', row)
  }
}

function onUCButtonClick() {
  // ação do botão UCs, pode ser navegação ou abrir um painel
  // por enquanto só loga
  console.log('Botão UCs clicado')
}
</script>