import { defineStore } from 'pinia'
import { useUserStore } from './user'

/**
 * Papel do utilizador, derivado da sessão (só para a interface — as
 * permissões reais são verificadas no backend).
 */
export const useRoleStore = defineStore('role', {
  getters: {
    currentRole(): string {
      return (useUserStore().user?.type ?? '').toLowerCase()
    },
    isAdministrator(): boolean {
      return this.currentRole === 'administrator'
    },
    isMainTeacher(): boolean {
      return this.currentRole === 'main_teacher'
    },
    isTeachingAssistant(): boolean {
      return this.currentRole === 'teaching_assistant'
    },
    isTeacher(): boolean {
      return this.isMainTeacher || this.isTeachingAssistant
    },
    isStudent(): boolean {
      return this.currentRole === 'student'
    },
    currentActiveRole(): string {
      return this.currentRole
    },
    roleLabel(): string {
      return (
        {
          administrator: 'Administrador',
          main_teacher: 'Professor Regente',
          teaching_assistant: 'Professor Assistente',
          student: 'Aluno'
        } as Record<string, string>
      )[this.currentRole] ?? ''
    }
  }
})
