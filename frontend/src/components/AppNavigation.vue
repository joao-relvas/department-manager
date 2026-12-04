<template>
  <v-navigation-drawer
    v-model="open"
    :rail="rail"
    rail-width="72"
    :permanent="!appearance.isMobile"
    :temporary="appearance.isMobile"
    width="248"
    class="app-drawer"
    color="navy"
    theme="dark"
  >
    <div class="brand" :class="{ 'brand--rail': rail }" @click="$router.push(home)">
      <BrandMark :size="30" />
      <div v-if="!rail" class="brand-text">
        <div class="brand-title">{{ BRAND.name }}</div>
        <div class="brand-sub">{{ BRAND.department }}</div>
      </div>
    </div>

    <nav class="nav">
      <template v-for="(section, i) in sections" :key="i">
        <div v-if="section.header && !rail" class="nav-header">{{ section.header }}</div>
        <div v-else-if="section.header && rail" class="nav-sep" />
        <v-list-item
          v-for="item in section.items"
          :key="item.to"
          :to="item.to"
          :exact="item.to === '/'"
          :prepend-icon="item.icon"
          :title="rail ? undefined : item.title"
          rounded="lg"
          density="compact"
          active-class="nav-item--active"
          class="nav-item"
        >
          <v-tooltip v-if="rail" activator="parent" location="end">{{ item.title }}</v-tooltip>
        </v-list-item>
      </template>
    </nav>

    <template #append>
      <div class="drawer-foot">
        <button
          v-if="!appearance.isMobile"
          type="button"
          class="collapse-btn"
          :title="rail ? 'Expandir menu' : 'Recolher menu'"
          @click="appearance.drawerRail = !appearance.drawerRail"
        >
          <v-icon :icon="rail ? 'mdi-arrow-collapse-right' : 'mdi-arrow-collapse-left'" size="16" />
          <span v-if="!rail">Recolher</span>
        </button>
      </div>
    </template>
  </v-navigation-drawer>
</template>

<script setup lang="ts">
import { computed, watch } from 'vue'
import { useAppearanceStore } from '@/stores/appearance'
import { useNavigation } from './navigation'
import { drawerOpen as open } from './drawer'
import BrandMark from './BrandMark.vue'
import { BRAND } from '@/brand'

const appearance = useAppearanceStore()
const sections = useNavigation()
const rail = computed(() => !appearance.isMobile && appearance.drawerRail)
const home = computed(() => sections.value[0]?.items[0]?.to ?? '/')

watch(
  () => appearance.isMobile,
  (mobile) => (open.value = !mobile),
  { immediate: true }
)
</script>

<style scoped>
.app-drawer {
  border-right: none !important;
  background: rgb(var(--v-theme-navy)) !important;
}
.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 18px 18px 20px;
  cursor: pointer;
  user-select: none;
}
.brand--rail {
  padding: 18px 0 20px;
  justify-content: center;
}
.brand-title {
  font-size: 0.95rem;
  font-weight: 600;
  line-height: 1.15;
  color: #fff;
}
.brand-sub {
  font-size: 0.72rem;
  color: rgba(255, 255, 255, 0.55);
  margin-top: 1px;
}
.nav {
  padding: 0 10px;
}
.nav-header {
  font-size: 0.72rem;
  font-weight: 500;
  color: rgba(255, 255, 255, 0.42);
  padding: 16px 10px 6px;
}
.nav-sep {
  height: 1px;
  margin: 10px 8px;
  background: rgba(255, 255, 255, 0.08);
}
.nav-item {
  min-height: 36px !important;
  margin-bottom: 1px;
  color: rgba(255, 255, 255, 0.72) !important;
  border-radius: 6px !important;
}
.nav-item :deep(.v-list-item__prepend > .v-icon) {
  opacity: 0.75;
  font-size: 19px;
}
.nav-item :deep(.v-list-item__spacer) {
  width: 12px !important;
}
.nav-item :deep(.v-list-item-title) {
  font-size: 0.875rem;
  font-weight: 500;
}
.nav-item:hover {
  color: #fff !important;
}
.nav-item--active {
  color: #fff !important;
  background: rgba(110, 155, 255, 0.16);
  box-shadow: inset 3px 0 0 rgb(110, 155, 255);
}
.nav-item--active :deep(.v-list-item__overlay) {
  opacity: 0 !important;
}
.nav-item--active :deep(.v-list-item__prepend > .v-icon) {
  opacity: 1;
  color: rgb(140, 175, 255);
}
.drawer-foot {
  padding: 10px;
}
.collapse-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
  padding: 8px 10px;
  border-radius: 6px;
  font-size: 0.8rem;
  color: rgba(255, 255, 255, 0.5);
  justify-content: flex-start;
}
.v-navigation-drawer--rail .collapse-btn {
  justify-content: center;
}
.collapse-btn:hover {
  background: rgba(255, 255, 255, 0.06);
  color: #fff;
}
</style>
