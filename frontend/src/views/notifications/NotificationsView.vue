<template>
  <div>
    <PageHeader title="Notificações" subtitle="Novas avaliações, notas e pedidos de revisão" icon="mdi-bell-outline">
      <template #actions>
        <v-btn-toggle v-model="filter" mandatory density="comfortable" variant="outlined" divided color="primary">
          <v-btn value="all">Todas</v-btn>
          <v-btn value="unread">Por ler<span v-if="unreadCount" class="ml-1">({{ unreadCount }})</span></v-btn>
        </v-btn-toggle>
        <v-btn v-if="unreadCount" variant="tonal" color="primary" prepend-icon="mdi-check-all" :loading="markingAll" @click="markAll">Marcar todas como lidas</v-btn>
      </template>
    </PageHeader>

    <v-card>
      <v-skeleton-loader v-if="loading" type="list-item-avatar-two-line@5" />
      <EmptyState v-else-if="!visible.length" icon="mdi-bell-sleep-outline" :title="filter === 'unread' ? 'Está tudo em dia' : 'Sem notificações'" text="Avisaremos aqui quando houver novidades." />
      <template v-else>
        <template v-for="(group, gi) in grouped" :key="group.label">
          <v-divider v-if="gi > 0" />
          <div class="px-5 pt-4 pb-1 text-overline text-medium-emphasis">{{ group.label }}</div>
          <v-list lines="two" class="py-0">
            <v-list-item v-for="n in group.items" :key="n.id" class="notif" :class="{ 'notif--unread': !n.isRead }" @click="open(n)">
              <template #prepend>
                <v-avatar :color="meta(n).color" variant="tonal" rounded="lg"><v-icon :icon="meta(n).icon" /></v-avatar>
              </template>
              <v-list-item-title class="text-wrap" :class="{ 'font-weight-semibold': !n.isRead }">{{ n.message }}</v-list-item-title>
              <v-list-item-subtitle>{{ n.ucName }} · {{ relativeTime(n.createdAt) }}</v-list-item-subtitle>
              <template #append>
                <span v-if="!n.isRead" class="unread-dot" />
              </template>
            </v-list-item>
          </v-list>
        </template>
      </template>
    </v-card>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import RemoteService from '@/services/RemoteService'
import { useUserStore } from '@/stores/user'
import PageHeader from '@/components/PageHeader.vue'
import EmptyState from '@/components/EmptyState.vue'
import { relativeTime } from '@/services/format'

const userStore = useUserStore()
const router = useRouter()
const loading = ref(true)
const markingAll = ref(false)
const notifications = ref<any[]>([])
const filter = ref<'all' | 'unread'>('all')

const META: Record<string, { icon: string; color: string; to?: (n: any) => string }> = {
  NEW_TEST: { icon: 'mdi-file-document-outline', color: 'info', to: () => '/calendar' },
  NEW_PROJECT: { icon: 'mdi-folder-plus-outline', color: 'accent', to: () => '/submissions' },
  PROJECT_SUBMITTED: { icon: 'mdi-tray-arrow-down', color: 'primary', to: () => '/submissions' },
  GRADE_AVAILABLE: { icon: 'mdi-star-check-outline', color: 'success', to: () => `/dashboard/${userStore.user?.id}` },
  REVISION_REQUESTED: { icon: 'mdi-file-document-edit-outline', color: 'warning', to: () => '/revision' },
  REVISION_RESULT: { icon: 'mdi-file-check-outline', color: 'success', to: () => '/revision' }
}
const meta = (n: any) => META[n.notificationType] ?? { icon: 'mdi-bell-outline', color: 'secondary' }

const unreadCount = computed(() => notifications.value.filter((n) => !n.isRead).length)
const visible = computed(() => (filter.value === 'unread' ? notifications.value.filter((n) => !n.isRead) : notifications.value))
const grouped = computed(() => {
  const today = new Date(); today.setHours(0, 0, 0, 0)
  const week = new Date(today); week.setDate(week.getDate() - 7)
  const groups = [
    { label: 'Hoje', items: [] as any[] },
    { label: 'Últimos 7 dias', items: [] as any[] },
    { label: 'Mais antigas', items: [] as any[] }
  ]
  for (const n of visible.value) {
    const d = new Date(n.createdAt)
    groups[d >= today ? 0 : d >= week ? 1 : 2].items.push(n)
  }
  return groups.filter((g) => g.items.length)
})

onMounted(async () => {
  try {
    notifications.value = await RemoteService.getUserNotifications(userStore.user!.id)
  } finally {
    loading.value = false
  }
})

async function open(n: any) {
  if (!n.isRead) {
    n.isRead = true
    RemoteService.markNotificationAsRead(n.id).catch(() => (n.isRead = false))
  }
  const to = meta(n).to?.(n)
  if (to) router.push(to)
}
async function markAll() {
  markingAll.value = true
  try {
    await RemoteService.markAllNotificationsAsRead(userStore.user!.id)
    notifications.value.forEach((n) => (n.isRead = true))
  } finally {
    markingAll.value = false
  }
}
</script>

<style scoped>
.notif {
  padding-top: 12px !important;
  padding-bottom: 12px !important;
}
.notif--unread {
  background: rgba(var(--v-theme-primary), 0.04);
}
.font-weight-semibold {
  font-weight: 600;
}
.unread-dot {
  width: 9px;
  height: 9px;
  border-radius: 50%;
  background: rgb(var(--v-theme-primary));
}
</style>
