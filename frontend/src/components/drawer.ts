import { ref } from 'vue'

/** Estado partilhado do menu lateral (aberto/fechado em ecrãs pequenos). */
export const drawerOpen = ref(true)

/** Pesquisa rápida (Ctrl+K). */
export const quickSearchOpen = ref(false)
