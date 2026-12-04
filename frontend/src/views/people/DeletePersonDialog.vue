<template>
  <v-dialog v-model="internalDialog" max-width="400">
    <v-card prepend-icon="mdi-account-remove" title="Excluir Pessoa">
      <v-card-text>
        Tem certeza que deseja excluir a pessoa <b>{{ person?.name }}</b>?
      </v-card-text>
      <v-divider></v-divider>
      <v-card-actions>
        <v-spacer></v-spacer>
        <v-btn text="Cancelar" variant="plain" @click="closeDialog"></v-btn>
        <v-btn color="error" text="Excluir" variant="tonal" @click="confirmDelete"></v-btn>
      </v-card-actions>
    </v-card>
  </v-dialog>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import type PersonDto from '../../models/PersonDto'

const props = defineProps<{ openDialog: boolean, person: PersonDto | null }>()
const emit = defineEmits(['confirm', 'close'])

const internalDialog = ref(false)

watch(() => props.openDialog, (val) => {
  internalDialog.value = val
})

function confirmDelete() {
  emit('confirm')
  internalDialog.value = false
}
function closeDialog() {
  emit('close')
  internalDialog.value = false
}
</script>
