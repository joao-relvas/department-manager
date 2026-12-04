/**
 * Backend simulado para a demonstração estática (GitHub Pages).
 *
 * Reproduz, no browser, os endpoints e as regras do backend Spring Boot
 * (permissões do AccessGuard, validações, notas, revisões, notificações).
 * O estado vive em sessionStorage: sobrevive a um refresh, mas cada separador
 * novo começa com os dados de demonstração originais.
 */
import { AxiosError, AxiosHeaders, type AxiosAdapter, type InternalAxiosRequestConfig } from 'axios'
import { seed, type DB, type Person, type UC, type Evaluation, type Submission, type Revision, type Group, type Correction, type Resource as Res, type PersonType } from './seed'
import { makePdf } from './pdf'

const STORAGE_KEY = 'dms-demo-db-v1'
const TOKEN_PREFIX = 'demo.'

// ---------------------------------------------------------------------------
// Estado
// ---------------------------------------------------------------------------
let db: DB = load()
const files = new Map<string, Blob>()

function load(): DB {
  try {
    const raw = sessionStorage.getItem(STORAGE_KEY)
    if (raw) return JSON.parse(raw)
  } catch { /* estado corrompido: recomeça */ }
  return seed()
}
function save() {
  try { sessionStorage.setItem(STORAGE_KEY, JSON.stringify(db)) } catch { /* quota: ignora */ }
}
export function resetDemo() {
  sessionStorage.removeItem(STORAGE_KEY)
  db = seed()
}
const nextId = () => ++db.seq
const now = () => new Date().toISOString()

// ---------------------------------------------------------------------------
// Erros (mesmo formato que o CustomExceptionHandler)
// ---------------------------------------------------------------------------
class ApiError extends Error {
  constructor(public status: number, message: string, public code: number) { super(message) }
}
const E = {
  invalid: (msg: string) => new ApiError(400, msg, 1000),
  personName: () => new ApiError(400, 'O nome da pessoa especificado não é válido.', 1002),
  personType: (t: string) => new ApiError(400, `Tipo de pessoa inválido para esta operação: ${t}`, 1010),
  grade: () => new ApiError(400, 'A nota deve estar entre 0 e 20.', 1011),
  dateTaken: () => new ApiError(400, 'Já existe uma avaliação neste dia para esta UC.', 1013),
  credentials: () => new ApiError(401, 'Identificador ou palavra-passe inválidos.', 2001),
  unauthenticated: () => new ApiError(401, 'Sessão inválida ou expirada.', 2001),
  denied: () => new ApiError(403, 'Não tem permissão para realizar esta operação.', 2003),
  noPerson: (id: unknown) => new ApiError(404, `Não existe nenhuma pessoa com o ID ${id}`, 1001),
  noCourse: (id: unknown) => new ApiError(404, `Não existe nenhum curso com o ID ${id}`, 1004),
  noUC: (id: unknown) => new ApiError(404, `Não existe nenhuma UC com o ID ${id}`, 1005),
  noEval: (id: unknown) => new ApiError(404, `Não existe nenhuma avaliação com o ID ${id}`, 1006),
  noGroup: (id: unknown) => new ApiError(404, `Não existe nenhum grupo com o ID ${id}`, 1007),
  noSub: (id: unknown) => new ApiError(404, `Não existe nenhuma submissão com o ID ${id}`, 1008),
  noRes: (id: unknown) => new ApiError(404, `Não existe nenhum recurso com o ID ${id}`, 1009),
  noRev: (id: unknown) => new ApiError(404, `Não existe nenhum pedido de revisão com o ID ${id}`, 1014),
  noNotif: (id: unknown) => new ApiError(404, `Não existe nenhuma notificação com o ID ${id}`, 1015),
  noFile: () => new ApiError(404, 'O ficheiro pedido não existe.', 1016),
  personExists: (u: string) => new ApiError(409, `Já existe uma pessoa com o identificador ${u}`, 1003),
  courseExists: (c: string) => new ApiError(409, `Já existe um curso com o código ${c}`, 1017),
  conflict: (msg: string) => new ApiError(409, msg, 1018),
  notFound: () => new ApiError(404, 'Recurso não encontrado.', 404)
}

// ---------------------------------------------------------------------------
// Utilitários
// ---------------------------------------------------------------------------
const cmp = (a: string, b: string) => a.localeCompare(b, 'pt', { sensitivity: 'base' })
const byName = <T extends { name: string }>(a: T, b: T) => cmp(a.name, b.name)
const clean = (s: unknown) => (typeof s === 'string' && s.trim() ? s.trim() : null)
const num = (v: unknown) => (v === null || v === undefined || v === '' ? null : Number(v))

function person(id: number): Person {
  const p = db.people.find((x) => x.id === id)
  if (!p) throw E.noPerson(id)
  return p
}
function uc(id: number): UC {
  const u = db.ucs.find((x) => x.id === id)
  if (!u) throw E.noUC(id)
  return u
}
function evaluation(id: number): Evaluation {
  const e = db.evaluations.find((x) => x.id === id)
  if (!e) throw E.noEval(id)
  return e
}
function group(id: number): Group {
  const g = db.groups.find((x) => x.id === id)
  if (!g) throw E.noGroup(id)
  return g
}
function submission(id: number): Submission {
  const s = db.submissions.find((x) => x.id === id)
  if (!s) throw E.noSub(id)
  return s
}
const enrolledIds = (ucId: number) => db.enrollments.filter((e) => e.ucId === ucId).map((e) => e.personId)
const isEnrolledIn = (ucId: number, pid: number) => db.enrollments.some((e) => e.ucId === ucId && e.personId === pid)
const ucsEnrolled = (pid: number) => db.enrollments.filter((e) => e.personId === pid).map((e) => uc(e.ucId))

