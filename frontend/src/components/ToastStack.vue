<template>
  <div class="toast-stack">
    <v-slide-y-reverse-transition group>
      <v-alert
        v-for="t in appearance.toasts"
        :key="t.id"
        :type="t.type"
        variant="flat"
        density="compact"
        closable
        :class="['toast', `toast--${t.type}`]"
        color="surface"
        @click:close="appearance.dismiss(t.id)"
      >
        {{ t.text }}
      </v-alert>
    </v-slide-y-reverse-transition>
  </div>
</template>

<script setup lang="ts">
import { useAppearanceStore } from '@/stores/appearance'
const appearance = useAppearanceStore()
</script>

<style scoped>
.toast-stack {
  position: fixed;
  right: 20px;
  bottom: 20px;
  z-index: 3000;
  display: flex;
  flex-direction: column;
  gap: 10px;
  width: min(420px, calc(100vw - 40px));
}
.toast {
  font-size: 0.875rem;
  border: var(--hairline);
  box-shadow: 0 18px 40px -22px rgba(20, 20, 16, 0.45) !important;
}
.toast :deep(.v-alert__prepend .v-icon) {
  font-size: 20px;
}
.toast--success :deep(.v-alert__prepend) { color: rgb(var(--v-theme-success)); }
.toast--error :deep(.v-alert__prepend) { color: rgb(var(--v-theme-error)); }
.toast--info :deep(.v-alert__prepend) { color: rgb(var(--v-theme-info)); }
.toast--warning :deep(.v-alert__prepend) { color: rgb(var(--v-theme-warning)); }
</style>
