<template>
  <v-app :theme="appearance.currentTheme">
    <template v-if="showShell">
      <AppNavigation />
      <AppTopBar />
      <QuickSearch />
      <v-main>
        <div class="page-container">
          <RouterView v-slot="{ Component }">
            <v-fade-transition mode="out-in">
              <component :is="Component" :key="$route.fullPath" />
            </v-fade-transition>
          </RouterView>
        </div>
      </v-main>
    </template>
    <RouterView v-else />

    <ToastStack />
    <LoadingOverlay />
  </v-app>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted } from 'vue'
import { RouterView, useRoute } from 'vue-router'
import AppNavigation from '@/components/AppNavigation.vue'
import AppTopBar from '@/components/AppTopBar.vue'
import QuickSearch from '@/components/QuickSearch.vue'
import ToastStack from '@/components/ToastStack.vue'
import LoadingOverlay from '@/components/LoadingOverlay.vue'
import { useAppearanceStore } from '@/stores/appearance'
import { useUserStore } from '@/stores/user'

const appearance = useAppearanceStore()
const userStore = useUserStore()
const route = useRoute()

const showShell = computed(() => userStore.isLoggedIn && !route.meta.public)

const setWidth = () => (appearance.windowWidth = window.innerWidth)
onMounted(() => window.addEventListener('resize', setWidth))
onUnmounted(() => window.removeEventListener('resize', setWidth))
</script>

<style>
.page-container {
  max-width: 1360px;
  margin: 0 auto;
  padding: 28px 32px 56px;
}
@media (max-width: 960px) {
  .page-container {
    padding: 16px;
  }
}
</style>
