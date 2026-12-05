<template>
  <header class="page-header">
    <div class="page-header__text">
      <h1 class="page-title">{{ title }}</h1>
      <p v-if="subtitle" class="page-subtitle">{{ subtitle }}</p>
    </div>
    <div v-if="$slots.actions" class="page-header__actions"><slot name="actions" /></div>
  </header>
</template>

<script setup lang="ts">
// `icon` e `eyebrow` ficam por compatibilidade com páginas antigas; não são mostrados.
defineProps<{ title: string; subtitle?: string; icon?: string; eyebrow?: string }>()
</script>

<style scoped>
.page-header {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 12px 24px;
  flex-wrap: wrap;
  margin-bottom: 22px;
}
.page-header__text {
  min-width: 0;
}
.page-title {
  font-family: var(--font-display);
  font-size: 1.75rem;
  font-weight: 650;
  line-height: 1.2;
  letter-spacing: -0.025em;
  margin: 0;
}
.page-subtitle {
  margin: 4px 0 0;
  font-size: 0.9rem;
  color: rgb(var(--v-theme-muted));
}
.page-header__actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
</style>
