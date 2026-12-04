export interface UCStatistics {
  ucId: number
  ucName: string
  totalStudents: number
  totalEvaluations: number
  totalSubmissions: number
  approvalRate: number
  gradeDistributions: EvaluationGradeDistribution[]
  evaluationAverages: EvaluationAverage[]
  reviewStatistics: ReviewStatistics
  submissionsByType: Record<string, number>
}

export interface EvaluationGradeDistribution {
  evaluationId: number
  evaluationTitle: string
  evaluationType: string
  gradeRanges: Record<string, number>
}

export interface EvaluationAverage {
  evaluationId: number
  evaluationTitle: string
  evaluationType: string
  average: number | null
  totalSubmissions: number
}

export interface ReviewStatistics {
  totalReviews: number
  approvedReviews: number
  pendingReviews: number
  rejectedReviews: number
  approvalPercentage: number
}
