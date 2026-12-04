package io.github.joaorelvas.dms.evaluation.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import io.github.joaorelvas.dms.evaluation.domain.Evaluation;

@Repository
public interface EvaluationRepository extends JpaRepository<Evaluation, Long> {
    List<Evaluation> findByUcId(Long ucId);

    List<Evaluation> findByUcIdOrderByDateTimeAsc(Long ucId);

    List<Evaluation> findByUcIdInOrderByDateTimeAsc(Collection<Long> ucIds);
}
