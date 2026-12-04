<template>
  <v-dialog v-model="internalDialog" max-width="400">
    <v-card prepend-icon="mdi-alert" title="Confirmar Exclusão">
      <v-card-text>
        Tem certeza que deseja excluir o curso <b>{{ course?.name }}</b>?
      </v-card-text>
      <v-divider></v-divider>
      <v-card-actions>
        <v-spacer></v-spacer>
        <v-btn text="Cancelar" variant="plain" @click="closeDialog"></v-btn>
        <v-btn color="error" text="Confirmar" variant="tonal" @click="confirmDelete"></v-btn>
      </v-card-actions>
    </v-card>
  </v-dialog>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import type CourseDto from '../../models/CourseDto'

const props = defineProps<{ openDialog: boolean, course: CourseDto | null }>()
const emit = defineEmits(['confirm', 'close'])

const internalDialog = ref(false)

watch(() => props.openDialog, (val) => {
  internalDialog.value = val
})

function closeDialog() {
  emit('close')
  internalDialog.value = false
}

function confirmDelete() {
  emit('confirm')
  internalDialog.value = false
}
</script>