export default interface SubmissionDto {
  id?: number
  fileName: string
  filePath: string
  status: 'SUBMITTED' | 'LATE' | 'GRADED'
  submissionDate?: string
  submissionDateTime?: string
  grade?: number
  teacherComments?: string
  comments?: string
  evaluationId: number
  studentId?: number
  groupId?: number
}
