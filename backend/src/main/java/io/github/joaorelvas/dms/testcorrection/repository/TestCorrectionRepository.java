package io.github.joaorelvas.dms.testcorrection.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import io.github.joaorelvas.dms.testcorrection.domain.TestCorrection;

@Repository
public interface TestCorrectionRepository extends JpaRepository<TestCorrection, Long> {

    @Query("SELECT tc FROM TestCorrection tc WHERE tc.student.id = :studentId AND tc.evaluation.id = :evaluationId")
    Optional<TestCorrection> findByStudentIdAndEvaluationId(@Param("studentId") Long studentId,
            @Param("evaluationId") Long evaluationId);

    @Query("SELECT tc FROM TestCorrection tc WHERE tc.evaluation.id = :evaluationId")
    List<TestCorrection> findByEvaluationId(@Param("evaluationId") Long evaluationId);

    @Query("SELECT COUNT(tc) FROM TestCorrection tc WHERE tc.evaluation.id = :evaluationId")
    Long countByEvaluationId(@Param("evaluationId") Long evaluationId);

    boolean existsByStudent_Id(Long studentId);
}
