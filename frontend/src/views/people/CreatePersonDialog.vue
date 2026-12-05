<template>
  <div class="pa-4 text-center">
    <v-dialog v-model="internalDialog" max-width="400">
      <v-card prepend-icon="mdi-account" :title="editMode ? 'Editar Pessoa' : 'Nova Pessoa'">
        <v-card-text>
          <v-text-field label="Nome*" required v-model="formPerson.name"></v-text-field>
          <v-text-field label="Identificador*" required v-model="formPerson.username"></v-text-field>
          <v-select
            :items="['Administrador', 'Professor Regente', 'Professor Assistente', 'Aluno']"
            label="Categoria*"
            required
            v-model="formPerson.type"
          ></v-select>
          <v-select
            :items="courses"
            item-title="name"
            label="Curso"
            required
            v-model="formPerson.curso"
            :return-object="true"
          />
          <v-text-field label="Email" required v-model="formPerson.email"></v-text-field>
          <v-text-field :label="editMode ? 'Nova password (deixe vazio para manter)' : 'Password (mín. 8 caracteres)'" type="password" autocomplete="new-password" v-model="formPerson.password"></v-text-field>
        </v-card-text>
        <v-divider></v-divider>
        <v-card-actions>
          <v-spacer></v-spacer>
          <v-btn text="Fechar" variant="plain" @click="closeDialog"></v-btn>
          <v-btn
            color="primary"
            :text="editMode ? 'Salvar Edição' : 'Salvar'"
            variant="tonal"
            @click="savePerson"
          ></v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, watch, onMounted } from 'vue'
import type PersonDto from '../../models/PersonDto'
import type CourseDto from '../../models/CourseDto'
import RemoteService from '../../services/RemoteService'

const props = defineProps<{ openDialog: boolean, editMode: boolean, person: PersonDto | null }>()

const emit = defineEmits(['person-saved', 'close'])

const internalDialog = ref(false)
const formPerson = ref<PersonDto>({
  name: '', username: '', type: '', curso: null, email: '', password: '', UCs: [], ucsRegente: [], ucsAssist: []
})
const courses = ref<CourseDto[]>([])

onMounted(async () => {
  courses.value = await RemoteService.getCourses()
})

watch(() => props.openDialog, (val) => {
  internalDialog.value = val
  if (val) {
    if (props.editMode && props.person) {
      formPerson.value = { ...props.person }
    } else {
      formPerson.value = { name: '', username: '', type: '', curso: null, email: '', password: '', UCs: [], ucsRegente: [], ucsAssist: [] }
    }
  }
})

const typeMappings = {
  'Administrador': 'ADMINISTRATOR',
  'Professor Regente': 'MAIN_TEACHER',
  'Professor Assistente': 'TEACHING_ASSISTANT',
  'Aluno': 'STUDENT'
}

import { useAppearanceStore } from '@/stores/appearance'
const appearanceStore = useAppearanceStore()

const savePerson = async () => {
  try {
    formPerson.value.type = typeMappings[formPerson.value.type as keyof typeof typeMappings] || formPerson.value.type
    if (props.editMode && props.person?.id != null) {
      await RemoteService.updatePerson(props.person.id, formPerson.value)
    } else {
      await RemoteService.createPerson(formPerson.value)
    }
    emit('person-saved')
    internalDialog.value = false
  } catch (error: any) {
    let msg = 'Erro ao salvar pessoa.'
    if (error?.response?.data?.message) {
      msg = error.response.data.message
    } else if (error?.message) {
      msg = error.message
    }
    appearanceStore.notify(msg, 'error')
  }
}

function closeDialog() {
  emit('close')
  internalDialog.value = false
}
</script>