// ---------------------------------------------------------------------------
// DTOs (mesma forma que os records Java)
// ---------------------------------------------------------------------------
const courseEntity = (id: number | null) => {
  const c = id == null ? null : db.courses.find((x) => x.id === id)
  return c ? { id: c.id, code: c.code, name: c.name, duration: c.duration } : null
}
const personDto = (p: Person) => ({ id: p.id, name: p.name, username: p.username, type: p.type, email: p.email, curso: courseEntity(p.curso) })
function ucDto(u: UC, includeStudents: boolean) {
  return {
    id: u.id, code: u.code, name: u.name, semester: u.semester, ects: u.ects,
    cursos: u.courses.map(courseEntity).filter(Boolean),
    profRegente: u.regente != null ? personDto(person(u.regente)) : null,
    profAssist: u.assistants.map((a) => personDto(person(a))).sort(byName),
    students: includeStudents
      ? db.enrollments.filter((e) => e.ucId === u.id)
        .map((e) => ({ id: e.id, person: personDto(person(e.personId)), grade: e.grade, status: e.status }))
        .sort((a, b) => cmp(a.person.name, b.person.name))
      : null
  }
}
const sortedUCs = (list: UC[]) => [...new Set(list)].sort((a, b) => cmp(a.code, b.code)).map((u) => ucDto(u, false))
function courseDto(c: (typeof db.courses)[number]) {
  return {
    id: c.id, code: c.code, name: c.name, duration: c.duration,
    ucs: db.ucs.filter((u) => u.courses.includes(c.id)).map((u) => ({ id: u.id, code: u.code, name: u.name })).sort((a, b) => cmp(a.code, b.code)),
    ucIds: null
  }
}
function evaluationDto(e: Evaluation) {
  const u = uc(e.ucId)
  return { id: e.id, title: e.title, type: e.type, dateTime: e.dateTime, weight: e.weight, notes: e.notes, ucId: u.id, ucCode: u.code, ucName: u.name }
}
const byDate = (a: Evaluation, b: Evaluation) => a.dateTime.localeCompare(b.dateTime)
function groupDtos(groups: Group[]) {
  return [...groups].sort((a, b) => cmp(a.groupName, b.groupName)).map((g) => {
    const e = evaluation(g.evaluationId)
    const members = g.members.map((id) => db.people.find((p) => p.id === id)).filter(Boolean)
      .map((p) => ({ id: p!.id, name: p!.name, username: p!.username })).sort(byName)
    return { id: g.id, groupName: g.groupName, evaluationId: e.id, evaluationTitle: e.title, ucId: e.ucId, grade: g.grade, members, membros: members.map((m) => m.id) }
  })
}
function submissionDto(s: Submission) {
  return {
    id: s.id, fileName: s.fileName, fileSize: s.fileSize, submissionDateTime: s.submissionDateTime, evaluationId: s.evaluationId,
    studentId: s.studentId, studentName: db.people.find((p) => p.id === s.studentId)?.name ?? null, groupId: s.groupId,
    groupName: s.groupId == null ? null : db.groups.find((g) => g.id === s.groupId)?.groupName ?? null,
    status: s.status, grade: s.grade, comments: s.comments
  }
}
const subsDesc = (list: Submission[]) => [...list].sort((a, b) => b.submissionDateTime.localeCompare(a.submissionDateTime)).map(submissionDto)
function correctionDto(c: Correction) {
  const e = evaluation(c.evaluationId), u = uc(c.ucId), s = person(c.studentId)
  return {
    id: c.id, studentId: s.id, studentName: s.name, ucId: u.id, ucName: u.name, evaluationId: e.id, evaluationTitle: e.title,
    grade: c.grade, comments: c.comments, hasPdf: c.pdfKey != null, correctedPdfName: c.pdfName,
    correctedByName: c.correctedBy != null ? db.people.find((p) => p.id === c.correctedBy)?.name ?? null : null,
    createdAt: c.createdAt, updatedAt: c.updatedAt
  }
}
function revisionDto(r: Revision) {
  const e = evaluation(r.evaluationId), s = person(r.studentId), u = uc(e.ucId)
  const name = (id: number | null) => (id == null ? null : db.people.find((p) => p.id === id)?.name ?? null)
  return {
    id: r.id, evaluationId: e.id, evaluationTitle: e.title, evaluationType: e.type, studentId: s.id, studentName: s.name,
    studentUsername: s.username, reason: r.reason, status: r.status, originalGrade: r.originalGrade, revisedGrade: r.revisedGrade,
    createdAt: r.createdAt, approvedAt: r.approvedAt, completedAt: r.completedAt,
    approvedByAssistantId: r.approvedBy, approvedByAssistantName: name(r.approvedBy),
    revisedByTeacherId: r.revisedBy, revisedByTeacherName: name(r.revisedBy),
    assistantComments: r.assistantComments, teacherComments: r.teacherComments, ucId: u.id, ucName: u.name
  }
}
const resourceDto = (r: Res) => ({ id: r.id, title: r.title, ucId: r.ucId, fileName: r.fileName, fileSize: r.fileSize, createdAt: r.createdAt })

// ---------------------------------------------------------------------------
// Notas (GradeService)
// ---------------------------------------------------------------------------
function forStudentInEvaluation(evaluationId: number, sid: number) {
  return db.submissions.filter((s) => s.evaluationId === evaluationId &&
    (s.studentId === sid || (s.groupId != null && db.groups.some((g) => g.id === s.groupId && g.members.includes(sid)))))
}
function latestGrade(evaluationId: number, sid: number, type: 'ORIGINAL' | 'REVISION') {
  return db.grades.filter((g) => g.evaluationId === evaluationId && g.studentId === sid && g.gradeType === type)
    .sort((a, b) => b.createdAt.localeCompare(a.createdAt))[0]?.grade ?? null
}
function gradeFor(e: Evaluation, sid: number) {
  const original = e.type === 'PROJETO'
    ? forStudentInEvaluation(e.id, sid).map((s) => s.grade).filter((g): g is number => g != null).reduce<number | null>((m, g) => (m == null || g > m ? g : m), null)
    : latestGrade(e.id, sid, 'ORIGINAL')
  const revision = latestGrade(e.id, sid, 'REVISION')
  const finalGrade = [original, revision].filter((g): g is number => g != null).reduce<number | null>((m, g) => (m == null || g > m ? g : m), null)
  return { original, revision, finalGrade }
}
function ucAverage(sid: number, ucId: number) {
  let weighted = 0, weights = 0
  for (const e of db.evaluations.filter((x) => x.ucId === ucId)) {
    const g = gradeFor(e, sid).finalGrade, w = e.weight ?? 0
    if (g != null && w > 0) { weighted += g * w; weights += w }
  }
  return weights === 0 ? null : weighted / weights
}
function overallAverage(sid: number) {
  let weighted = 0, ects = 0
  for (const u of ucsEnrolled(sid)) {
    const avg = ucAverage(sid, u.id)
    if (avg != null && u.ects > 0) { weighted += avg * u.ects; ects += u.ects }
  }
  return ects === 0 ? null : weighted / ects
}

// ---------------------------------------------------------------------------
// Notificações (NotificationService)
// ---------------------------------------------------------------------------
function notify(message: string, ucId: number, destineType: PersonType, type: string, evaluationId: number | null, recipientId: number | null = null) {
  db.notifications.push({ id: nextId(), message: message.slice(0, 500), ucId, destineType, createdAt: now(), recipientId, evaluationId, notificationType: type })
}
const N = {
  newTest: (ucId: number, eid: number, t: string) => notify('Novo teste agendado: ' + t, ucId, 'STUDENT', 'NEW_TEST', eid),
  newProject: (ucId: number, eid: number, t: string) => notify('Novo projeto disponível: ' + t, ucId, 'STUDENT', 'NEW_PROJECT', eid),
  submitted: (ucId: number, eid: number, t: string) => {
    notify('Nova entrega para avaliar: ' + t, ucId, 'MAIN_TEACHER', 'PROJECT_SUBMITTED', eid)
    notify('Nova entrega para avaliar: ' + t, ucId, 'TEACHING_ASSISTANT', 'PROJECT_SUBMITTED', eid)
  },
  grade: (ucId: number, eid: number, t: string, sid: number) => notify('Nova nota disponível: ' + t, ucId, 'STUDENT', 'GRADE_AVAILABLE', eid, sid),
  revisionRequested: (ucId: number, eid: number, t: string) => {
    notify('Novo pedido de revisão: ' + t, ucId, 'TEACHING_ASSISTANT', 'REVISION_REQUESTED', eid)
    notify('Novo pedido de revisão: ' + t, ucId, 'MAIN_TEACHER', 'REVISION_REQUESTED', eid)
  },
  revisionResult: (ucId: number, eid: number, t: string, sid: number, completed: boolean) => notify(
    completed ? `A revisão de "${t}" foi concluída. Consulte a nova nota.` : `O seu pedido de revisão de "${t}" foi rejeitado.`,
    ucId, 'STUDENT', 'REVISION_RESULT', eid, sid)
}
function notificationsFor(p: Person) {
  let ucIds: number[] = []
  if (p.type === 'STUDENT') ucIds = db.enrollments.filter((e) => e.personId === p.id).map((e) => e.ucId)
  else if (p.type === 'MAIN_TEACHER') ucIds = db.ucs.filter((u) => u.regente === p.id).map((u) => u.id)
  else if (p.type === 'TEACHING_ASSISTANT') ucIds = db.ucs.filter((u) => u.assistants.includes(p.id)).map((u) => u.id)
  return db.notifications
    .filter((n) => ucIds.includes(n.ucId) && n.destineType === p.type && (n.recipientId == null || n.recipientId === p.id))
    .sort((a, b) => b.createdAt.localeCompare(a.createdAt) || b.id - a.id)
    .slice(0, 100)
}
const isRead = (nid: number, pid: number) => db.reads.includes(`${nid}:${pid}`)

// ---------------------------------------------------------------------------
// Ficheiros
// ---------------------------------------------------------------------------
function storeFile(file: unknown): { key: string; name: string; size: number } {
  if (!(file instanceof Blob) || file.size === 0) throw E.invalid('Ficheiro inválido: ficheiro em falta ou vazio')
  const key = `mem:${nextId()}`
  files.set(key, file)
  return { key, name: (file as File).name || 'ficheiro', size: file.size }
}
function readFile(key: string | null, name: string): Blob {
  if (!key) throw E.noFile()
  const f = files.get(key)
  if (f) return f
  // Ficheiros de exemplo (ou carregados antes de um refresh): gera um PDF ilustrativo.
  return makePdf([name, '', 'Ficheiro de demonstração.', 'Nesta versão de demonstração os ficheiros não são guardados num servidor.'])
}

