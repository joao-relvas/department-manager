package io.github.joaorelvas.dms.revision.dto;

import java.time.LocalDateTime;

import io.github.joaorelvas.dms.revision.domain.RevisionRequest;
import io.github.joaorelvas.dms.revision.domain.RevisionRequest.RevisionStatus;

public record RevisionRequestDto(
    Long id,
    Long evaluationId,
    String evaluationTitle,
    String evaluationType,
    Long studentId,
    String studentName,
    String studentUsername,
    String reason,
    RevisionStatus status,
    Double originalGrade,
    Double revisedGrade,
    LocalDateTime createdAt,
    LocalDateTime approvedAt,
    LocalDateTime completedAt,
    Long approvedByAssistantId,
    String approvedByAssistantName,
    Long revisedByTeacherId,
    String revisedByTeacherName,
    String assistantComments,
    String teacherComments,
    Long ucId,
    String ucName
) {
    public RevisionRequestDto(RevisionRequest r) {
        this(
            r.getId(),
            r.getEvaluation().getId(),
            r.getEvaluation().getTitle(),
            r.getEvaluation().getType().name(),
            r.getStudent().getId(),
            r.getStudent().getName(),
            r.getStudent().getUsername(),
            r.getReason(),
            r.getStatus(),
            r.getOriginalGrade(),
            r.getRevisedGrade(),
            r.getCreatedAt(),
            r.getApprovedAt(),
            r.getCompletedAt(),
            r.getApprovedByAssistant() != null ? r.getApprovedByAssistant().getId() : null,
            r.getApprovedByAssistant() != null ? r.getApprovedByAssistant().getName() : null,
            r.getRevisedByTeacher() != null ? r.getRevisedByTeacher().getId() : null,
            r.getRevisedByTeacher() != null ? r.getRevisedByTeacher().getName() : null,
            r.getAssistantComments(),
            r.getTeacherComments(),
            r.getEvaluation().getUc().getId(),
            r.getEvaluation().getUc().getName()
        );
    }
}
