<template>
  <v-dialog v-model="open" max-width="600" :scrim="true" content-class="quick-search-dialog" @after-leave="query = ''">
    <v-card class="qs">
      <div class="qs__input">
        <v-icon icon="mdi-magnify" size="20" class="text-medium-emphasis" />
        <input
          ref="inputEl"
          v-model="query"
          type="text"
          :placeholder="placeholder"
          autocomplete="off"
          spellcheck="false"
          @keydown.down.prevent="move(1)"
          @keydown.up.prevent="move(-1)"
          @keydown.enter.prevent="go(flat[active])"
          @keydown.esc="open = false"
        />
        <kbd>Esc</kbd>
      </div>

      <div ref="listEl" class="qs__results">
        <div v-if="loading && !flat.length" class="qs__empty">A carregar…</div>
        <div v-else-if="!flat.length" class="qs__empty">Sem resultados para “{{ query }}”.</div>
        <template v-for="group in groups" :key="group.label">
          <div class="qs__group">{{ group.label }}</div>
          <button
            v-for="item in group.items"
            :key="item.key"
            type="button"
            class="qs__item"
            :class="{ 'qs__item--active': flat[active]?.key === item.key }"
            :data-key="item.key"
            @mouseenter="active = flat.indexOf(item)"
            @click="go(item)"
          >
            <v-icon :icon="item.icon" size="18" class="qs__icon" />
            <span class="qs__title">{{ item.title }}</span>
            <span v-if="item.meta" class="qs__meta">{{ item.meta }}</span>
          </button>
        </template>
      </div>

      <div class="qs__foot">
        <span><kbd>↑</kbd> <kbd>↓</kbd> navegar</span>
        <span><kbd>Enter</kbd> abrir</span>
      </div>
    </v-card>
  </v-dialog>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import RemoteService from '@/services/RemoteService'
import { useRoleStore } from '@/stores/role'
import { formatDate } from '@/services/format'
import { useNavigation } from './navigation'
import { quickSearchOpen as open } from './drawer'

interface Item {
  key: string
  group: string
  title: string
  meta?: string
  icon: string
  to: string
  haystack: string
}

const router = useRouter()
const role = useRoleStore()
const nav = useNavigation()

const query = ref('')
const active = ref(0)
const loading = ref(false)
const loaded = ref(false)
const data = ref<Item[]>([])
const inputEl = ref<HTMLInputElement>()
const listEl = ref<HTMLElement>()

const placeholder = computed(() =>
  role.isAdministrator ? 'Procurar pessoas, UCs, cursos ou páginas…' : 'Procurar UCs, avaliações ou páginas…'
)

const norm = (s: string) =>
  s
    .toLowerCase()
    .normalize('NFD')
    .replace(/[̀-ͯ]/g, '')

const pages = computed<Item[]>(() =>
  nav.value.flatMap((s) =>
    s.items.map((i) => ({ key: `p:${i.to}`, group: 'Páginas', title: i.title, icon: i.icon, to: i.to, haystack: norm(i.title) }))
  )
)

async function load() {
  if (loaded.value || loading.value) return
  loading.value = true
  const items: Item[] = []
  try {
    if (role.isAdministrator) {
      const [ucs, people, courses] = await Promise.all([RemoteService.getUCs(), RemoteService.getPeople(), RemoteService.getCourses()])
      for (const u of ucs as any[])
        items.push({ key: `u:${u.id}`, group: 'Unidades curriculares', title: u.name, meta: u.code, icon: 'mdi-book-outline', to: `/ucs/${u.id}`, haystack: norm(`${u.name} ${u.code}`) })
      for (const p of people as any[])
        items.push({ key: `pe:${p.id}`, group: 'Pessoas', title: p.name, meta: p.username, icon: 'mdi-account-outline', to: `/people?q=${encodeURIComponent(p.username ?? p.name)}`, haystack: norm(`${p.name} ${p.username} ${p.email ?? ''}`) })
      for (const c of courses as any[])
        items.push({ key: `c:${c.id}`, group: 'Cursos', title: c.name, meta: c.code, icon: 'mdi-school-outline', to: '/courses', haystack: norm(`${c.name} ${c.code}`) })
    } else {
      const [ucs, evs] = await Promise.all([RemoteService.getMyUCs(), RemoteService.getAllEvaluations().catch(() => [])])
      for (const u of ucs as any[])
        items.push({ key: `u:${u.id}`, group: 'Unidades curriculares', title: u.name, meta: u.code, icon: 'mdi-book-outline', to: `/ucs/${u.id}`, haystack: norm(`${u.name} ${u.code}`) })
      for (const e of evs as any[])
        items.push({
          key: `e:${e.id}`,
          group: 'Avaliações',
          title: e.title,
          meta: `${e.ucCode ?? ''} · ${formatDate(e.dateTime)}`,
          icon: e.type === 'PROJETO' ? 'mdi-folder-outline' : 'mdi-file-document-outline',
          to: `/ucs/${e.ucId}`,
          haystack: norm(`${e.title} ${e.ucCode ?? ''} ${e.ucName ?? ''}`)
        })
    }
    data.value = items
    loaded.value = true
  } catch {
    /* o interceptor já mostra o erro */
  } finally {
    loading.value = false
  }
}