// ---------------------------------------------------------------------------
// Contexto do pedido + AccessGuard
// ---------------------------------------------------------------------------
interface Ctx { me: Person | null; params: Record<string, string>; query: URLSearchParams; body: any; form: FormData | null }
function meOf(ctx: Ctx): Person {
  if (!ctx.me) throw E.unauthenticated()
  return ctx.me
}
function guard(ctx: Ctx) {
  const me = meOf(ctx)
  const isAdmin = me.type === 'ADMINISTRATOR'
  const isRegente = (ucId: number) => db.ucs.some((u) => u.id === ucId && u.regente === me.id)
  const isAssistant = (ucId: number) => db.ucs.some((u) => u.id === ucId && u.assistants.includes(me.id))
  const isStaff = (ucId: number) => isRegente(ucId) || isAssistant(ucId)
  const isEnrolled = (ucId: number) => isEnrolledIn(ucId, me.id)
  const isMember = (ucId: number) => isAdmin || isStaff(ucId) || isEnrolled(ucId)
  const teachesStudent = (sid: number) => (me.type === 'MAIN_TEACHER' || me.type === 'TEACHING_ASSISTANT') &&
    db.enrollments.some((e) => e.personId === sid && (isStaff(e.ucId)))
  const check = (ok: boolean) => { if (!ok) throw E.denied() }
  return {
    me, isAdmin, isRegente, isStaff, isEnrolled, isMember,
    requireAdmin: () => check(isAdmin),
    requireRegente: (ucId: number) => check(isRegente(ucId)),
    requireStaff: (ucId: number) => check(isStaff(ucId)),
    requireStaffOrAdmin: (ucId: number) => check(isAdmin || isStaff(ucId)),
    requireMember: (ucId: number) => check(isMember(ucId)),
    requireSelf: (pid: number) => check(pid === me.id),
    requireSelfOrAdmin: (pid: number) => check(pid === me.id || isAdmin),
    requireStudentAccess: (sid: number) => check(sid === me.id || isAdmin || teachesStudent(sid))
  }
}

// ---------------------------------------------------------------------------
// Rotas
// ---------------------------------------------------------------------------
type Handler = (ctx: Ctx) => unknown
const routes: { method: string; re: RegExp; keys: string[]; handler: Handler; public?: boolean }[] = []
function route(method: string, path: string, handler: Handler, isPublic = false) {
  const keys: string[] = []
  const re = new RegExp('^' + path.replace(/\{(\w+)\}/g, (_, k) => { keys.push(k); return '([^/]+)' }) + '/?$')
  routes.push({ method, re, keys, handler, public: isPublic })
}
const id = (ctx: Ctx, k: string) => Number(ctx.params[k])

// --- auth -----------------------------------------------------------------
const attempts = new Map<string, { n: number; until: number }>()
route('POST', '/auth/login', (ctx) => {
  const username = clean(ctx.body?.username), password = ctx.body?.password
  if (!username || !password) throw E.credentials()
  const key = username.toLowerCase(), a = attempts.get(key)
  if (a && a.until > Date.now()) throw new ApiError(429, 'Demasiadas tentativas falhadas. Tente novamente dentro de 5 minutos.', 2002)
  const p = db.people.find((x) => x.username.toLowerCase() === key)
  if (!p || p.password !== password) {
    const n = (a?.n ?? 0) + 1
    attempts.set(key, { n, until: n >= 5 ? Date.now() + 5 * 60_000 : 0 })
    throw E.credentials()
  }
  attempts.delete(key)
  return { token: TOKEN_PREFIX + p.id, expiresAt: new Date(Date.now() + 480 * 60_000).toISOString(), user: personDto(p) }
}, true)
route('POST', '/login', (ctx) => routes[0].handler(ctx), true)
route('GET', '/health', () => ({ status: 'UP' }), true)
route('GET', '/auth/me', (ctx) => personDto(meOf(ctx)))

// --- people ---------------------------------------------------------------
function parseType(t: unknown): PersonType {
  const s = String(t ?? '').trim()
  const map: Record<string, PersonType> = { 'Professor Regente': 'MAIN_TEACHER', 'Professor Assistente': 'TEACHING_ASSISTANT', Aluno: 'STUDENT', Administrador: 'ADMINISTRATOR' }
  if (map[s]) return map[s]
  const up = s.toUpperCase()
  if (['ADMINISTRATOR', 'MAIN_TEACHER', 'TEACHING_ASSISTANT', 'STUDENT'].includes(up)) return up as PersonType
  throw E.personType(s || '(vazio)')
}
function validatePassword(pw: unknown) {
  if (typeof pw !== 'string' || pw.length < 8) throw E.invalid('A password deve ter pelo menos 8 caracteres.')
  if (pw.length > 72) throw E.invalid('A password não pode exceder 72 caracteres.')
}
function validateBasics(dto: any) {
  if (!clean(dto?.name)) throw E.personName()
  if (!clean(dto?.username) || !/^[A-Za-z0-9._-]{2,32}$/.test(dto.username.trim()))
    throw E.invalid("Identificador inválido (2–32 caracteres: letras, números, '.', '_' ou '-').")
  const email = clean(dto.email)
  if (email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) throw E.invalid('Email inválido.')
}
function resolveCourse(type: PersonType, curso: any): number | null {
  if (type !== 'STUDENT' || curso?.id == null) return null
  if (!db.courses.some((c) => c.id === Number(curso.id))) throw E.noCourse(curso.id)
  return Number(curso.id)
}
const hasRoleLinks = (pid: number) => db.enrollments.some((e) => e.personId === pid) || db.ucs.some((u) => u.regente === pid || u.assistants.includes(pid))

