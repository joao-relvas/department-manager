package io.github.joaorelvas.dms.revision.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import io.github.joaorelvas.dms.revision.domain.RevisionRequest;
import io.github.joaorelvas.dms.revision.domain.RevisionRequest.RevisionStatus;

@Repository
public interface RevisionRequestRepository extends JpaRepository<RevisionRequest, Long> {

    List<RevisionRequest> findByStudent_IdOrderByCreatedAtDesc(Long studentId);

    List<RevisionRequest> findByEvaluation_Uc_IdAndStatusOrderByCreatedAtAsc(Long ucId, RevisionStatus status);

    List<RevisionRequest> findByEvaluation_Uc_IdOrderByCreatedAtDesc(Long ucId);

    List<RevisionRequest> findByEvaluation_Id(Long evaluationId);

    List<RevisionRequest> findByEvaluation_IdIn(Collection<Long> evaluationIds);

    boolean existsByEvaluation_IdAndStudent_IdAndStatusIn(Long evaluationId, Long studentId,
            Collection<RevisionStatus> statuses);

    boolean existsByStudent_Id(Long studentId);
}
