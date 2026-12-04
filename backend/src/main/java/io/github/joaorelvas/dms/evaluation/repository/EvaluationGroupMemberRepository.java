package io.github.joaorelvas.dms.evaluation.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import io.github.joaorelvas.dms.evaluation.domain.EvaluationGroupMember;

@Repository
public interface EvaluationGroupMemberRepository extends JpaRepository<EvaluationGroupMember, Long> {
    List<EvaluationGroupMember> findByStudentId(Long studentId);
}