route('GET', '/people', (ctx) => {
  const g = guard(ctx)
  if (!g.isAdmin && g.me.type !== 'MAIN_TEACHER') g.requireAdmin()
  const t = ctx.query.get('type')
  const type = t ? parseType(t) : null
  return db.people.filter((p) => !type || p.type === type).sort(byName).map(personDto)
})
route('POST', '/people', (ctx) => {
  guard(ctx).requireAdmin()
  const dto = ctx.body
  validateBasics(dto); validatePassword(dto.password)
  const username = dto.username.trim()
  if (db.people.some((p) => p.username.toLowerCase() === username.toLowerCase())) throw E.personExists(username)
  const type = parseType(dto.type)
  const p: Person = { id: nextId(), name: dto.name.trim(), username, type, email: clean(dto.email), curso: resolveCourse(type, dto.curso), password: dto.password }
  db.people.push(p)
  return personDto(p)
})
route('GET', '/people/{id}', (ctx) => { guard(ctx).requireStudentAccess(id(ctx, 'id')); return personDto(person(id(ctx, 'id'))) })
route('PUT', '/people/{id}', (ctx) => {
  guard(ctx).requireAdmin()
  const p = person(id(ctx, 'id')), dto = ctx.body
  validateBasics(dto)
  const username = dto.username.trim()
  if (username.toLowerCase() !== p.username.toLowerCase() && db.people.some((x) => x.username.toLowerCase() === username.toLowerCase())) throw E.personExists(username)
  const type = parseType(dto.type)
  if (type !== p.type && hasRoleLinks(p.id)) throw E.conflict('Não é possível mudar o cargo de alguém associado a UCs. Remova primeiro as associações.')
  Object.assign(p, { name: dto.name.trim(), username, type, email: clean(dto.email), curso: resolveCourse(type, dto.curso) })
  if (dto.password) { validatePassword(dto.password); p.password = dto.password }
  return personDto(p)
})
route('DELETE', '/people/{id}', (ctx) => {
  const g = guard(ctx); g.requireAdmin()
  const pid = id(ctx, 'id'); person(pid)
  if (pid === g.me.id) throw E.conflict('Não pode remover a sua própria conta.')
  if (db.ucs.some((u) => u.regente === pid)) throw E.conflict('Esta pessoa é regente de UCs. Atribua outro regente primeiro.')
  if (db.submissions.some((s) => s.studentId === pid) || db.corrections.some((c) => c.studentId === pid) || db.revisions.some((r) => r.studentId === pid))
    throw E.conflict('Esta pessoa tem entregas, correções ou revisões registadas e não pode ser removida.')
  db.ucs.forEach((u) => { u.assistants = u.assistants.filter((a) => a !== pid) })
  db.enrollments = db.enrollments.filter((e) => e.personId !== pid)
  db.groups.forEach((gr) => { gr.members = gr.members.filter((m) => m !== pid) })
  db.people = db.people.filter((p) => p.id !== pid)
})
route('PUT', '/me/password', (ctx) => {
  const me = meOf(ctx)
  if (ctx.body?.currentPassword !== me.password) throw E.invalid('A password atual está incorreta.')
  validatePassword(ctx.body?.newPassword)
  me.password = ctx.body.newPassword
})
route('GET', '/people/{id}/ucs', (ctx) => {
  const pid = id(ctx, 'id'); guard(ctx).requireStudentAccess(pid)
  return sortedUCs([...db.ucs.filter((u) => u.regente === pid), ...db.ucs.filter((u) => u.assistants.includes(pid)), ...ucsEnrolled(pid)])
})
route('GET', '/people/{id}/evaluations-with-grades', (ctx) => {
  const sid = id(ctx, 'id'); guard(ctx).requireStudentAccess(sid); person(sid)
  const ucIds = ucsEnrolled(sid).map((u) => u.id)
  return db.evaluations.filter((e) => ucIds.includes(e.ucId)).sort(byDate).map((e) => {
    const g = gradeFor(e, sid)
    return { id: e.id, title: e.title, type: e.type, dateTime: e.dateTime, weight: e.weight, notes: e.notes, ucId: e.ucId, ucName: uc(e.ucId).name, grade: g.finalGrade, originalGrade: g.original, revisionGrade: g.revision }
  })
})
route('GET', '/people/{id}/average', (ctx) => { const sid = id(ctx, 'id'); guard(ctx).requireStudentAccess(sid); return { average: overallAverage(sid) } })
route('GET', '/people/{id}/uc/{ucId}/average', (ctx) => { const sid = id(ctx, 'id'); guard(ctx).requireStudentAccess(sid); return { average: ucAverage(sid, id(ctx, 'ucId')) } })

// --- courses --------------------------------------------------------------
function validateCourse(dto: any) {
  const errors: string[] = []
  if (!clean(dto?.code)) errors.push('code: não deve estar em branco')
  if (!clean(dto?.name)) errors.push('name: não deve estar em branco')
  const d = num(dto?.duration)
  if (d == null) errors.push('duration: não deve ser nulo')
  else if (d < 1 || d > 10) errors.push('duration: deve estar entre 1 e 10')
  if (errors.length) throw E.invalid(errors.join('; '))
}
function saveCourse(cid: number | null, dto: any) {
  validateCourse(dto)
  const code = dto.code.trim()
  if (db.courses.some((c) => c.code.toLowerCase() === code.toLowerCase() && c.id !== cid)) throw E.courseExists(code)
  let c = cid == null ? null : db.courses.find((x) => x.id === cid)
  if (cid != null && !c) throw E.noCourse(cid)
  if (!c) { c = { id: nextId(), code, name: '', duration: 1 }; db.courses.push(c) }
  Object.assign(c, { code, name: dto.name.trim(), duration: Number(dto.duration) })
  const wanted = new Set<number>((dto.ucIds ?? []).map(Number).filter((x: number) => db.ucs.some((u) => u.id === x)))
  db.ucs.forEach((u) => {
    const has = u.courses.includes(c!.id)
    if (has && !wanted.has(u.id)) u.courses = u.courses.filter((x) => x !== c!.id)
    if (!has && wanted.has(u.id)) u.courses.push(c!.id)
  })
  return courseDto(c)
}
route('GET', '/courses', (ctx) => { meOf(ctx); return [...db.courses].sort((a, b) => cmp(a.code, b.code)).map(courseDto) })
route('GET', '/courses/{id}', (ctx) => { meOf(ctx); const c = db.courses.find((x) => x.id === id(ctx, 'id')); if (!c) throw E.noCourse(ctx.params.id); return courseDto(c) })
route('POST', '/courses', (ctx) => { guard(ctx).requireAdmin(); return saveCourse(null, ctx.body) })
route('PUT', '/courses/{id}', (ctx) => { guard(ctx).requireAdmin(); return saveCourse(id(ctx, 'id'), ctx.body) })
route('DELETE', '/courses/{id}', (ctx) => {
  guard(ctx).requireAdmin()
  const cid = id(ctx, 'id')
  if (!db.courses.some((c) => c.id === cid)) throw E.noCourse(cid)
  db.ucs.forEach((u) => { u.courses = u.courses.filter((x) => x !== cid) })
  db.people.forEach((p) => { if (p.curso === cid) p.curso = null })
  db.courses = db.courses.filter((c) => c.id !== cid)
})

// --- UCs ------------------------------------------------------------------
function validateUC(b: any) {
  const errors: string[] = []
  if (!clean(b?.code)) errors.push('code: não deve estar em branco')
  if (!clean(b?.name)) errors.push('name: não deve estar em branco')
  for (const k of ['semester', 'ects']) {
    const v = num(b?.[k])
    if (v == null) errors.push(`${k}: não deve ser nulo`)
    else if (v < 1) errors.push(`${k}: deve ser maior ou igual a 1`)
  }
  if (errors.length) throw E.invalid(errors.join('; '))
}
route('GET', '/ucs', (ctx) => { meOf(ctx); return sortedUCs(db.ucs) })
route('GET', '/me/ucs', (ctx) => {
  const me = meOf(ctx)
  if (me.type === 'ADMINISTRATOR') return sortedUCs(db.ucs)
  return sortedUCs([...db.ucs.filter((u) => u.regente === me.id), ...db.ucs.filter((u) => u.assistants.includes(me.id)), ...ucsEnrolled(me.id)])
})
route('GET', '/ucs/{id}', (ctx) => { const g = guard(ctx); const u = uc(id(ctx, 'id')); return ucDto(u, g.isMember(u.id)) })
route('POST', '/ucs', (ctx) => {
  guard(ctx).requireAdmin(); validateUC(ctx.body)
  const u: UC = { id: nextId(), code: ctx.body.code.trim(), name: ctx.body.name.trim(), semester: Number(ctx.body.semester), ects: Number(ctx.body.ects), regente: null, assistants: [], courses: [] }
  db.ucs.push(u)
  return ucDto(u, true)
})
route('PUT', '/ucs/{id}', (ctx) => {
  guard(ctx).requireAdmin()
  const u = uc(id(ctx, 'id')); validateUC(ctx.body)
  Object.assign(u, { code: ctx.body.code.trim(), name: ctx.body.name.trim(), semester: Number(ctx.body.semester), ects: Number(ctx.body.ects) })
  return ucDto(u, true)
})
route('DELETE', '/ucs/{id}', (ctx) => {
  guard(ctx).requireAdmin()
  const u = uc(id(ctx, 'id'))
  if (db.evaluations.some((e) => e.ucId === u.id)) throw E.conflict('Não é possível remover uma UC que já tem avaliações. Remova primeiro as avaliações.')
  db.enrollments = db.enrollments.filter((e) => e.ucId !== u.id)
  db.resources = db.resources.filter((r) => r.ucId !== u.id)
  db.ucs = db.ucs.filter((x) => x.id !== u.id)
})
route('PUT', '/ucs/{id}/regente', (ctx) => {
  guard(ctx).requireAdmin()
  const u = uc(id(ctx, 'id'))
  const rid = num(ctx.body?.regenteId)
  if (rid == null) throw E.invalid('ID de pessoa em falta.')
  const p = person(rid)
  if (p.type !== 'MAIN_TEACHER') throw E.personType('é necessário um Professor Regente')
  u.regente = p.id
  return ucDto(u, true)
})
route('PUT', '/ucs/{id}/assistant', (ctx) => {
  const u = uc(id(ctx, 'id')); guard(ctx).requireRegente(u.id)
  const aid = num(ctx.body?.assistantId)
  if (aid == null) throw E.invalid('ID de pessoa em falta.')
  const p = person(aid)
  if (p.type !== 'TEACHING_ASSISTANT') throw E.personType('é necessário um Professor Assistente')
  if (!u.assistants.includes(p.id)) u.assistants.push(p.id)
  return ucDto(u, true)
})
route('DELETE', '/ucs/{id}/assistant/{assistantId}', (ctx) => {
  const u = uc(id(ctx, 'id')); guard(ctx).requireRegente(u.id)
  u.assistants = u.assistants.filter((a) => a !== id(ctx, 'assistantId'))
  return ucDto(u, true)
})
route('POST', '/ucs/{id}/students', (ctx) => {
  const u = uc(id(ctx, 'id')); guard(ctx).requireRegente(u.id)
  for (const sid of (Array.isArray(ctx.body) ? ctx.body : []).map(Number)) {
    const p = person(sid)
    if (p.type !== 'STUDENT') throw E.personType(p.name + ' não é aluno')
    if (!isEnrolledIn(u.id, sid)) db.enrollments.push({ id: nextId(), personId: sid, ucId: u.id, grade: null, status: 'INSCRITO' })
  }
  return ucDto(u, true)
})
route('DELETE', '/ucs/{ucId}/students/{enrollmentId}', (ctx) => {
  const u = uc(id(ctx, 'ucId')); guard(ctx).requireRegente(u.id)
  const eid = id(ctx, 'enrollmentId')
  if (!db.enrollments.some((e) => e.id === eid && e.ucId === u.id)) throw E.noPerson(eid)
  db.enrollments = db.enrollments.filter((e) => e.id !== eid)
  return ucDto(u, true)
})
route('GET', '/ucs/{ucId}/students', (ctx) => {
  const ucId = id(ctx, 'ucId'); guard(ctx).requireStaffOrAdmin(ucId); uc(ucId)
  return enrolledIds(ucId).map((pid) => personDto(person(pid))).sort(byName)
})

