package io.github.joaorelvas.dms.evaluation;

import java.util.List;

import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import io.github.joaorelvas.dms.evaluation.domain.Evaluation;
import io.github.joaorelvas.dms.evaluation.domain.EvaluationGroup;
import io.github.joaorelvas.dms.evaluation.dto.EvaluationDto;
import io.github.joaorelvas.dms.evaluation.dto.GroupDto;
import io.github.joaorelvas.dms.evaluation.service.EvaluationGroupService;
import io.github.joaorelvas.dms.evaluation.service.EvaluationService;
import io.github.joaorelvas.dms.evaluation.service.EvaluationService.EvaluationStats;
import io.github.joaorelvas.dms.security.AccessGuard;
import io.github.joaorelvas.dms.uc.dto.UCDto;
import io.github.joaorelvas.dms.uc.service.UCService;

@RestController
public class EvaluationController {
    private final EvaluationService evaluationService;
    private final EvaluationGroupService groupService;
    private final UCService ucService;
    private final AccessGuard access;

    public EvaluationController(EvaluationService evaluationService, EvaluationGroupService groupService,
            UCService ucService, AccessGuard access) {
        this.evaluationService = evaluationService;
        this.groupService = groupService;
        this.ucService = ucService;
        this.access = access;
    }

    // ---- Avaliações ------------------------------------------------------

    @GetMapping("/ucs/{ucId}/evaluations")
    public List<EvaluationDto> getEvaluationsByUC(@PathVariable Long ucId) {
        access.requireMember(ucId);
        return evaluationService.getByUC(ucId);
    }

    /** Avaliações de todas as UCs do utilizador (calendário). */
    @GetMapping("/evaluations")
    public List<EvaluationDto> getMyEvaluations() {
        List<Long> ucIds = ucService.getMyUCs().stream().map(UCDto::id).toList();
        return evaluationService.getByUCs(ucIds);
    }

    @GetMapping("/ucs/{ucId}/evaluations/{id}")
    public EvaluationDto getEvaluation(@PathVariable Long ucId, @PathVariable Long id) {
        access.requireMember(ucId);
        EvaluationDto dto = evaluationService.getEvaluation(id);
        if (!dto.ucId().equals(ucId)) access.requireAdmin();
        return dto;
    }

    @PostMapping("/ucs/{ucId}/evaluations")
    public EvaluationDto createEvaluation(@PathVariable Long ucId, @Valid @RequestBody EvaluationDto dto) {
        access.requireRegente(ucId);
        return evaluationService.createEvaluation(ucId, dto);
    }

    @PutMapping("/ucs/{ucId}/evaluations/{id}")
    public EvaluationDto updateEvaluation(@PathVariable Long ucId, @PathVariable Long id,
            @Valid @RequestBody EvaluationDto dto) {
        access.requireRegente(ucId);
        return evaluationService.updateEvaluation(ucId, id, dto);
    }

    @DeleteMapping("/ucs/{ucId}/evaluations/{id}")
    public void deleteEvaluation(@PathVariable Long ucId, @PathVariable Long id) {
        access.requireRegente(ucId);
        evaluationService.deleteEvaluation(ucId, id);
    }

    @GetMapping("/evaluations/{evaluationId}/stats")
    public EvaluationStats getEvaluationStats(@PathVariable Long evaluationId) {
        Evaluation e = evaluationService.fetchEvaluationOrThrow(evaluationId);
        access.requireStaffOrAdmin(e.getUc().getId());
        return evaluationService.getEvaluationStats(evaluationId);
    }

    // ---- Grupos ----------------------------------------------------------

    public record GroupRequest(String groupName, List<Long> membros, Long evaluationId) {}

    @GetMapping("/ucs/{ucId}/groups")
    public List<GroupDto> getGroupsByUC(@PathVariable Long ucId) {
        access.requireMember(ucId);
        return groupService.getGroupsByUC(ucId);
    }

    @PostMapping("/ucs/{ucId}/groups")
    public GroupDto createGroup(@PathVariable Long ucId, @RequestBody GroupRequest req) {
        access.requireRegente(ucId);
        if (req.evaluationId() == null) {
            throw new io.github.joaorelvas.dms.exceptions.AppException(
                io.github.joaorelvas.dms.exceptions.ErrorMessage.INVALID_REQUEST, "Escolha a avaliação do grupo.");
        }
        return groupService.createGroup(ucId, req.evaluationId(), req.groupName(), req.membros());
    }

    @PutMapping("/groups/{groupId}")
    public GroupDto updateGroup(@PathVariable Long groupId, @RequestBody GroupRequest req) {
        EvaluationGroup g = groupService.fetchGroupOrThrow(groupId);
        access.requireRegente(g.getEvaluation().getUc().getId());
        return groupService.updateGroup(groupId, req.evaluationId(), req.groupName(), req.membros());
    }

    @DeleteMapping("/groups/{groupId}")
    public void deleteGroup(@PathVariable Long groupId) {
        EvaluationGroup g = groupService.fetchGroupOrThrow(groupId);
        access.requireRegente(g.getEvaluation().getUc().getId());
        groupService.deleteGroup(groupId);
    }

    @GetMapping("/evaluations/{evaluationId}/groups")
    public List<GroupDto> getGroupsByEvaluation(@PathVariable Long evaluationId) {
        Evaluation e = evaluationService.fetchEvaluationOrThrow(evaluationId);
        access.requireMember(e.getUc().getId());
        return groupService.getGroupsByEvaluation(evaluationId);
    }

    @GetMapping("/students/{studentId}/groups")
    public List<GroupDto> getGroupsOfStudent(@PathVariable Long studentId) {
        access.requireStudentAccess(studentId);
        return groupService.getGroupsOfStudent(studentId);
    }
}
