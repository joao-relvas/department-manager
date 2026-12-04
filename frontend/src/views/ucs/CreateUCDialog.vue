<template>
  <div class="pa-4 text-center">
    <v-dialog v-model="internalDialog" max-width="400">
      <v-card prepend-icon="mdi-book" :title="editMode ? 'Editar UC' : 'Nova UC'">
        <v-card-text>
          <v-text-field label="Código*" required v-model="formUC.code"></v-text-field>
          <v-text-field label="Nome*" required v-model="formUC.name"></v-text-field>
          <v-text-field label="Semestre*" type="number" required v-model.number="formUC.semester"></v-text-field>
          <v-text-field label="ECTS*" type="number" required v-model.number="formUC.ects"></v-text-field>
        </v-card-text>
        <v-divider></v-divider>
        <v-card-actions>
          <v-spacer></v-spacer>
          <v-btn text="Fechar" variant="plain" @click="closeDialog"></v-btn>
          <v-btn
            color="primary"
            :text="editMode ? 'Salvar Edição' : 'Salvar'"
            variant="tonal"
            @click="saveUC"
          ></v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import type UCDto from '../../models/UCDto'
import RemoteService from '../../services/RemoteService'

const props = defineProps<{ openDialog: boolean, editMode: boolean, uc: UCDto | null }>()
const emit = defineEmits(['uc-saved', 'close'])

const internalDialog = ref(false)
const formUC = ref<UCDto>({ code: '', name: '', semester: 1, ects: 6 })

watch(() => props.openDialog, (val) => {
  internalDialog.value = val
  if (val) {
    if (props.editMode && props.uc) {
      formUC.value = { ...props.uc }
    } else {
      formUC.value = { code: '', name: '', semester: 1, ects: 6 }
    }
  }
})

const saveUC = async () => {
  if (props.editMode && props.uc) {
    await RemoteService.updateUC({ ...formUC.value, id: props.uc.id })
  } else {
    await RemoteService.createUC(formUC.value)
  }
  emit('uc-saved')
  internalDialog.value = false
}

function closeDialog() {
  emit('close')
  internalDialog.value = false
}
</script>
