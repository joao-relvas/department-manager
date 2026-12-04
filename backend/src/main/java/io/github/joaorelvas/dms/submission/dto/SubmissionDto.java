package io.github.joaorelvas.dms.submission.dto;

import java.time.LocalDateTime;

import io.github.joaorelvas.dms.submission.domain.Submission;

/** O caminho interno do ficheiro nunca é exposto — o download faz-se por /submissions/{id}/download. */
public record SubmissionDto(
    Long id,
    String fileName,
    Long fileSize,
    LocalDateTime submissionDateTime,
    Long evaluationId,
    Long studentId,
    String studentName,
    Long groupId,
    String groupName,
    String status,
    Double grade,
    String comments
) {
    public static SubmissionDto of(Submission s, String studentName, String groupName) {
        return new SubmissionDto(s.getId(), s.getFileName(), s.getFileSize(), s.getSubmissionDateTime(),
            s.getEvaluationId(), s.getStudentId(), studentName, s.getGroupId(), groupName, s.getStatus(),
            s.getGrade(), s.getComments());
    }
}
