import axios from 'axios'
import type { AxiosResponse } from 'axios'
import { useAppearanceStore } from '@/stores/appearance'
import { useUserStore } from '@/stores/user'
import AppError from '@/models/AppError'
import type PersonDto from '@/models/PersonDto'
import type CourseDto from '@/models/CourseDto'
import type UCDto from '@/models/UCDto'
import type SubmissionDto from '@/models/SubmissionDto'
import router from '@/router'
import { demoAdapter, isDemo } from '@/demo/server'

const httpClient = axios.create()
httpClient.defaults.timeout = 50000
httpClient.defaults.baseURL = import.meta.env.VITE_ROOT_API
httpClient.defaults.headers.post['Content-Type'] = 'application/json'
// Demonstração estática: os pedidos são respondidos por um backend simulado no browser.
if (isDemo) httpClient.defaults.adapter = demoAdapter

/** Pedidos cujo 404 é esperado (ex.: correção ainda não existe) e não deve mostrar erro. */
const QUIET_404 = [/\/correction$/]

export default class RemoteService {
  // Métodos de recursos
  static async login(username: string, password: string): Promise<{ token: string; expiresAt: string; user: any }> {
    return httpClient.post('/auth/login', { username, password })
  }

  static async me(): Promise<any> {
    return httpClient.get('/auth/me')
  }

  static async changePassword(currentPassword: string, newPassword: string): Promise<void> {
    return httpClient.put('/me/password', { currentPassword, newPassword })
  }

  static async getMyUCs(): Promise<UCDto[]> {
    return httpClient.get('/me/ucs')
  }

  /** Recursos de todas as UCs do utilizador. */
  static async getResources(): Promise<any[]> {
    const ucs: any[] = await RemoteService.getMyUCs()
    const lists = await Promise.all(ucs.map((uc) => RemoteService.getResourcesByUC(uc.id)))
    return lists.flat()
  }

  static async getResourcesByUC(ucId: number | string): Promise<any[]> {
    return httpClient.get(`/ucs/${ucId}/resources`)
  }

  static async downloadResource(resource: { id: number; fileName?: string; title?: string }): Promise<void> {
    const blob: Blob = await httpClient.get(`/resources/${resource.id}/download`, { responseType: 'blob' })
    saveBlob(blob, resource.fileName || resource.title || 'recurso')
  }

  static async createResource(resource: FormData): Promise<any> {
    const ucId = resource.get('ucId')
    return httpClient.post(`/ucs/${ucId}/resources`, resource, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  }

  static async updateResource(resource: FormData): Promise<any> {
    const id = resource.get('id')
    return httpClient.put(`/resources/${id}`, { title: resource.get('title') })
  }

  static async deleteResource(id: number): Promise<void> {
    return httpClient.delete(`/resources/${id}`)
  }

  static async getAllEvaluations(): Promise<any[]> {
    return httpClient.get('/evaluations')
  }

  static async getUCs(): Promise<UCDto[]> {
    return httpClient.get('/ucs')
  }

  // Método para buscar UCs em que um estudante específico está inscrito
  static async getUCsByStudent(studentId: number | string): Promise<UCDto[]> {
    return httpClient.get(`/people/${studentId}/ucs`)
  }

  // Método para buscar estudantes de uma UC específica
  static async getStudentsByUC(ucId: number | string): Promise<any[]> {
    return httpClient.get(`/ucs/${ucId}/students`)
  }

  // Dashboard methods for main teacher
  static async getUCsByRegent(userId: number): Promise<AxiosResponse<any[]>> {
    const ucs: any[] = await RemoteService.getMyUCs()
    return { data: ucs.filter((uc) => uc.profRegente?.id === userId) } as any
  }

  static async getUCsByAssistant(userId: number): Promise<AxiosResponse<any[]>> {
    const ucs: any[] = await RemoteService.getMyUCs()
    return { data: ucs.filter((uc) => (uc.profAssist ?? []).some((a: any) => a.id === userId)) } as any
  }

  static async getUCRecentActivity(ucId: number): Promise<AxiosResponse<any[]>> {
    return httpClient.get(`/ucs/${ucId}/activity`)
  }

  static async getPendingCorrections(ucId: number): Promise<AxiosResponse<any[]>> {
    return httpClient.get(`/ucs/${ucId}/corrections/pending`)
  }

  // Dashboard methods for assistant teacher
  static async getPendingTestCorrections(ucId: number, assistantId: number): Promise<AxiosResponse<any[]>> {
    return httpClient.get(`/ucs/${ucId}/corrections/tests/pending?assistantId=${assistantId}`)
  }

  static async getPendingProjectCorrections(ucId: number, assistantId: number): Promise<AxiosResponse<any[]>> {
    return httpClient.get(`/ucs/${ucId}/corrections/projects/pending?assistantId=${assistantId}`)
  }

  static async getRecentCorrectionsByAssistant(assistantId: number): Promise<AxiosResponse<any[]>> {
    return httpClient.get(`/corrections/recent?assistantId=${assistantId}`)
  }

  // Método para buscar estatísticas de avaliação (quantos corrigidos)
  static async getEvaluationStats(evaluationId: number | string): Promise<{corrected: number, total: number}> {
    return httpClient.get(`/evaluations/${evaluationId}/stats`)
  }

  // Método para submeter correção de teste
  static async submitTestCorrection(
    evaluationId: number | string, 
    studentId: number | string, 
    ucId: number | string,
    grade: number, 
    comments?: string, 
    correctedPdf?: File
  ): Promise<any> {
    const formData = new FormData()
    formData.append('ucId', ucId.toString())
    formData.append('grade', grade.toString())
    if (comments) {
      formData.append('comments', comments)
    }
    if (correctedPdf) {
      formData.append('correctedPdf', correctedPdf)
    }

    return httpClient.post(`/evaluations/${evaluationId}/students/${studentId}/correction`, formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    })
  }