const results = computed<Item[]>(() => {
  const q = norm(query.value.trim())
  const all = [...pages.value, ...data.value]
  if (!q) return [...pages.value, ...data.value.filter((i) => i.group === 'Unidades curriculares')].slice(0, 12)
  const terms = q.split(/\s+/)
  return all
    .filter((i) => terms.every((t) => i.haystack.includes(t)))
    .sort((a, b) => Number(!a.haystack.startsWith(terms[0])) - Number(!b.haystack.startsWith(terms[0])))
    .slice(0, 30)
})

const groups = computed(() => {
  const map = new Map<string, Item[]>()
  for (const r of results.value) map.set(r.group, [...(map.get(r.group) ?? []), r])
  return [...map.entries()].map(([label, items]) => ({ label, items }))
})
const flat = computed(() => groups.value.flatMap((g) => g.items))

watch(query, () => (active.value = 0))
watch(open, async (v) => {
  if (!v) return
  load()
  await nextTick()
  setTimeout(() => inputEl.value?.focus(), 50)
})

function move(d: number) {
  if (!flat.value.length) return
  active.value = (active.value + d + flat.value.length) % flat.value.length
  nextTick(() => listEl.value?.querySelector('.qs__item--active')?.scrollIntoView({ block: 'nearest' }))
}

function go(item?: Item) {
  if (!item) return
  open.value = false
  router.push(item.to)
}

function onKey(e: KeyboardEvent) {
  if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') {
    e.preventDefault()
    open.value = !open.value
  } else if (e.key === '/' && !open.value && !(e.target as HTMLElement)?.closest('input, textarea, [contenteditable]')) {
    e.preventDefault()
    open.value = true
  }
}
onMounted(() => window.addEventListener('keydown', onKey))
onUnmounted(() => window.removeEventListener('keydown', onKey))
</script>

<style scoped>
.qs {
  overflow: hidden;
}
.qs__input {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 16px;
  border-bottom: var(--hairline);
}
.qs__input input {
  flex: 1;
  border: none;
  outline: none;
  background: transparent;
  font-size: 1rem;
  color: rgb(var(--v-theme-on-surface));
  font-family: var(--font-sans);
}
.qs__results {
  max-height: 420px;
  overflow-y: auto;
  padding: 6px;
}
.qs__group {
  font-size: 0.75rem;
  font-weight: 600;
  color: rgb(var(--v-theme-muted));
  padding: 10px 10px 4px;
}
.qs__item {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  padding: 8px 10px;
  border-radius: 6px;
  text-align: left;
  font-size: 0.9rem;
}
.qs__item--active {
  background: rgba(var(--v-theme-primary), 0.1);
}
.qs__item--active .qs__icon {
  color: rgb(var(--v-theme-primary));
  opacity: 1;
}
.qs__icon {
  opacity: 0.55;
}
.qs__title {
  flex: 1;
  min-width: 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.qs__meta {
  font-size: 0.78rem;
  font-family: var(--font-mono);
  color: rgb(var(--v-theme-muted));
  white-space: nowrap;
}
.qs__empty {
  padding: 28px;
  text-align: center;
  font-size: 0.9rem;
  color: rgb(var(--v-theme-muted));
}
.qs__foot {
  display: flex;
  gap: 16px;
  padding: 8px 16px;
  border-top: var(--hairline);
  font-size: 0.75rem;
  color: rgb(var(--v-theme-muted));
  background: rgba(var(--v-theme-surface-variant), 0.4);
}
</style>
<style>
.quick-search-dialog {
  align-self: flex-start;
  margin-top: 12vh !important;
}
</style>
