<template>
  <v-dialog :model-value="modelValue" max-width="440" @update:model-value="close">
    <v-card>
      <v-card-title class="pt-5 px-6">Alterar password</v-card-title>
      <v-card-text class="px-6">
        <v-form ref="form" @submit.prevent="save">
          <v-text-field v-model="current" label="Password atual" type="password" autocomplete="current-password" class="mb-2" :rules="[req]" />
          <v-text-field v-model="next" label="Nova password" type="password" autocomplete="new-password" class="mb-2"
            :rules="[req, (v: string) => v.length >= 8 || 'Mínimo 8 caracteres']" />
          <v-text-field v-model="confirm" label="Confirmar nova password" type="password" autocomplete="new-password"
            :rules="[req, (v: string) => v === next || 'As passwords não coincidem']" />
        </v-form>
      </v-card-text>
      <v-card-actions class="px-6 pb-5">
        <v-spacer />
        <v-btn variant="text" @click="close">Cancelar</v-btn>
        <v-btn color="primary" variant="flat" :loading="saving" @click="save">Guardar</v-btn>
      </v-card-actions>
    </v-card>
  </v-dialog>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import RemoteService from '@/services/RemoteService'
import { notify } from '@/services/notify'

defineProps<{ modelValue: boolean }>()
const emit = defineEmits<{ 'update:modelValue': [boolean] }>()

const form = ref()
const current = ref('')
const next = ref('')
const confirm = ref('')
const saving = ref(false)
const req = (v: string) => !!v || 'Obrigatório'

function close() {
  current.value = next.value = confirm.value = ''
  emit('update:modelValue', false)
}

async function save() {
  const { valid } = await form.value.validate()
  if (!valid) return
  saving.value = true
  try {
    await RemoteService.changePassword(current.value, next.value)
    notify.success('Password alterada.')
    close()
  } catch {
    /* erro já mostrado */
  } finally {
    saving.value = false
  }
}
</script>
