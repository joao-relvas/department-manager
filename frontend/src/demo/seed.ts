/**
 * Dados iniciais da demonstração estática. Espelham backend/populate.sql e
 * acrescentam algum histórico (notas, entregas, grupos, revisões, recursos,
 * notificações) para que cada perfil tenha algo para explorar.
 * As datas são relativas ao momento em que a demo é aberta.
 */
export type PersonType = 'ADMINISTRATOR' | 'MAIN_TEACHER' | 'TEACHING_ASSISTANT' | 'STUDENT'

export interface Person { id: number; name: string; username: string; type: PersonType; email: string | null; curso: number | null; password: string }
export interface Course { id: number; code: string; name: string; duration: number }
export interface UC { id: number; code: string; name: string; semester: number; ects: number; regente: number | null; assistants: number[]; courses: number[] }
export interface Enrollment { id: number; personId: number; ucId: number; grade: number | null; status: 'INSCRITO' | 'APROVADO' | 'REPROVADO' }
export interface Evaluation { id: number; ucId: number; title: string; type: 'PROJETO' | 'TESTE'; dateTime: string; weight: number; notes: string | null }
export interface Grade { id: number; evaluationId: number; studentId: number; grade: number; gradeType: 'ORIGINAL' | 'REVISION'; createdAt: string; comments: string | null; revisionId: number | null }
export interface Group { id: number; evaluationId: number; groupName: string; grade: number | null; members: number[] }
export interface Submission { id: number; fileName: string; fileKey: string; fileSize: number; submissionDateTime: string; evaluationId: number; studentId: number; groupId: number | null; status: string; grade: number | null; comments: string | null; gradedBy: number | null; gradedAt: string | null }
export interface Correction { id: number; studentId: number; ucId: number; evaluationId: number; grade: number; comments: string | null; pdfKey: string | null; pdfName: string | null; correctedBy: number | null; createdAt: string; updatedAt: string }
export interface Revision { id: number; evaluationId: number; studentId: number; reason: string; status: 'PENDING' | 'APPROVED_BY_ASSISTANT' | 'REJECTED' | 'COMPLETED'; originalGrade: number | null; revisedGrade: number | null; createdAt: string; approvedAt: string | null; completedAt: string | null; approvedBy: number | null; revisedBy: number | null; assistantComments: string | null; teacherComments: string | null }
export interface Resource { id: number; title: string; ucId: number; fileName: string; fileKey: string; fileSize: number; uploadedBy: number | null; createdAt: string }
export interface Notification { id: number; message: string; ucId: number; destineType: string; createdAt: string; recipientId: number | null; evaluationId: number | null; notificationType: string }

export interface DB {
  seq: number
  people: Person[]
  courses: Course[]
  ucs: UC[]
  enrollments: Enrollment[]
  evaluations: Evaluation[]
  grades: Grade[]
  groups: Group[]
  submissions: Submission[]
  corrections: Correction[]
  revisions: Revision[]
  resources: Resource[]
  notifications: Notification[]
  reads: string[] // "notificationId:personId"
}

const DAY = 86_400_000
/** Meia-noite UTC de hoje + dias/horas/minutos. */
function at(days: number, hours = 0, minutes = 0): string {
  const d = new Date()
  d.setUTCHours(0, 0, 0, 0)
  return new Date(d.getTime() + days * DAY + hours * 3_600_000 + minutes * 60_000).toISOString()
}

const PW = 'password123'