// --- evaluations ----------------------------------------------------------
function validateEvaluationDto(dto: any) {
  const errors: string[] = []
  if (!clean(dto?.title)) errors.push('title: não deve estar em branco')
  else if (dto.title.length > 200) errors.push('title: o tamanho deve ser entre 0 e 200')
  if (!['PROJETO', 'TESTE'].includes(dto?.type)) errors.push('type: não deve ser nulo')
  if (!dto?.dateTime || isNaN(Date.parse(dto.dateTime))) errors.push('dateTime: não deve ser nulo')
  const w = num(dto?.weight)
  if (w == null) errors.push('weight: não deve ser nulo')
  else if (w <= 0 || w > 100) errors.push('weight: deve estar entre 0 (exclusive) e 100')
  if (dto?.notes && dto.notes.length > 2000) errors.push('notes: o tamanho deve ser entre 0 e 2000')
  if (errors.length) throw E.invalid(errors.join('; '))
}
/** Igual ao backend: datas sem fuso são UTC. */
const toUtcIso = (s: string) => new Date(/[zZ]|[+-]\d\d:?\d\d$/.test(s) ? s : s + 'Z').toISOString()
function validateEvaluation(ucId: number, selfId: number | null, dto: any) {
  const others = db.evaluations.filter((e) => e.ucId === ucId && e.id !== selfId)
  const day = toUtcIso(dto.dateTime).slice(0, 10)
  if (others.some((e) => e.dateTime.slice(0, 10) === day)) throw E.dateTaken()
  const total = others.reduce((s, e) => s + (e.weight ?? 0), 0) + Number(dto.weight)
  if (total > 100.0001) throw E.invalid(`A soma dos pesos das avaliações da UC não pode exceder 100% (ficaria ${total.toFixed(1)}%).`)
}
function applyEvaluation(e: Evaluation, dto: any) {
  Object.assign(e, { title: dto.title.trim(), type: dto.type, dateTime: toUtcIso(dto.dateTime), weight: Number(dto.weight), notes: dto.notes ?? null })
}
route('GET', '/ucs/{ucId}/evaluations', (ctx) => {
  const ucId = id(ctx, 'ucId'); guard(ctx).requireMember(ucId)
  return db.evaluations.filter((e) => e.ucId === ucId).sort(byDate).map(evaluationDto)
})
route('GET', '/evaluations', (ctx) => {
  const me = meOf(ctx)
  const ucIds = me.type === 'ADMINISTRATOR' ? db.ucs.map((u) => u.id)
    : [...db.ucs.filter((u) => u.regente === me.id || u.assistants.includes(me.id)).map((u) => u.id), ...ucsEnrolled(me.id).map((u) => u.id)]
  return db.evaluations.filter((e) => ucIds.includes(e.ucId)).sort(byDate).map(evaluationDto)
})
route('GET', '/ucs/{ucId}/evaluations/{id}', (ctx) => { guard(ctx).requireMember(id(ctx, 'ucId')); return evaluationDto(evaluation(id(ctx, 'id'))) })
route('POST', '/ucs/{ucId}/evaluations', (ctx) => {
  const ucId = id(ctx, 'ucId'); guard(ctx).requireRegente(ucId)
  const u = uc(ucId); validateEvaluationDto(ctx.body); validateEvaluation(ucId, null, ctx.body)
  const e = { id: nextId(), ucId: u.id } as Evaluation
  applyEvaluation(e, ctx.body); db.evaluations.push(e)
  if (e.type === 'TESTE') N.newTest(ucId, e.id, e.title); else N.newProject(ucId, e.id, e.title)
  return evaluationDto(e)
})
route('PUT', '/ucs/{ucId}/evaluations/{id}', (ctx) => {
  const ucId = id(ctx, 'ucId'); guard(ctx).requireRegente(ucId)
  const e = evaluation(id(ctx, 'id')); validateEvaluationDto(ctx.body); validateEvaluation(ucId, e.id, ctx.body)
  applyEvaluation(e, ctx.body)
  return evaluationDto(e)
})
route('DELETE', '/ucs/{ucId}/evaluations/{id}', (ctx) => {
  guard(ctx).requireRegente(id(ctx, 'ucId'))
  const e = evaluation(id(ctx, 'id'))
  db.grades = db.grades.filter((g) => g.evaluationId !== e.id)
  db.revisions = db.revisions.filter((r) => r.evaluationId !== e.id)
  db.corrections = db.corrections.filter((c) => c.evaluationId !== e.id)
  db.submissions = db.submissions.filter((s) => s.evaluationId !== e.id)
  db.groups = db.groups.filter((g) => g.evaluationId !== e.id)
  const gone = new Set(db.notifications.filter((n) => n.evaluationId === e.id).map((n) => n.id))
  db.notifications = db.notifications.filter((n) => !gone.has(n.id))
  db.reads = db.reads.filter((r) => !gone.has(Number(r.split(':')[0])))
  db.evaluations = db.evaluations.filter((x) => x.id !== e.id)
})
route('GET', '/evaluations/{evaluationId}/stats', (ctx) => {
  const e = evaluation(id(ctx, 'evaluationId')); guard(ctx).requireStaffOrAdmin(e.ucId)
  const students = enrolledIds(e.ucId)
  return { corrected: students.filter((sid) => gradeFor(e, sid).finalGrade != null).length, total: students.length }
})

