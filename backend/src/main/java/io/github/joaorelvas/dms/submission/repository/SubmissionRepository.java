package io.github.joaorelvas.dms.submission.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import io.github.joaorelvas.dms.submission.domain.Submission;

@Repository
public interface SubmissionRepository extends JpaRepository<Submission, Long> {

    List<Submission> findByEvaluationIdOrderBySubmissionDateTimeDesc(Long evaluationId);

    List<Submission> findByEvaluationIdInOrderBySubmissionDateTimeDesc(Collection<Long> evaluationIds);

    List<Submission> findByGroupIdOrderBySubmissionDateTimeDesc(Long groupId);

    List<Submission> findByStudentId(Long studentId);

    Integer countByEvaluationIdIn(Collection<Long> evaluationIds);

    /** Entregas que contam para um aluno: as suas e as dos seus grupos. */
    @Query("""
            SELECT s FROM Submission s
            WHERE s.studentId = :studentId
               OR s.groupId IN (SELECT m.group.id FROM EvaluationGroupMember m WHERE m.studentId = :studentId)
            ORDER BY s.submissionDateTime DESC
            """)
    List<Submission> findVisibleToStudent(@Param("studentId") Long studentId);

    @Query("""
            SELECT s FROM Submission s
            WHERE s.evaluationId = :evaluationId
              AND (s.studentId = :studentId
                   OR s.groupId IN (SELECT m.group.id FROM EvaluationGroupMember m WHERE m.studentId = :studentId))
            ORDER BY s.submissionDateTime DESC
            """)
    List<Submission> findForStudentInEvaluation(@Param("evaluationId") Long evaluationId,
            @Param("studentId") Long studentId);
}
