import { computed } from 'vue'
import { useRoleStore } from '@/stores/role'
import { useUserStore } from '@/stores/user'

export interface NavItem {
  title: string
  to: string
  icon: string
}
export interface NavSection {
  header?: string
  items: NavItem[]
}

/** Itens de navegação por papel (uma única fonte para menu e atalhos). */
export function useNavigation() {
  const role = useRoleStore()
  const user = useUserStore()

  return computed<NavSection[]>(() => {
    if (!user.user) return []
    if (role.isAdministrator) {
      return [
        { items: [{ title: 'Início', to: '/', icon: 'mdi-view-dashboard-outline' }] },
        {
          header: 'Gestão',
          items: [
            { title: 'Pessoas', to: '/people', icon: 'mdi-account-group-outline' },
            { title: 'Cursos', to: '/courses', icon: 'mdi-school-outline' },
            { title: 'Unidades curriculares', to: '/ucs', icon: 'mdi-book-open-page-variant-outline' }
          ]
        }
      ]
    }
    const academic: NavItem[] = [
      { title: 'Unidades curriculares', to: '/ucs', icon: 'mdi-book-open-page-variant-outline' },
      { title: 'Calendário', to: '/calendar', icon: 'mdi-calendar-month-outline' },
      { title: role.isStudent ? 'Entregas' : 'Entregas e correções', to: '/submissions', icon: 'mdi-tray-arrow-up' },
      { title: 'Revisões de nota', to: '/revision', icon: 'mdi-file-document-edit-outline' }
    ]
    const sections: NavSection[] = [
      { items: [{ title: 'Painel', to: `/dashboard/${user.user.id}`, icon: 'mdi-view-dashboard-outline' }] },
      { header: 'Académico', items: academic }
    ]
    if (role.isTeacher) {
      sections.push({
        header: 'Análise',
        items: [{ title: 'Estatísticas', to: '/statistics', icon: 'mdi-chart-box-outline' }]
      })
    }
    sections.push({
      header: 'Conta',
      items: [{ title: 'Notificações', to: '/notifications', icon: 'mdi-bell-outline' }]
    })
    return sections
  })
}