  // Método para buscar correção específica de um teste
  static async getTestCorrection(evaluationId: number | string, studentId: number | string): Promise<any> {
    try {
      return httpClient.get(`/evaluations/${evaluationId}/students/${studentId}/correction`)
    } catch (error: any) {
      // Se for 404, significa que não há correção existente - isso é normal
      if (error.response?.status === 404) {
        return null
      }
      throw error
    }
  }

  // Método para buscar todas as correções de uma avaliação
  static async getTestCorrectionsByEvaluation(evaluationId: number | string): Promise<any[]> {
    return httpClient.get(`/evaluations/${evaluationId}/corrections`)
  }

  // Método para buscar submissões de um professor (das UCs que leciona)
  static async getSubmissionsForTeacher(teacherId: number | string): Promise<SubmissionDto[]> {
    return httpClient.get(`/teachers/${teacherId}/submissions`)
  }

  // Método para avaliar uma submissão (para professores)
  static async gradeSubmission(submissionId: number | string, grade: number, comments?: string): Promise<SubmissionDto> {
    return httpClient.put(`/submissions/${submissionId}/grade`, {
      grade,
      comments: comments || ''
    })
  }

  // Método para buscar todos os usuários
  static async getAllUsers(): Promise<any[]> {
    return httpClient.get('/people') // Usar people em vez de users
  }

  // Métodos de Submission


  static async getSubmissionsByEvaluation(evaluationId: number | string): Promise<any[]> {
    return httpClient.get(`/evaluations/${evaluationId}/submissions`)
  }

  static async getSubmissionsByStudent(studentId: number | string): Promise<any[]> {
    return httpClient.get(`/students/${studentId}/submissions`)
  }

  static async createIndividualSubmission(evaluationId: number | string, studentId: number | string, submission: any): Promise<any> {
    return RemoteService.uploadSubmission(evaluationId, submission?.file ?? submission)
  }

  static async createGroupSubmission(evaluationId: number | string, groupId: number | string, submission: any): Promise<any> {
    return RemoteService.uploadSubmission(evaluationId, submission?.file ?? submission)
  }

