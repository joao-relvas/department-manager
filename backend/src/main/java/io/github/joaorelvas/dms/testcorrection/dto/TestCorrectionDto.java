package io.github.joaorelvas.dms.testcorrection.dto;

import java.time.LocalDateTime;

import io.github.joaorelvas.dms.testcorrection.domain.TestCorrection;

public record TestCorrectionDto(
    Long id,
    Long studentId,
    String studentName,
    Long ucId,
    String ucName,
    Long evaluationId,
    String evaluationTitle,
    Double grade,
    String comments,
    boolean hasPdf,
    String correctedPdfName,
    String correctedByName,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {
    public TestCorrectionDto(TestCorrection tc) {
        this(
            tc.getId(),
            tc.getStudent().getId(),
            tc.getStudent().getName(),
            tc.getUc().getId(),
            tc.getUc().getName(),
            tc.getEvaluation().getId(),
            tc.getEvaluation().getTitle(),
            tc.getGrade(),
            tc.getComments(),
            tc.getCorrectedPdfPath() != null,
            tc.getCorrectedPdfName(),
            tc.getCorrectedBy() != null ? tc.getCorrectedBy().getName() : null,
            tc.getCreatedAt(),
            tc.getUpdatedAt()
        );
    }
}