// --- groups ---------------------------------------------------------------
function validateMembers(e: Evaluation, groupId: number | null, memberIds: unknown) {
  if (!Array.isArray(memberIds) || memberIds.length === 0) throw E.invalid('O grupo tem de ter pelo menos um membro.')
  for (const sid of memberIds.map(Number)) {
    if (!isEnrolledIn(e.ucId, sid)) throw E.invalid(`O aluno ${sid} não está inscrito nesta UC.`)
    if (db.groups.some((g) => g.evaluationId === e.id && g.id !== groupId && g.members.includes(sid)))
      throw E.conflict(`${db.people.find((p) => p.id === sid)?.name ?? sid} já pertence a outro grupo nesta avaliação.`)
  }
}
route('GET', '/ucs/{ucId}/groups', (ctx) => {
  const ucId = id(ctx, 'ucId'); guard(ctx).requireMember(ucId)
  return groupDtos(db.groups.filter((g) => evaluation(g.evaluationId).ucId === ucId))
})
route('POST', '/ucs/{ucId}/groups', (ctx) => {
  const ucId = id(ctx, 'ucId'); guard(ctx).requireRegente(ucId)
  const b = ctx.body ?? {}
  if (b.evaluationId == null) throw E.invalid('Escolha a avaliação do grupo.')
  const e = evaluation(Number(b.evaluationId))
  if (!clean(b.groupName)) throw E.invalid('O grupo precisa de um nome.')
  validateMembers(e, null, b.membros)
  const g: Group = { id: nextId(), evaluationId: e.id, groupName: b.groupName.trim(), grade: null, members: [...new Set<number>(b.membros.map(Number))] }
  db.groups.push(g)
  return groupDtos([g])[0]
})
route('PUT', '/groups/{groupId}', (ctx) => {
  const g = group(id(ctx, 'groupId')); guard(ctx).requireRegente(evaluation(g.evaluationId).ucId)
  const b = ctx.body ?? {}
  const e = b.evaluationId != null ? evaluation(Number(b.evaluationId)) : evaluation(g.evaluationId)
  if (e.ucId !== evaluation(g.evaluationId).ucId) throw E.invalid('A avaliação pertence a outra UC.')
  if (!clean(b.groupName)) throw E.invalid('O grupo precisa de um nome.')
  validateMembers(e, g.id, b.membros)
  Object.assign(g, { evaluationId: e.id, groupName: b.groupName.trim(), members: [...new Set<number>(b.membros.map(Number))] })
  return groupDtos([g])[0]
})
route('DELETE', '/groups/{groupId}', (ctx) => {
  const g = group(id(ctx, 'groupId')); guard(ctx).requireRegente(evaluation(g.evaluationId).ucId)
  if (db.submissions.some((s) => s.groupId === g.id)) throw E.conflict('Não é possível remover um grupo que já fez entregas.')
  db.groups = db.groups.filter((x) => x.id !== g.id)
})
route('GET', '/evaluations/{evaluationId}/groups', (ctx) => {
  const e = evaluation(id(ctx, 'evaluationId')); guard(ctx).requireMember(e.ucId)
  return groupDtos(db.groups.filter((g) => g.evaluationId === e.id))
})
route('GET', '/students/{studentId}/groups', (ctx) => {
  const sid = id(ctx, 'studentId'); guard(ctx).requireStudentAccess(sid)
  return groupDtos(db.groups.filter((g) => g.members.includes(sid)))
})

// --- submissions ----------------------------------------------------------
const isOwner = (s: Submission, pid: number) => s.studentId === pid || (s.groupId != null && db.groups.some((g) => g.id === s.groupId && g.members.includes(pid)))
function authorizedRead(ctx: Ctx, sid: number) {
  const g = guard(ctx), s = submission(sid)
  if (!isOwner(s, g.me.id)) g.requireStaffOrAdmin(evaluation(s.evaluationId).ucId)
  return s
}
route('POST', '/evaluations/{evaluationId}/submissions', (ctx) => {
  const g = guard(ctx), e = evaluation(id(ctx, 'evaluationId'))
  if (g.me.type !== 'STUDENT' || !g.isEnrolled(e.ucId)) throw E.denied()
  if (e.type !== 'PROJETO') throw E.invalid('Só é possível entregar ficheiros para projetos.')
  const groupId = db.groups.find((gr) => gr.evaluationId === e.id && gr.members.includes(g.me.id))?.id ?? null
  const f = storeFile(ctx.form?.get('file'))
  const t = now()
  const s: Submission = { id: nextId(), fileName: f.name, fileKey: f.key, fileSize: f.size, submissionDateTime: t, evaluationId: e.id, studentId: g.me.id, groupId, status: t > e.dateTime ? 'LATE' : 'SUBMITTED', grade: null, comments: null, gradedBy: null, gradedAt: null }
  db.submissions.push(s)
  N.submitted(e.ucId, e.id, e.title)
  return submissionDto(s)
})
route('GET', '/evaluations/{evaluationId}/submissions', (ctx) => {
  const e = evaluation(id(ctx, 'evaluationId')); guard(ctx).requireStaffOrAdmin(e.ucId)
  return subsDesc(db.submissions.filter((s) => s.evaluationId === e.id))
})
route('GET', '/students/{studentId}/submissions', (ctx) => {
  const sid = id(ctx, 'studentId'); guard(ctx).requireStudentAccess(sid)
  return subsDesc(db.submissions.filter((s) => isOwner(s, sid)))
})
route('GET', '/groups/{groupId}/submissions', (ctx) => {
  const gu = guard(ctx), g = group(id(ctx, 'groupId'))
  if (!g.members.includes(gu.me.id)) gu.requireStaffOrAdmin(evaluation(g.evaluationId).ucId)
  return subsDesc(db.submissions.filter((s) => s.groupId === g.id))
})
route('GET', '/teachers/{teacherId}/submissions', (ctx) => {
  const tid = id(ctx, 'teacherId'); guard(ctx).requireSelfOrAdmin(tid)
  const ucIds = db.ucs.filter((u) => u.regente === tid || u.assistants.includes(tid)).map((u) => u.id)
  const evalIds = db.evaluations.filter((e) => ucIds.includes(e.ucId)).map((e) => e.id)
  return subsDesc(db.submissions.filter((s) => evalIds.includes(s.evaluationId)))
})
route('GET', '/submissions/{id}', (ctx) => submissionDto(authorizedRead(ctx, id(ctx, 'id'))))
route('GET', '/submissions/{id}/download', (ctx) => { const s = authorizedRead(ctx, id(ctx, 'id')); return readFile(s.fileKey, s.fileName) })
route('PUT', '/submissions/{id}/grade', (ctx) => {
  const g = guard(ctx), s = submission(id(ctx, 'id')), e = evaluation(s.evaluationId)
  g.requireStaff(e.ucId)
  const grade = num(ctx.body?.grade)
  if (grade == null || grade < 0 || grade > 20) throw E.grade()
  Object.assign(s, { grade, comments: ctx.body?.comments ?? null, status: 'GRADED', gradedBy: g.me.id, gradedAt: now() })
  const recipients = s.groupId == null ? [s.studentId] : (db.groups.find((x) => x.id === s.groupId)?.members ?? [s.studentId])
  recipients.forEach((sid) => N.grade(e.ucId, e.id, e.title, sid))
  return submissionDto(s)
})
route('DELETE', '/submissions/{id}', (ctx) => {
  const s = submission(id(ctx, 'id')); guard(ctx).requireStaffOrAdmin(evaluation(s.evaluationId).ucId)
  db.submissions = db.submissions.filter((x) => x.id !== s.id)
})

