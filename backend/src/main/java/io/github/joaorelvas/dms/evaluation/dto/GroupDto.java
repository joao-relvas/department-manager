package io.github.joaorelvas.dms.evaluation.dto;

import java.util.List;

public record GroupDto(
    Long id,
    String groupName,
    Long evaluationId,
    String evaluationTitle,
    Long ucId,
    Double grade,
    List<Member> members,
    /** IDs das pessoas — atalho para o frontend. */
    List<Long> membros
) {
    public record Member(Long id, String name, String username) {}
}
