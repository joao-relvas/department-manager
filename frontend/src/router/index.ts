import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { useRoleStore } from '@/stores/role'
import { BRAND } from '@/brand'

type Role = 'administrator' | 'main_teacher' | 'teaching_assistant' | 'student'
const TEACHERS: Role[] = ['main_teacher', 'teaching_assistant']
const ACADEMIC: Role[] = ['main_teacher', 'teaching_assistant', 'student']

declare module 'vue-router' {
  interface RouteMeta {
    public?: boolean
    roles?: Role[]
    title?: string
  }
}

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  scrollBehavior: () => ({ top: 0 }),
  routes: [
    { path: '/login', name: 'login', component: () => import('@/views/LoginView.vue'), meta: { public: true, title: 'Entrar' } },
    { path: '/', name: 'home', component: () => import('@/views/HomeView.vue'), meta: { title: 'Início' } },
    { path: '/people', name: 'people', component: () => import('@/views/people/PeopleView.vue'), meta: { roles: ['administrator'], title: 'Pessoas' } },
    { path: '/courses', name: 'courses', component: () => import('@/views/courses/CoursesView.vue'), meta: { roles: ['administrator'], title: 'Cursos' } },
    { path: '/statistics', name: 'statistics', component: () => import('@/views/statistics/StatisticsView.vue'), meta: { roles: TEACHERS, title: 'Estatísticas' } },
    { path: '/ucs', name: 'ucs', component: () => import('@/views/ucs/UCView.vue'), meta: { title: 'Unidades curriculares' } },
    { path: '/ucs/:id', name: 'UCDetails', component: () => import('@/views/ucs/UCDetails.vue'), meta: { title: 'Unidade curricular' } },
    { path: '/calendar', name: 'calendar', component: () => import('@/views/calendar/CalendarView.vue'), meta: { roles: ACADEMIC, title: 'Calendário' } },
    { path: '/submissions', name: 'submissions', component: () => import('@/views/submissions/SubmissionsView.vue'), meta: { roles: ACADEMIC, title: 'Entregas' } },
    { path: '/dashboard/:id', name: 'dashboard', component: () => import('@/views/dashboards/DashboardWrapper.vue'), meta: { roles: ACADEMIC, title: 'Painel' } },
    { path: '/revision', name: 'revisions', component: () => import('@/views/revision/RevisionView.vue'), meta: { roles: ACADEMIC, title: 'Revisões' } },
    { path: '/notifications', name: 'notifications', component: () => import('@/views/notifications/NotificationsView.vue'), meta: { roles: ACADEMIC, title: 'Notificações' } },
    { path: '/:pathMatch(.*)*', redirect: '/' }
  ]
})

router.beforeEach((to) => {
  const user = useUserStore()
  const role = useRoleStore()

  if (to.meta.public) {
    return to.name === 'login' && user.isLoggedIn ? '/' : true
  }
  if (!user.isLoggedIn) {
    if (user.user) user.clearUser() // token expirado
    return { name: 'login', query: to.fullPath !== '/' ? { redirect: to.fullPath } : {} }
  }
  // Início: cada perfil tem a sua página principal
  if (to.name === 'home' && !role.isAdministrator) {
    return { name: 'dashboard', params: { id: user.user!.id } }
  }
  if (to.meta.roles && !to.meta.roles.includes(role.currentRole as Role)) {
    return '/'
  }
  // O painel é sempre o do próprio utilizador
  if (to.name === 'dashboard' && String(to.params.id) !== String(user.user!.id)) {
    return { name: 'dashboard', params: { id: user.user!.id } }
  }
  return true
})

router.afterEach((to) => {
  document.title = to.meta.title ? `${to.meta.title} · ${BRAND.name}` : BRAND.name
})

export default router
