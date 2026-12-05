<template>
  <div>
  <v-row align="center" class="mb-4">
    <v-col>
      <PageHeader class="mb-0" title="Pessoas" subtitle="Alunos, docentes e administradores" icon="mdi-account-group-outline" />
    </v-col>
    <v-col cols="auto" class="d-flex align-center mb-4">
      <CreatePersonDialog
        :openDialog="personDialog"
        :editMode="editMode"
        :person="selectedPerson"
        @close="closeDialog"
        @person-saved="onPersonSaved"
      />
      <DeletePersonDialog
        :openDialog="deleteDialog"
        :person="personToDelete"
        @confirm="confirmDeletePerson"
        @close="closeDeleteDialog"
      />
      <v-btn
        variant="flat"
        prepend-icon="mdi-plus"
        text="Adicionar Pessoa"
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
    :items="people"
    :search="search"
    :loading="loading"
    :custom-filter="fuzzySearch"
    item-key="id"
    class="text-left"
    no-data-text="Sem pessoas a apresentar."
  >
    <template v-slot:[`item.type`]="{ item }">
      <v-chip v-if="item.type === 'ADMINISTRATOR'" color="secondary" variant="tonal" size="small">
        Administrador
      </v-chip>
      <v-chip v-else-if="item.type === 'MAIN_TEACHER'" color="accent" variant="tonal" size="small">
        Professor Regente
      </v-chip>
      <v-chip v-else-if="item.type === 'TEACHING_ASSISTANT'" color="info" variant="tonal" size="small">
        Professor Assistente
      </v-chip>
      <v-chip v-else color="green" variant="tonal" size="small">
        Aluno
      </v-chip>
    </template>
    <template v-slot:[`item.actions`]="{ item }">
      <v-btn icon="mdi-pencil-outline" size="small" variant="text" title="Editar" @click.stop="editPerson(item)" />
      <v-btn icon="mdi-delete-outline" size="small" variant="text" color="error" title="Remover" @click.stop="openDeleteDialog(item)" />
    </template>
  </v-data-table>
  </v-card>
  </div>
</template>

<script setup lang="ts">
import PageHeader from '@/components/PageHeader.vue'
import type PersonDto from '../../models/PersonDto'
import RemoteService from '../../services/RemoteService'
import CreatePersonDialog from './CreatePersonDialog.vue'
import DeletePersonDialog from './DeletePersonDialog.vue'
import { reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
const search = ref(typeof route.query.q === 'string' ? route.query.q : '')
watch(() => route.query.q, (q) => { if (typeof q === 'string') search.value = q })
let loading = ref(true)
const headers = [
  { title: 'ID', key: 'id', value: 'id', sortable: true, filterable: false },
  {
    title: 'Nome',
    key: 'name',
    value: 'name',
    sortable: true,
    filterable: true
  },
  {
    title: 'Identificador',
    key: 'username',
    value: 'username',
    sortable: true,
    filterable: true
  },
  {
    title: 'Tipo',
    key: 'type',
    value: 'type',
    sortable: true,
    filterable: true
  },
  {
    title: 'Ações',
    key: 'actions',
    value: 'actions',
    sortable: false,
    filterable: false
  }
]

const people: PersonDto[] = reactive([])
const personDialog = ref(false)
const editMode = ref(false)
const selectedPerson = ref<PersonDto | null>(null)
const deleteDialog = ref(false)
const personToDelete = ref<PersonDto | null>(null)

getPeople()
async function getPeople() {
  people.splice(0, people.length)
  people.push(...(await RemoteService.getPeople()))
  loading.value = false
  console.log(people)
}

function openCreateDialog() {
  selectedPerson.value = {
    name: '', username: '', type: '', curso: null, email: '', password: '', UCs: [], ucsRegente: [], ucsAssist: []
  }
  editMode.value = false
  personDialog.value = true
}

function editPerson(person: PersonDto) {
  selectedPerson.value = { ...person }
  editMode.value = true
  personDialog.value = true
}

function closeDialog() {
  personDialog.value = false
}

function onPersonSaved() {
  getPeople()
  closeDialog()
}

function openDeleteDialog(person: PersonDto) {
  personToDelete.value = person
  deleteDialog.value = true
}
function closeDeleteDialog() {
  deleteDialog.value = false
}
async function confirmDeletePerson() {
  if (personToDelete.value?.id != null) {
    await RemoteService.deletePerson(personToDelete.value.id)
    getPeople()
    closeDeleteDialog()
  }
}

const fuzzySearch = (value: string, search: string) => {
  let searchRegex = new RegExp(search.split('').join('.*'), 'i')
  return searchRegex.test(value)
}
</script>
