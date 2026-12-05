<template>
  <v-app-bar flat height="60" class="topbar" color="background">
    <v-app-bar-nav-icon v-if="appearance.isMobile" variant="text" @click="drawerOpen = !drawerOpen" />

    <button type="button" class="search-btn" :class="appearance.isMobile ? 'ml-1' : 'ml-6'" @click="quickSearchOpen = true">
      <v-icon icon="mdi-magnify" size="18" />
      <span class="search-btn__text">Procurar…</span>
      <span class="search-btn__keys d-none d-md-inline"><kbd>Ctrl</kbd> <kbd>K</kbd></span>
    </button>

    <v-spacer />

    <span class="today d-none d-lg-inline">{{ today }}</span>

    <v-btn
      icon
      size="small"
      variant="text"
      class="ml-2"
      :title="appearance.isDarkTheme ? 'Tema claro' : 'Tema escuro'"
      @click="appearance.toggleTheme()"
    >
      <v-icon :icon="appearance.isDarkTheme ? 'mdi-white-balance-sunny' : 'mdi-moon-waning-crescent'" size="19" />
    </v-btn>

    <v-btn v-if="!role.isAdministrator" icon size="small" variant="text" to="/notifications" title="Notificações">
      <v-badge :model-value="unread > 0" :content="unread > 99 ? '99+' : unread" color="error" floating>
        <v-icon icon="mdi-bell-outline" size="19" />
      </v-badge>
    </v-btn>

    <v-menu location="bottom end">
      <template #activator="{ props }">
        <button v-bind="props" type="button" class="user-btn ml-2 mr-4">
          <span class="avatar">{{ userStore.initials }}</span>
          <span class="d-none d-sm-flex flex-column text-left">
            <span class="user-name">{{ userStore.user?.name }}</span>
            <span class="user-role">{{ role.roleLabel }}</span>
          </span>
          <v-icon icon="mdi-chevron-down" size="16" class="d-none d-sm-inline text-medium-emphasis" />
        </button>
      </template>
      <v-card min-width="240" class="pa-1">
        <div class="px-3 pt-3 pb-2">
          <div class="text-body-2 font-weight-semibold">{{ userStore.user?.name }}</div>
          <div class="text-caption text-medium-emphasis mono">{{ userStore.user?.username }}</div>
        </div>
        <v-divider class="my-1" />
        <v-list density="compact" class="py-0">
          <v-list-item prepend-icon="mdi-key-outline" title="Alterar password" @click="passwordDialog = true" />
          <v-list-item prepend-icon="mdi-logout-variant" title="Terminar sessão" base-color="error" @click="logout" />
        </v-list>
      </v-card>
    </v-menu>
  </v-app-bar>

  <ChangePasswordDialog v-model="passwordDialog" />
</template>

<script setup lang="ts">
import { onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import RemoteService from '@/services/RemoteService'
import { useAppearanceStore } from '@/stores/appearance'
import { useRoleStore } from '@/stores/role'
import { useUserStore } from '@/stores/user'
import ChangePasswordDialog from './ChangePasswordDialog.vue'
import { drawerOpen, quickSearchOpen } from './drawer'
import { notify } from '@/services/notify'

const appearance = useAppearanceStore()
const role = useRoleStore()
const userStore = useUserStore()
const router = useRouter()
const route = useRoute()

const unread = ref(0)
const passwordDialog = ref(false)

const todayRaw = new Intl.DateTimeFormat('pt-PT', { weekday: 'long', day: 'numeric', month: 'long' }).format(new Date())
const today = todayRaw.charAt(0).toUpperCase() + todayRaw.slice(1)

async function refreshUnread() {
  if (!userStore.user || role.isAdministrator) return
  try {
    unread.value = Number(await RemoteService.getUnreadNotificationCount(userStore.user.id)) || 0
  } catch {
    /* silencioso */
  }
}

let timer: number | undefined
onMounted(() => {
  refreshUnread()
  timer = window.setInterval(refreshUnread, 60_000)
})
onUnmounted(() => window.clearInterval(timer))
watch(() => route.fullPath, refreshUnread)

function logout() {
  userStore.clearUser()
  router.push({ name: 'login' })
  notify.info('Sessão terminada.')
}
</script>

<style scoped>
.topbar {
  border-bottom: var(--hairline) !important;
  background: rgba(var(--v-theme-surface), 0.72) !important;
  backdrop-filter: saturate(1.6) blur(14px);
}
.search-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  width: min(380px, 42vw);
  height: 36px;
  padding: 0 10px;
  border-radius: 999px;
  border: var(--hairline);
  background: rgba(var(--v-theme-surface-variant), 0.6);
  color: rgb(var(--v-theme-muted));
  padding: 0 14px;
  font-size: 0.875rem;
  transition: border-color 0.15s ease;
}
.search-btn:hover {
  border-color: rgba(var(--v-theme-primary), 0.5);
  background: rgb(var(--v-theme-surface));
}
.search-btn__text {
  flex: 1;
  text-align: left;
}
.today {
  font-size: 0.8rem;
  color: rgb(var(--v-theme-muted));
  padding-right: 8px;
  margin-right: 4px;
  border-right: var(--hairline);
}
.user-btn {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 4px 8px 4px 4px;
  border-radius: 999px;
  transition: background-color 0.15s ease;
}
.user-btn:hover {
  background: rgba(var(--v-theme-on-background), 0.05);
}
.avatar {
  width: 32px;
  height: 32px;
  border-radius: 999px;
  display: grid;
  place-items: center;
  font-size: 0.72rem;
  font-weight: 600;
  letter-spacing: 0.02em;
  background: linear-gradient(135deg, rgb(var(--v-theme-accent)), #2D3FE0);
  color: #fff;
  box-shadow: 0 0 0 2px rgb(var(--v-theme-surface)), 0 0 0 3px rgba(var(--v-theme-primary), 0.25);
}
.user-name {
  font-size: 0.84rem;
  font-weight: 500;
  line-height: 1.15;
  max-width: 180px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.user-role {
  font-size: 0.72rem;
  color: rgb(var(--v-theme-muted));
  line-height: 1.2;
}
</style>
