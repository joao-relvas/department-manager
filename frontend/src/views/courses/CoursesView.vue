<template>
  <div>
  <v-row class="mb-4">
    <v-col class="d-flex align-center">
      <PageHeader class="mb-0" title="Cursos" subtitle="Cursos e respetivas unidades curriculares" icon="mdi-school-outline" />
    </v-col>
    <v-col cols="auto" class="d-flex align-center">
      <CreateCourseDialog
        :openDialog="dialog"
        :editMode="editMode"
        :course="selectedCourse"
        @close="closeDialog"
        @course-saved="onCourseSaved"
      />
      <DeleteCourseDialog
        :openDialog="deleteDialog"
        :course="courseToDelete"
        @confirm="confirmDeleteCourse"
        @close="closeDeleteDialog"
      />
      <v-btn
        variant="flat"
        prepend-icon="mdi-plus"
        text="Adicionar Curso"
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
    :items="courses"
    :search="search"
    :loading="loading"
    :custom-filter="fuzzySearch"
    item-key="id"
    class="text-left"
    no-data-text="Sem cursos a apresentar."
  >
    <template v-slot:[`item.actions`]="{ item }">
      <v-btn icon="mdi-pencil-outline" size="small" variant="text" title="Editar" @click.stop="editCourse(item)" />
      <v-btn icon="mdi-delete-outline" size="small" variant="text" color="error" title="Remover" @click.stop="openDeleteDialog(item)" />
    </template>
  </v-data-table>
  </v-card>
  </div>
</template>

<script setup lang="ts">
import PageHeader from '@/components/PageHeader.vue'
import type CourseDto from '@/models/CourseDto'
import RemoteService from '@/services/RemoteService'
import CreateCourseDialog from './CreateCourseDialog.vue'
import DeleteCourseDialog from './DeleteCourseDialog.vue'
import { reactive, ref } from 'vue'

let search = ref('')
let loading = ref(true)
const headers = [
  { title: 'Código', key: 'code', value: 'code', sortable: true, filterable: true },
  { title: 'Nome', key: 'name', value: 'name', sortable: true, filterable: true },
  { title: 'Duração', key: 'duration', value: 'duration', sortable: true, filterable: true },
  { title: 'Ações', key: 'actions', value: 'actions', sortable: false, filterable: false }
]

const courses: CourseDto[] = reactive([])
const dialog = ref(false)
const editMode = ref(false)
const selectedCourse = ref<CourseDto | null>(null)

getCourses()
async function getCourses() {
  courses.splice(0, courses.length)
  courses.push(...(await RemoteService.getCourses()))
  loading.value = false
}

function openCreateDialog() {
  selectedCourse.value = { code: '', name: '', duration: 1, ucs: [] }
  editMode.value = false
  dialog.value = true
}

function editCourse(course: CourseDto) {
  selectedCourse.value = { ...course }
  editMode.value = true
  dialog.value = true
}

function closeDialog() {
  dialog.value = false
}

function onCourseSaved() {
  getCourses()
  closeDialog()
}

const deleteCourse = async (course: CourseDto) => {
  if (course.id != null && confirm(`Tem certeza que deseja excluir o curso "${course.name}"?`)) {
    await RemoteService.deleteCourse(course.id)
    getCourses()
  }
}

const deleteDialog = ref(false)
const courseToDelete = ref<CourseDto | null>(null)

function openDeleteDialog(course: CourseDto) {
  courseToDelete.value = course
  deleteDialog.value = true
}
function closeDeleteDialog() {
  deleteDialog.value = false
}
async function confirmDeleteCourse() {
  if (courseToDelete.value?.id != null) {
    await RemoteService.deleteCourse(courseToDelete.value.id)
    getCourses()
    closeDeleteDialog()
  }
}

const fuzzySearch = (value: string, search: string) => {
  let searchRegex = new RegExp(search.split('').join('.*'), 'i')
  return searchRegex.test(value)
}
</script>