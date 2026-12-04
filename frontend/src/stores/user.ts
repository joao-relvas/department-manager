import { defineStore } from 'pinia'

export interface SessionUser {
  id: number
  name: string
  username: string
  type: 'ADMINISTRATOR' | 'MAIN_TEACHER' | 'TEACHING_ASSISTANT' | 'STUDENT'
  email?: string | null
  curso?: any
}

/** Sessão atual: utilizador + token JWT emitido pelo backend. */
export const useUserStore = defineStore('user', {
  state: () => ({
    user: null as SessionUser | null,
    token: null as string | null,
    expiresAt: null as string | null
  }),
  getters: {
    isLoggedIn(state): boolean {
      if (!state.user || !state.token) return false
      return !state.expiresAt || new Date(state.expiresAt).getTime() > Date.now()
    },
    initials(state): string {
      const parts = (state.user?.name ?? '').trim().split(/\s+/).filter(Boolean)
      return ((parts[0]?.[0] ?? '') + (parts.length > 1 ? parts[parts.length - 1][0] : '')).toUpperCase()
    }
  },
  actions: {
    setSession(token: string, expiresAt: string, user: SessionUser) {
      this.token = token
      this.expiresAt = expiresAt
      this.user = user
    },
    setUser(user: SessionUser) {
      this.user = user
    },
    clearUser() {
      this.user = null
      this.token = null
      this.expiresAt = null
    }
  },
  persist: true
})
