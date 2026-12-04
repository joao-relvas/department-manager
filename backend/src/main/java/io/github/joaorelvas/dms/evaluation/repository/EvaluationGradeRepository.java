package io.github.joaorelvas.dms.evaluation.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import io.github.joaorelvas.dms.evaluation.domain.EvaluationGrade;
import io.github.joaorelvas.dms.evaluation.domain.EvaluationGrade.GradeType;

@Repository
public interface EvaluationGradeRepository extends JpaRepository<EvaluationGrade, Long> {

    /** Notas de um tipo (mais recentes primeiro). */
    List<EvaluationGrade> findByEvaluation_IdAndStudentIdAndGradeTypeOrderByCreatedAtDesc(
            Long evaluationId, Long studentId, GradeType type);

    List<EvaluationGrade> findByEvaluation_Id(Long evaluationId);

    List<EvaluationGrade> findByStudentId(Long studentId);

    List<EvaluationGrade> findByRevisionRequest_Id(Long revisionRequestId);
}