// --- test corrections -----------------------------------------------------
function findCorrection(ctx: Ctx, sid: number, eid: number) {
  const g = guard(ctx), e = evaluation(eid)
  if (sid !== g.me.id) g.requireStaffOrAdmin(e.ucId)
  const c = db.corrections.find((x) => x.studentId === sid && x.evaluationId === eid)
  if (!c) throw E.noFile()
  return c
}
route('POST', '/evaluations/{evaluationId}/students/{studentId}/correction', (ctx) => {
  const g = guard(ctx), e = evaluation(id(ctx, 'evaluationId')), sid = id(ctx, 'studentId')
  g.requireStaff(e.ucId)
  if (e.type !== 'TESTE') throw E.invalid('Só é possível corrigir avaliações do tipo teste.')
  const grade = num(ctx.form?.get('grade'))
  if (grade == null || isNaN(grade) || grade < 0 || grade > 20) throw E.grade()
  if (!isEnrolledIn(e.ucId, sid)) throw E.invalid('O aluno não está inscrito nesta UC.')
  person(sid)
  const comments = (ctx.form?.get('comments') as string | null) ?? null
  let c = db.corrections.find((x) => x.studentId === sid && x.evaluationId === e.id)
  const t = now()
  if (!c) { c = { id: nextId(), studentId: sid, ucId: e.ucId, evaluationId: e.id, grade, comments, pdfKey: null, pdfName: null, correctedBy: g.me.id, createdAt: t, updatedAt: t }; db.corrections.push(c) }
  Object.assign(c, { grade, comments, correctedBy: g.me.id, updatedAt: t })
  const pdf = ctx.form?.get('correctedPdf')
  if (pdf instanceof Blob && pdf.size > 0) { const f = storeFile(pdf); c.pdfKey = f.key; c.pdfName = f.name }
  const original = db.grades.filter((x) => x.evaluationId === e.id && x.studentId === sid && x.gradeType === 'ORIGINAL').sort((a, b) => b.createdAt.localeCompare(a.createdAt))[0]
  if (original) Object.assign(original, { grade, comments })
  else db.grades.push({ id: nextId(), evaluationId: e.id, studentId: sid, grade, gradeType: 'ORIGINAL', createdAt: t, comments, revisionId: null })
  N.grade(e.ucId, e.id, e.title, sid)
  return correctionDto(c)
})
const getCorrection = (ctx: Ctx) => correctionDto(findCorrection(ctx, id(ctx, 'studentId'), id(ctx, 'evaluationId')))
route('GET', '/evaluations/{evaluationId}/students/{studentId}/correction', getCorrection)
route('GET', '/students/{studentId}/evaluations/{evaluationId}/correction', getCorrection)
route('GET', '/students/{studentId}/evaluations/{evaluationId}/correction/download', (ctx) => {
  const c = findCorrection(ctx, id(ctx, 'studentId'), id(ctx, 'evaluationId'))
  return readFile(c.pdfKey, c.pdfName ?? 'correcao.pdf')
})
route('GET', '/evaluations/{evaluationId}/corrections', (ctx) => {
  const e = evaluation(id(ctx, 'evaluationId')); guard(ctx).requireStaffOrAdmin(e.ucId)
  return db.corrections.filter((c) => c.evaluationId === e.id).map(correctionDto)
})
route('GET', '/evaluations/{evaluationId}/corrections/count', (ctx) => {
  const e = evaluation(id(ctx, 'evaluationId')); guard(ctx).requireStaffOrAdmin(e.ucId)
  return db.corrections.filter((c) => c.evaluationId === e.id).length
})

// --- revisions ------------------------------------------------------------
function revision(rid: number) {
  const r = db.revisions.find((x) => x.id === rid)
  if (!r) throw E.noRev(rid)
  return r
}
route('POST', '/revision-requests', (ctx) => {
  const g = guard(ctx), e = evaluation(Number(ctx.body?.evaluationId))
  if (g.me.type !== 'STUDENT' || !g.isEnrolled(e.ucId)) throw E.denied()
  const reason = ctx.body?.reason
  if (!clean(reason)) throw E.invalid('Indique o motivo do pedido de revisão.')
  if (reason.length > 1000) throw E.invalid('O motivo não pode exceder 1000 caracteres.')
  if (db.revisions.some((r) => r.evaluationId === e.id && r.studentId === g.me.id && (r.status === 'PENDING' || r.status === 'APPROVED_BY_ASSISTANT')))
    throw E.conflict('Já existe um pedido de revisão ativo para esta avaliação.')
  const current = gradeFor(e, g.me.id).finalGrade
  if (current == null) throw E.invalid('Ainda não existe nota para esta avaliação.')
  const r: Revision = { id: nextId(), evaluationId: e.id, studentId: g.me.id, reason: reason.trim(), status: 'PENDING', originalGrade: current, revisedGrade: null, createdAt: now(), approvedAt: null, completedAt: null, approvedBy: null, revisedBy: null, assistantComments: null, teacherComments: null }
  db.revisions.push(r)
  N.revisionRequested(e.ucId, e.id, e.title)
  return revisionDto(r)
})
route('GET', '/students/{studentId}/revision-requests', (ctx) => {
  const sid = id(ctx, 'studentId'); guard(ctx).requireSelfOrAdmin(sid)
  return db.revisions.filter((r) => r.studentId === sid).sort((a, b) => b.createdAt.localeCompare(a.createdAt)).map(revisionDto)
})
const revisionsOfUc = (ucId: number) => db.revisions.filter((r) => evaluation(r.evaluationId).ucId === ucId)
route('GET', '/ucs/{ucId}/revision-requests', (ctx) => {
  const ucId = id(ctx, 'ucId'); guard(ctx).requireStaffOrAdmin(ucId)
  return revisionsOfUc(ucId).sort((a, b) => b.createdAt.localeCompare(a.createdAt)).map(revisionDto)
})
for (const [suffix, status] of [['pending', 'PENDING'], ['approved', 'APPROVED_BY_ASSISTANT']] as const) {
  route('GET', `/ucs/{ucId}/revision-requests/${suffix}`, (ctx) => {
    const ucId = id(ctx, 'ucId'); guard(ctx).requireStaffOrAdmin(ucId)
    return revisionsOfUc(ucId).filter((r) => r.status === status).sort((a, b) => a.createdAt.localeCompare(b.createdAt)).map(revisionDto)
  })
}
route('POST', '/revision-requests/{id}/approve', (ctx) => {
  const g = guard(ctx), r = revision(id(ctx, 'id')), e = evaluation(r.evaluationId)
  g.requireStaff(e.ucId)
  if (r.status !== 'PENDING') throw E.conflict('Este pedido já foi analisado.')
  const approved = !!ctx.body?.approved
  Object.assign(r, { approvedBy: g.me.id, assistantComments: ctx.body?.comments ?? null, approvedAt: now(), status: approved ? 'APPROVED_BY_ASSISTANT' : 'REJECTED' })
  if (!approved) N.revisionResult(e.ucId, e.id, e.title, r.studentId, false)
  return revisionDto(r)
})
route('POST', '/revision-requests/{id}/complete', (ctx) => {
  const g = guard(ctx), r = revision(id(ctx, 'id')), e = evaluation(r.evaluationId)
  g.requireRegente(e.ucId)
  if (r.status !== 'APPROVED_BY_ASSISTANT') throw E.conflict('Só é possível atribuir nota a pedidos aprovados.')
  const grade = num(ctx.body?.newGrade)
  if (grade == null || grade < 0 || grade > 20) throw E.grade()
  const t = now()
  Object.assign(r, { status: 'COMPLETED', revisedBy: g.me.id, revisedGrade: grade, teacherComments: ctx.body?.comments ?? null, completedAt: t })
  db.grades.push({ id: nextId(), evaluationId: e.id, studentId: r.studentId, grade, gradeType: 'REVISION', createdAt: t, comments: ctx.body?.comments ?? null, revisionId: r.id })
  N.revisionResult(e.ucId, e.id, e.title, r.studentId, true)
  return revisionDto(r)
})

// --- notifications --------------------------------------------------------
route('GET', '/notifications/user/{userId}', (ctx) => {
  const uid = id(ctx, 'userId'); guard(ctx).requireSelf(uid)
  return notificationsFor(person(uid)).map((n) => ({
    id: n.id, message: n.message, ucId: n.ucId, ucName: db.ucs.find((u) => u.id === n.ucId)?.name ?? '—',
    createdAt: n.createdAt, isRead: isRead(n.id, uid), evaluationId: n.evaluationId, notificationType: n.notificationType
  }))
})
route('GET', '/notifications/user/{userId}/unread-count', (ctx) => {
  const uid = id(ctx, 'userId'); guard(ctx).requireSelf(uid)
  return notificationsFor(person(uid)).filter((n) => !isRead(n.id, uid)).length
})
route('PUT', '/notifications/{notificationId}/read', (ctx) => {
  const me = meOf(ctx), nid = id(ctx, 'notificationId')
  if (!notificationsFor(me).some((n) => n.id === nid)) throw E.noNotif(nid)
  if (!isRead(nid, me.id)) db.reads.push(`${nid}:${me.id}`)
})
route('PUT', '/notifications/user/{userId}/read-all', (ctx) => {
  const uid = id(ctx, 'userId'); guard(ctx).requireSelf(uid)
  notificationsFor(person(uid)).forEach((n) => { if (!isRead(n.id, uid)) db.reads.push(`${n.id}:${uid}`) })
})

