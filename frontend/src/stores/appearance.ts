import { defineStore } from 'pinia'
import type AppError from '@/models/AppError'

export type ToastType = 'success' | 'error' | 'info' | 'warning'
export interface Toast {
  id: number
  text: string
  type: ToastType
}

let toastSeq = 0

export const useAppearanceStore = defineStore('appearance', {
  state: () => ({
    currentTheme: 'light' as 'light' | 'dark',
    drawerRail: false,
    toasts: [] as Toast[],
    loading: false,
    windowWidth: window.innerWidth
  }),
  getters: {
    isDarkTheme: (s) => s.currentTheme === 'dark',
    isMobile: (s) => s.windowWidth < 960
  },
  actions: {
    toggleTheme() {
      this.currentTheme = this.currentTheme === 'light' ? 'dark' : 'light'
    },
    notify(text: string, type: ToastType = 'success') {
      const id = ++toastSeq
      this.toasts.push({ id, text, type })
      if (this.toasts.length > 4) this.toasts.shift()
      setTimeout(() => this.dismiss(id), type === 'error' ? 6000 : 3500)
    },
    dismiss(id: number) {
      this.toasts = this.toasts.filter((t) => t.id !== id)
    },
    pushError(err: AppError) {
      this.notify(err.message, 'error')
    },
    clearErrors() {
      this.toasts = []
    }
  },
  persist: { paths: ['currentTheme', 'drawerRail'] }
})
