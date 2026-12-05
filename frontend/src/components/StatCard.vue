<template>
  <v-card :to="to" class="stat-card h-100">
    <div class="stat-card__top">
      <span class="stat-card__label">{{ label }}</span>
      <span class="stat-card__icon" :style="{ color: `rgb(var(--v-theme-${color}))`, background: `rgba(var(--v-theme-${color}), 0.1)` }">
        <v-icon :icon="icon" size="17" />
      </span>
    </div>
    <v-skeleton-loader v-if="loading" type="heading" width="80" class="mt-2 bg-transparent" />
    <div v-else class="stat-card__value">{{ value }}</div>
    <div v-if="hint" class="stat-card__hint">{{ hint }}</div>
  </v-card>
</template>

<script setup lang="ts">
withDefaults(
  defineProps<{ label: string; value: string | number; icon: string; color?: string; hint?: string; to?: string; loading?: boolean }>(),
  { color: 'primary' }
)
</script>

<style scoped>
.stat-card {
  padding: 16px 18px;
}
.stat-card__top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}
.stat-card__label {
  font-size: 0.85rem;
  color: rgb(var(--v-theme-muted));
  min-width: 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.stat-card__icon {
  width: 30px;
  height: 30px;
  border-radius: 9px;
  display: grid;
  place-items: center;
  flex-shrink: 0;
}
.stat-card__value {
  font-family: var(--font-display);
  font-size: 2rem;
  font-weight: 650;
  letter-spacing: -0.02em;
  line-height: 1.1;
  margin-top: 6px;
  font-variant-numeric: tabular-nums;
}
.stat-card__hint {
  font-size: 0.78rem;
  color: rgb(var(--v-theme-muted));
  margin-top: 4px;
}
@media (max-width: 600px) {
  .stat-card {
    padding: 12px 14px;
  }
  .stat-card__value {
    font-size: 1.5rem;
  }
  .stat-card__icon {
    display: none;
  }
}
</style>
