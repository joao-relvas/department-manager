<template>
  <div class="empty">
    <div class="empty__icon">
      <v-icon :icon="icon" size="22" />
    </div>
    <div class="empty__title">{{ title }}</div>
    <div v-if="text" class="empty__text">{{ text }}</div>
    <div v-if="$slots.default" class="mt-4"><slot /></div>
  </div>
</template>

<script setup lang="ts">
withDefaults(defineProps<{ title: string; text?: string; icon?: string }>(), { icon: 'mdi-inbox-outline' })
</script>

<style scoped>
.empty {
  text-align: center;
  padding: 40px 16px;
}
.empty__icon {
  width: 48px;
  height: 48px;
  margin: 0 auto 14px;
  display: grid;
  place-items: center;
  border-radius: 50%;
  background: rgba(var(--v-theme-primary), 0.08);
  color: rgb(var(--v-theme-primary));
}
.empty__title {
  font-weight: 500;
  font-size: 0.95rem;
}
.empty__text {
  font-size: 0.85rem;
  color: rgb(var(--v-theme-muted));
  margin-top: 4px;
  max-width: 340px;
  margin-inline: auto;
}
</style>