// --- resources ------------------------------------------------------------
function resource(rid: number) {
  const r = db.resources.find((x) => x.id === rid)
  if (!r) throw E.noRes(rid)
  return r
}
route('GET', '/ucs/{ucId}/resources', (ctx) => {
  const ucId = id(ctx, 'ucId'); guard(ctx).requireMember(ucId)
  return db.resources.filter((r) => r.ucId === ucId).sort((a, b) => b.createdAt.localeCompare(a.createdAt)).map(resourceDto)
})
route('POST', '/ucs/{ucId}/resources', (ctx) => {
  const g = guard(ctx), ucId = id(ctx, 'ucId'); g.requireStaff(ucId)
  const title = ctx.form?.get('title')
  if (typeof title !== 'string' || !title.trim()) throw E.invalid('Indique um título.')
  if (title.length > 200) throw E.invalid('Título demasiado longo.')
  const f = storeFile(ctx.form?.get('file'))
  const r: Res = { id: nextId(), title: title.trim(), ucId, fileName: f.name, fileKey: f.key, fileSize: f.size, uploadedBy: g.me.id, createdAt: now() }
  db.resources.push(r)
  return resourceDto(r)
})
route('GET', '/resources/{id}/download', (ctx) => { const r = resource(id(ctx, 'id')); guard(ctx).requireMember(r.ucId); return readFile(r.fileKey, r.fileName || r.title) })
route('PUT', '/resources/{id}', (ctx) => {
  const r = resource(id(ctx, 'id')); guard(ctx).requireStaff(r.ucId)
  if (!clean(ctx.body?.title)) throw E.invalid('Indique um título.')
  r.title = ctx.body.title.trim()
  return resourceDto(r)
})
route('DELETE', '/resources/{id}', (ctx) => {
  const r = resource(id(ctx, 'id')); guard(ctx).requireStaff(r.ucId)
  files.delete(r.fileKey)
  db.resources = db.resources.filter((x) => x.id !== r.id)
})

// --- statistics -----------------------------------------------------------
route('GET', '/ucs/{ucId}/statistics', (ctx) => {
  const ucId = id(ctx, 'ucId'); guard(ctx).requireStaffOrAdmin(ucId)
  const u = uc(ucId)
  const evals = db.evaluations.filter((e) => e.ucId === ucId).sort(byDate)
  const students = enrolledIds(ucId)
  const bucket = (g: number) => (g < 5 ? '0-4' : g < 10 ? '5-9' : g < 15 ? '10-14' : '15-20')
  const gradeDistributions: unknown[] = [], evaluationAverages: unknown[] = [], submissionsByType: Record<string, number> = {}
  let totalSubmissions = 0
  for (const e of evals) {
    const ranges: Record<string, number> = { '0-4': 0, '5-9': 0, '10-14': 0, '15-20': 0 }
    const grades = students.map((sid) => gradeFor(e, sid).finalGrade).filter((g): g is number => g != null)
    grades.forEach((g) => ranges[bucket(g)]++)
    const subs = e.type === 'PROJETO' ? db.submissions.filter((s) => s.evaluationId === e.id).length : 0
    totalSubmissions += subs
    submissionsByType[e.type] = (submissionsByType[e.type] ?? 0) + subs
    const avg = grades.length ? grades.reduce((a, b) => a + b, 0) / grades.length : null
    gradeDistributions.push({ evaluationId: e.id, evaluationTitle: e.title, evaluationType: e.type, gradeRanges: ranges })
    evaluationAverages.push({ evaluationId: e.id, evaluationTitle: e.title, evaluationType: e.type, average: avg, totalSubmissions: subs, graded: grades.length, weight: e.weight })
  }
  const averages = students.map((sid) => ucAverage(sid, ucId)).filter((a): a is number => a != null)
  const approved = averages.filter((a) => a >= 9.5).length
  const revs = db.revisions.filter((r) => evals.some((e) => e.id === r.evaluationId))
  const rApproved = revs.filter((r) => r.status === 'COMPLETED' || r.status === 'APPROVED_BY_ASSISTANT').length
  const rPending = revs.filter((r) => r.status === 'PENDING').length
  const rRejected = revs.filter((r) => r.status === 'REJECTED').length
  return {
    ucId, ucName: u.name, totalStudents: students.length, totalEvaluations: evals.length, totalSubmissions,
    approvalRate: averages.length ? (approved * 100) / averages.length : null,
    averageGrade: averages.length ? averages.reduce((a, b) => a + b, 0) / averages.length : null,
    gradedStudents: averages.length, gradeDistributions, evaluationAverages,
    reviewStatistics: evals.length === 0 ? { totalReviews: 0, approvedReviews: 0, pendingReviews: 0, rejectedReviews: 0, approvalPercentage: null }
      : { totalReviews: revs.length, approvedReviews: rApproved, pendingReviews: rPending, rejectedReviews: rRejected, approvalPercentage: rApproved + rRejected === 0 ? null : (rApproved * 100) / (rApproved + rRejected) },
    submissionsByType
  }
})

// ---------------------------------------------------------------------------
// Adapter axios
// ---------------------------------------------------------------------------
function parseBody(data: unknown): { body: any; form: FormData | null } {
  if (data instanceof FormData) return { body: null, form: data }
  if (typeof data === 'string') { try { return { body: JSON.parse(data), form: null } } catch { return { body: data, form: null } } }
  return { body: data ?? null, form: null }
}
function currentUser(config: InternalAxiosRequestConfig): Person | null {
  const auth = String(config.headers?.Authorization ?? config.headers?.get?.('Authorization') ?? '')
  const m = auth.match(/^Bearer demo\.(\d+)$/)
  return m ? db.people.find((p) => p.id === Number(m[1])) ?? null : null
}

export const demoAdapter: AxiosAdapter = async (config) => {
  const method = (config.method ?? 'get').toUpperCase()
  const url = new URL(config.url ?? '/', 'http://demo.local')
  const params = new URLSearchParams(url.search)
  Object.entries(config.params ?? {}).forEach(([k, v]) => { if (v != null) params.set(k, String(v)) })
  const path = url.pathname
  const { body, form } = parseBody(config.data)
  const headers = new AxiosHeaders()

  await new Promise((r) => setTimeout(r, 120 + Math.random() * 180)) // latência de rede aparente

  const respond = (status: number, data: unknown) => {
    const response = { data, status, statusText: String(status), headers, config, request: {} }
    if (status >= 200 && status < 300) return response
    throw new AxiosError(`Request failed with status code ${status}`,
      status >= 500 ? AxiosError.ERR_BAD_RESPONSE : AxiosError.ERR_BAD_REQUEST, config, {}, response)
  }

  let matched = false
  for (const r of routes) {
    if (r.method !== method) continue
    const m = path.match(r.re)
    if (!m) continue
    matched = true
    const ctx: Ctx = { me: currentUser(config), params: Object.fromEntries(r.keys.map((k, i) => [k, decodeURIComponent(m[i + 1])])), query: params, body, form }
    try {
      if (!r.public && !ctx.me) throw E.unauthenticated()
      const result = r.handler(ctx)
      if (method !== 'GET') save()
      if (result instanceof Blob && config.responseType !== 'blob') return respond(200, await result.text())
      return respond(200, result === undefined ? '' : result)
    } catch (e) {
      if (e instanceof ApiError) return respond(e.status, { message: e.message, code: e.code })
      if (e instanceof AxiosError) throw e
      console.error('[demo]', e)
      return respond(500, { message: 'Ocorreu um erro inesperado. Tente novamente.', code: 500 })
    }
  }
  if (!matched) {
    const pathExists = routes.some((r) => r.re.test(path))
    return pathExists ? respond(405, { message: 'Método não suportado.', code: 405 }) : respond(404, { message: E.notFound().message, code: 404 })
  }
  return respond(404, { message: E.notFound().message, code: 404 })
}

export const isDemo = import.meta.env.VITE_DEMO === 'true'