export function seed(): DB {
  const people: Person[] = [
    { id: 1, name: 'Administrador', username: 'admin', type: 'ADMINISTRATOR', email: null, curso: null, password: 'admin' },
    { id: 1001, name: 'Prof. Helena Almeida', username: 'u200001', type: 'MAIN_TEACHER', email: 'helena.almeida@example.com', curso: null, password: PW },
    { id: 1002, name: 'Prof. Ricardo Nunes', username: 'u200002', type: 'MAIN_TEACHER', email: 'ricardo.nunes@example.com', curso: null, password: PW },
    { id: 1011, name: 'Inês Carvalho', username: 'u300001', type: 'TEACHING_ASSISTANT', email: 'ines.carvalho@example.com', curso: null, password: PW },
    { id: 1012, name: 'Tiago Rocha', username: 'u300002', type: 'TEACHING_ASSISTANT', email: 'tiago.rocha@example.com', curso: null, password: PW },
    { id: 1101, name: 'João Silva', username: 'u100001', type: 'STUDENT', email: 'joao.silva@example.com', curso: 1, password: PW },
    { id: 1102, name: 'Maria Costa', username: 'u100002', type: 'STUDENT', email: 'maria.costa@example.com', curso: 1, password: PW },
    { id: 1103, name: 'Pedro Santos', username: 'u100003', type: 'STUDENT', email: 'pedro.santos@example.com', curso: 1, password: PW },
    { id: 1104, name: 'Beatriz Ferreira', username: 'u100004', type: 'STUDENT', email: 'beatriz.ferreira@example.com', curso: 1, password: PW },
    { id: 1105, name: 'Miguel Oliveira', username: 'u100005', type: 'STUDENT', email: 'miguel.oliveira@example.com', curso: 2, password: PW },
    { id: 1106, name: 'Sofia Martins', username: 'u100006', type: 'STUDENT', email: 'sofia.martins@example.com', curso: 3, password: PW }
  ]
  const courses: Course[] = [
    { id: 1, name: 'Engenharia Informática', duration: 3, code: 'LEI' },
    { id: 2, name: 'Engenharia Biomédica', duration: 3, code: 'LEB' },
    { id: 3, name: 'Engenharia Eletrotécnica', duration: 3, code: 'LEE' }
  ]
  const ucs: UC[] = [
    { id: 1, name: 'Algoritmos e Estruturas de Dados', semester: 1, ects: 6, code: 'AED', regente: 1001, assistants: [1011], courses: [1] },
    { id: 2, name: 'Matemática Discreta', semester: 1, ects: 6, code: 'MD', regente: 1001, assistants: [1011], courses: [1] },
    { id: 3, name: 'Sistemas Digitais', semester: 2, ects: 6, code: 'SD', regente: 1002, assistants: [1012], courses: [1] },
    { id: 4, name: 'Biomateriais', semester: 2, ects: 6, code: 'BIO', regente: 1002, assistants: [], courses: [2] },
    { id: 5, name: 'Circuitos Elétricos', semester: 1, ects: 6, code: 'CE', regente: 1002, assistants: [1012], courses: [3] }
  ]
  const enr = (id: number, personId: number, ucId: number): Enrollment => ({ id, personId, ucId, grade: null, status: 'INSCRITO' })
  const enrollments = [
    enr(1001, 1101, 1), enr(1002, 1101, 2), enr(1003, 1101, 3),
    enr(1004, 1102, 1), enr(1005, 1102, 2),
    enr(1006, 1103, 1), enr(1007, 1103, 3),
    enr(1008, 1104, 1), enr(1009, 1104, 2),
    enr(1010, 1105, 4),
    enr(1011, 1106, 5)
  ]
  const evaluations: Evaluation[] = [
    { id: 1001, ucId: 1, title: 'Projeto — Grafos', type: 'PROJETO', dateTime: at(10, 23, 59), weight: 40, notes: 'Entrega em grupo, relatório em PDF + código (zip).' },
    { id: 1002, ucId: 1, title: 'Teste 1', type: 'TESTE', dateTime: at(17, 9), weight: 30, notes: 'Sala GA1. Duração 1h30.' },
    { id: 1003, ucId: 1, title: 'Teste 2', type: 'TESTE', dateTime: at(45, 9), weight: 30, notes: null },
    { id: 1004, ucId: 2, title: 'Mini-teste', type: 'TESTE', dateTime: at(-5, 14), weight: 20, notes: null },
    { id: 1005, ucId: 2, title: 'Exame', type: 'TESTE', dateTime: at(30, 10), weight: 80, notes: null },
    { id: 1006, ucId: 3, title: 'Laboratório 1', type: 'PROJETO', dateTime: at(7, 23, 59), weight: 50, notes: 'Relatório individual.' },
    { id: 1007, ucId: 3, title: 'Laboratório 0 — Introdução', type: 'PROJETO', dateTime: at(-12, 23, 59), weight: 10, notes: 'Familiarização com o simulador.' }
  ]

  // --- histórico extra só da demo ---
  const corr = (id: number, studentId: number, grade: number, comments: string | null): Correction => ({
    id, studentId, ucId: 2, evaluationId: 1004, grade, comments, pdfKey: null, pdfName: null, correctedBy: 1011,
    createdAt: at(-3, 10), updatedAt: at(-3, 10)
  })
  const corrections = [
    corr(2001, 1101, 14.5, 'Bom raciocínio na pergunta 2; falta justificar a 3b.'),
    corr(2002, 1102, 17, 'Muito bem.'),
    corr(2003, 1104, 9, 'Rever indução matemática.')
  ]
  const grades: Grade[] = corrections.map((c, i) => ({
    id: 3001 + i, evaluationId: c.evaluationId, studentId: c.studentId, grade: c.grade, gradeType: 'ORIGINAL',
    createdAt: c.createdAt, comments: c.comments, revisionId: null
  }))

  const groups: Group[] = [
    { id: 4001, evaluationId: 1001, groupName: 'Grupo A', grade: null, members: [1101, 1102] },
    { id: 4002, evaluationId: 1001, groupName: 'Grupo B', grade: null, members: [1103, 1104] }
  ]

  const submissions: Submission[] = [
    { id: 5001, fileName: 'lab0-joao-silva.pdf', fileKey: 'seed:sub:5001', fileSize: 48_213, submissionDateTime: at(-13, 21, 14), evaluationId: 1007, studentId: 1101, groupId: null, status: 'GRADED', grade: 16, comments: 'Relatório claro e completo.', gradedBy: 1012, gradedAt: at(-8, 15) },
    { id: 5002, fileName: 'lab0-pedro-santos.pdf', fileKey: 'seed:sub:5002', fileSize: 39_870, submissionDateTime: at(-12, 22, 40), evaluationId: 1007, studentId: 1103, groupId: null, status: 'SUBMITTED', grade: null, comments: null, gradedBy: null, gradedAt: null },
    { id: 5003, fileName: 'grafos-grupo-a-rascunho.zip', fileKey: 'seed:sub:5003', fileSize: 121_554, submissionDateTime: at(-1, 18, 5), evaluationId: 1001, studentId: 1102, groupId: 4001, status: 'SUBMITTED', grade: null, comments: null, gradedBy: null, gradedAt: null }
  ]

  const revisions: Revision[] = [
    { id: 6001, evaluationId: 1004, studentId: 1104, reason: 'Na pergunta 4 a resposta está correta mas não foi cotada.', status: 'PENDING', originalGrade: 9, revisedGrade: null, createdAt: at(-2, 11), approvedAt: null, completedAt: null, approvedBy: null, revisedBy: null, assistantComments: null, teacherComments: null }
  ]

  const resources: Resource[] = [
    { id: 7001, title: 'Slides — Aula 1: Complexidade', ucId: 1, fileName: 'aed-aula-01.pdf', fileKey: 'seed:res:7001', fileSize: 1_204_331, uploadedBy: 1001, createdAt: at(-20, 9) },
    { id: 7002, title: 'Enunciado do projeto', ucId: 1, fileName: 'aed-projeto-grafos.pdf', fileKey: 'seed:res:7002', fileSize: 254_118, uploadedBy: 1001, createdAt: at(-15, 9) },
    { id: 7003, title: 'Ficha de exercícios 1', ucId: 2, fileName: 'md-ficha-01.pdf', fileKey: 'seed:res:7003', fileSize: 98_442, uploadedBy: 1011, createdAt: at(-18, 9) },
    { id: 7004, title: 'Guia do laboratório', ucId: 3, fileName: 'sd-guia-lab.pdf', fileKey: 'seed:res:7004', fileSize: 412_903, uploadedBy: 1002, createdAt: at(-16, 9) }
  ]

  let nid = 8000
  const note = (message: string, ucId: number, destineType: string, notificationType: string, evaluationId: number | null, createdAt: string, recipientId: number | null = null): Notification =>
    ({ id: ++nid, message, ucId, destineType, createdAt, recipientId, evaluationId, notificationType })
  const notifications: Notification[] = [
    note('Novo projeto disponível: Laboratório 0 — Introdução', 3, 'STUDENT', 'NEW_PROJECT', 1007, at(-25, 9)),
    note('Novo projeto disponível: Projeto — Grafos', 1, 'STUDENT', 'NEW_PROJECT', 1001, at(-15, 9)),
    note('Novo teste agendado: Teste 1', 1, 'STUDENT', 'NEW_TEST', 1002, at(-14, 9)),
    note('Novo teste agendado: Mini-teste', 2, 'STUDENT', 'NEW_TEST', 1004, at(-14, 10)),
    note('Nova entrega para avaliar: Laboratório 0 — Introdução', 3, 'MAIN_TEACHER', 'PROJECT_SUBMITTED', 1007, at(-12, 22, 40)),
    note('Nova entrega para avaliar: Laboratório 0 — Introdução', 3, 'TEACHING_ASSISTANT', 'PROJECT_SUBMITTED', 1007, at(-12, 22, 40)),
    note('Nova nota disponível: Laboratório 0 — Introdução', 3, 'STUDENT', 'GRADE_AVAILABLE', 1007, at(-8, 15), 1101),
    ...corrections.map((c) => note('Nova nota disponível: Mini-teste', 2, 'STUDENT', 'GRADE_AVAILABLE', 1004, c.createdAt, c.studentId)),
    note('Novo pedido de revisão: Mini-teste', 2, 'TEACHING_ASSISTANT', 'REVISION_REQUESTED', 1004, at(-2, 11)),
    note('Novo pedido de revisão: Mini-teste', 2, 'MAIN_TEACHER', 'REVISION_REQUESTED', 1004, at(-2, 11)),
    note('Nova entrega para avaliar: Projeto — Grafos', 1, 'MAIN_TEACHER', 'PROJECT_SUBMITTED', 1001, at(-1, 18, 5)),
    note('Nova entrega para avaliar: Projeto — Grafos', 1, 'TEACHING_ASSISTANT', 'PROJECT_SUBMITTED', 1001, at(-1, 18, 5))
  ]

  return {
    seq: 10_000,
    people, courses, ucs, enrollments, evaluations, grades, groups, submissions, corrections, revisions, resources,
    notifications,
    reads: [`${notifications[0].id}:1101`]
  }
}