  /** Entrega de ficheiro (o backend associa ao aluno autenticado e ao seu grupo). */
  static async uploadSubmission(evaluationId: number | string, file: File): Promise<any> {
    const form = new FormData()
    form.append('file', file)
    return httpClient.post(`/evaluations/${evaluationId}/submissions`, form, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  }

  // Método para download de submissão
  static async downloadSubmission(submissionId: number | string): Promise<Blob> {
    return httpClient.get(`/submissions/${submissionId}/download`, { responseType: 'blob' })
  }

  static async saveSubmission(submission: { id: number; fileName?: string }): Promise<void> {
    saveBlob(await RemoteService.downloadSubmission(submission.id), submission.fileName || 'entrega')
  }

  static async downloadCorrection(studentId: number | string, evaluationId: number | string, name?: string): Promise<void> {
    const blob: Blob = await httpClient.get(
      `/students/${studentId}/evaluations/${evaluationId}/correction/download`, { responseType: 'blob' })
    saveBlob(blob, name || 'correcao.pdf')
  }

  // ...existing métodos da classe RemoteService...
  static async getUCById(ucId: number | string): Promise<UCDto> {
    return httpClient.get(`/ucs/${ucId}`)
  }

  static async getEvaluationsByUC(ucId: number | string): Promise<any[]> {
    return httpClient.get(`/ucs/${ucId}/evaluations`)
  }

  static async getGroupsByUC(ucId: number | string): Promise<any[]> {
    return httpClient.get(`/ucs/${ucId}/groups`)
  }

  static async getAllEvaluationGroups(): Promise<any[]> {
    const ucs: any[] = await RemoteService.getMyUCs()
    return (await Promise.all(ucs.map((uc) => RemoteService.getGroupsByUC(uc.id)))).flat()
  }

  static async getGroupsOfStudent(studentId: number | string): Promise<any[]> {
    return httpClient.get(`/students/${studentId}/groups`)
  }
  static async createGroup(ucId: number | string, group: { groupName: string, membros: (number|string)[], evaluationId?: number }): Promise<any> {
    return httpClient.post(`/ucs/${ucId}/groups`, group)
  }
  static async updateGroup(groupId: number | string, group: { groupName: string, membros: (number|string)[], evaluationId: number }): Promise<any> {
    return httpClient.put(`/groups/${groupId}`, group)
  }
  static async deleteGroup(groupId: number | string): Promise<void> {
    return httpClient.delete(`/groups/${groupId}`)
  }
  static async createEvaluation(ucId: number | string, evaluation: any): Promise<any> {
    return httpClient.post(`/ucs/${ucId}/evaluations`, evaluation)
  }

  static async updateEvaluation(ucId: number | string, id: number | string, evaluation: any): Promise<any> {
    return httpClient.put(`/ucs/${ucId}/evaluations/${id}`, evaluation)
  }

  static async deleteEvaluation(ucId: number | string, id: number | string): Promise<void> {
    return httpClient.delete(`/ucs/${ucId}/evaluations/${id}`)
  }

  static async getRevisionsByUC(ucId: number | string): Promise<any[]> {
    return httpClient.get(`/ucs/${ucId}/revision-requests`)
  }

  static async reviewRevision(id: number | string, approved: boolean, comments?: string): Promise<any> {
    return httpClient.post(`/revision-requests/${id}/approve`, { approved, comments })
  }

  static async completeRevision(id: number | string, newGrade: number, comments?: string): Promise<any> {
    return httpClient.post(`/revision-requests/${id}/complete`, { newGrade, comments })
  }

  static async removeAssistant(ucId: number | string, assistantId: number | string): Promise<any> {
    return httpClient.delete(`/ucs/${ucId}/assistant/${assistantId}`)
  }
  static async getPeople(type?: string): Promise<PersonDto[]> {
    return httpClient.get('/people', { params: type ? { type } : {} })
  }

  static async createPerson(person: PersonDto): Promise<PersonDto> {
    return httpClient.post('/people', person)
  }

  static async updatePerson(id: number, person: PersonDto): Promise<PersonDto> {
    return httpClient.put(`/people/${id}`, person)
  }

  static async deletePerson(id: number): Promise<void> {
    return httpClient.delete(`/people/${id}`)
  }

  static async getCourses(): Promise<CourseDto[]> {
    return httpClient.get('/courses')
  }

  static async createCourse(course: CourseDto): Promise<CourseDto> {
    return httpClient.post('/courses', course)
  }

  static async updateCourse(course: CourseDto): Promise<CourseDto> {
    return httpClient.put(`/courses/${course.id}`, course)
  }

  static async deleteCourse(id: number): Promise<void> {
    return httpClient.delete(`/courses/${id}`)
  }

  static async createUC(uc: UCDto): Promise<UCDto> {
    return httpClient.post('/ucs', uc)
  }

  static async updateUC(uc: UCDto): Promise<UCDto> {
    return httpClient.put(`/ucs/${uc.id}`, uc)
  }

  static async deleteUC(id: number): Promise<void> {
    return httpClient.delete(`/ucs/${id}`)
  }

  static async inscreverAlunosNaUC(ucId: number | string, alunosIds: (number | string)[]): Promise<any> {
    return httpClient.post(`/ucs/${ucId}/students`, alunosIds)
  }

  static async deleteStudentFromUC(ucId: number | string, studentUCId: number | string): Promise<any> {
    return httpClient.delete(`/ucs/${ucId}/students/${studentUCId}`)
  }

  static async associateRegente(ucId: number | string, regenteId: number | string): Promise<any> {
    return httpClient.put(`/ucs/${ucId}/regente`, { regenteId }, {
      headers: { 'Content-Type': 'application/json' }
    })
  }

  static async associateAssistant(ucId: number | string, assistantId: number | string): Promise<any> {
    return httpClient.put(`/ucs/${ucId}/assistant`, { assistantId }, {
      headers: { 'Content-Type': 'application/json' }
    })
  }

  static async errorMessage(error: any): Promise<string> {
    if (error?.message === 'Network Error') return 'Não foi possível contactar o servidor.'
    if (String(error?.message ?? '').startsWith('timeout')) return 'O servidor demorou demasiado a responder.'
    let data = error?.response?.data
    if (data instanceof Blob) {
      try { data = JSON.parse(await data.text()) } catch { data = null }
    }
    return data?.message ?? 'Ocorreu um erro inesperado.'
  }

  // Método para buscar avaliações com notas do aluno
  static async getEvaluationsWithGrades(studentId: number | string): Promise<any[]> {
    return httpClient.get(`/people/${studentId}/evaluations-with-grades`)
  }

  // Método para buscar a média ponderada do aluno
  static async getStudentAverage(studentId: number | string): Promise<number> {
    const res: any = await httpClient.get(`/people/${studentId}/average`)
    return res?.average ?? 0
  }

  // Método para buscar a média de uma UC específica do aluno
  static async getStudentUCAverage(studentId: number | string, ucId: number | string): Promise<number> {
    const res: any = await httpClient.get(`/people/${studentId}/uc/${ucId}/average`)
    return res?.average ?? 0
  }

  // Método para criar pedido de revisão
  static async createRevisionRequest(request: { evaluationId: number, studentId: number, reason: string }): Promise<any> {
    return httpClient.post('/revision-requests', request)
  }

  // Método para buscar pedidos de revisão ativos do aluno
  static async getActiveRevisions(studentId: number | string): Promise<any[]> {
    return httpClient.get(`/students/${studentId}/revision-requests`)
  }

  // Método para buscar correção de teste específica do aluno
  static async getStudentTestCorrection(studentId: number | string, evaluationId: number | string): Promise<any | null> {
    try {
      return await httpClient.get(`/students/${studentId}/evaluations/${evaluationId}/correction`)
    } catch (error: any) {
      if (error.response?.status === 404) {
        return null // Não tem correção ainda
      }
      throw error
    }
  }

  // === NOTIFICATIONS ===
  static async getUserNotifications(userId: number): Promise<any[]> {
    return httpClient.get(`/notifications/user/${userId}`)
  }

  static async getUnreadNotificationCount(userId: number): Promise<number> {
    return httpClient.get(`/notifications/user/${userId}/unread-count`)
  }

  static async markNotificationAsRead(notificationId: number): Promise<void> {
    return httpClient.put(`/notifications/${notificationId}/read`)
  }

  static async markAllNotificationsAsRead(userId: number): Promise<void> {
    return httpClient.put(`/notifications/user/${userId}/read-all`)
  }

  // === UC STATISTICS ===
  static async getUCStatistics(ucId: number): Promise<any> {
    return httpClient.get(`/ucs/${ucId}/statistics`)
  }

  static async handleError(error: any): Promise<never> {
    const status: number | undefined = error?.response?.status
    const appErr = new AppError(await RemoteService.errorMessage(error), error?.response?.data?.code ?? -1, status)
    const appearance = useAppearanceStore()
    appearance.loading = false
    const url: string = error?.config?.url ?? ''

    if (status === 401 && !url.includes('/auth/login')) {
      useUserStore().clearUser()
      appearance.notify('A sua sessão expirou. Inicie sessão novamente.', 'warning')
      router.push({ name: 'login', query: { redirect: router.currentRoute.value.fullPath } })
    } else if (!(status === 404 && QUIET_404.some((r) => r.test(url)))) {
      appearance.pushError(appErr)
    }
    // Compatibilidade com código que verifica error.response?.status
    ;(appErr as any).response = { status, data: error?.response?.data }
    throw appErr
  }
}

function saveBlob(blob: Blob, filename: string) {
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  document.body.appendChild(a)
  a.click()
  a.remove()
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}

httpClient.interceptors.request.use((request) => {
  const token = useUserStore().token
  if (token) request.headers.Authorization = `Bearer ${token}`
  return request
})
httpClient.interceptors.response.use((response) => response.data, RemoteService.handleError)
