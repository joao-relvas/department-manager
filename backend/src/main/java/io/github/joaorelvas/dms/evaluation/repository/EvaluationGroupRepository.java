package io.github.joaorelvas.dms.evaluation.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import io.github.joaorelvas.dms.evaluation.domain.EvaluationGroup;

@Repository
public interface EvaluationGroupRepository extends JpaRepository<EvaluationGroup, Long> {

    List<EvaluationGroup> findByEvaluation_Id(Long evaluationId);

    List<EvaluationGroup> findByEvaluation_Uc_Id(Long ucId);

    @Query("SELECT DISTINCT g FROM EvaluationGroup g JOIN g.members m WHERE m.studentId = :studentId")
    List<EvaluationGroup> findByMember(@Param("studentId") Long studentId);

    @Query("SELECT g FROM EvaluationGroup g JOIN g.members m WHERE g.evaluation.id = :evaluationId AND m.studentId = :studentId")
    List<EvaluationGroup> findByEvaluationAndMember(@Param("evaluationId") Long evaluationId,
            @Param("studentId") Long studentId);
}
