<template>
  <div class="pa-4 text-center">
    <v-dialog v-model="internalDialog" max-width="400">
      <v-card prepend-icon="mdi-book" :title="editMode ? 'Editar Curso' : 'Novo Curso'">
        <v-card-text>
          <v-text-field label="Código*" required v-model="formCourse.code"></v-text-field>
          <v-text-field label="Nome*" required v-model="formCourse.name"></v-text-field>
          <v-text-field label="Duração (anos)*" type="number" required v-model.number="formCourse.duration"></v-text-field>
          <v-select
            v-model="formCourse.ucs"
            :items="allUCs"
            item-title="name"
            item-value="id"
            label="Unidades Curriculares"
            multiple
            chips
            clearable
            return-object
            class="mt-4"
          ></v-select>
        </v-card-text>

        <v-divider></v-divider>

        <v-card-actions>
          <v-spacer></v-spacer>

          <v-btn text="Fechar" variant="plain" @click="closeDialog"></v-btn>

          <v-btn
            color="primary"
            :text="editMode ? 'Salvar Edição' : 'Salvar'"
            variant="tonal"
            @click="saveCourse"
          ></v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>
  </div>
</template>


<script setup lang="ts">
import { ref, watch, onMounted } from 'vue'
import type CourseDto from '../../models/CourseDto'
import type UCDto from '../../models/UCDto'
import RemoteService from '../../services/RemoteService'

const props = defineProps<{ openDialog: boolean, editMode: boolean, course: CourseDto | null }>()
const emit = defineEmits(['course-saved', 'close'])

const internalDialog = ref(false)
const formCourse = ref<CourseDto & { ucs?: UCDto[] }>({ code: '', name: '', duration: 1, ucs: [] })
const allUCs = ref<UCDto[]>([])
onMounted(async () => {
  allUCs.value = await RemoteService.getUCs()
})

watch(() => props.openDialog, (val) => {
  internalDialog.value = val
  if (val) {
    if (props.editMode && props.course) {
      formCourse.value = { ...props.course }
      if (props.course.ucs) {
        formCourse.value.ucs = props.course.ucs
      } else {
        formCourse.value.ucs = []
      }
    } else {
      formCourse.value = { code: '', name: '', duration: 1, ucs: [] }
    }
  }
})

const saveCourse = async () => {
  const payload = {
    ...formCourse.value,
    ucIds: (formCourse.value.ucs && formCourse.value.ucs.length > 0)
      ? formCourse.value.ucs.map(uc => uc.id)
      : []
  }
  if (props.editMode && props.course) {
    await RemoteService.updateCourse({ ...payload, id: props.course.id })
  } else {
    await RemoteService.createCourse(payload)
  }
  emit('course-saved')
  internalDialog.value = false
}

function closeDialog() {
  emit('close')
  internalDialog.value = false
}
</script>
