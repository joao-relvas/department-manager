package io.github.joaorelvas.dms.statistics.dto;

import java.util.List;
import java.util.Map;

public record UCStatisticsDto(
    Long ucId,
    String ucName,
    Integer totalStudents,
    Integer totalEvaluations,
    Integer totalSubmissions,
    /** % de alunos com média ponderada ≥ 9.5 (entre os que têm alguma nota). */
    Double approvalRate,
    /** Média da UC entre alunos com nota. */
    Double averageGrade,
    Integer gradedStudents,
    List<EvaluationGradeDistribution> gradeDistributions,
    List<EvaluationAverage> evaluationAverages,
    ReviewStatistics reviewStatistics,
    Map<String, Integer> submissionsByType
) {
    public record EvaluationGradeDistribution(
        Long evaluationId,
        String evaluationTitle,
        String evaluationType,
        /** Intervalos ordenados: "0-4", "5-9", "10-14", "15-20". */
        Map<String, Integer> gradeRanges
    ) {}

    public record EvaluationAverage(
        Long evaluationId,
        String evaluationTitle,
        String evaluationType,
        Double average,
        Integer totalSubmissions,
        Integer graded,
        Double weight
    ) {}

    public record ReviewStatistics(
        Integer totalReviews,
        Integer approvedReviews,
        Integer pendingReviews,
        Integer rejectedReviews,
        Double approvalPercentage
    ) {}
}
