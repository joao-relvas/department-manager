package io.github.joaorelvas.dms.revision;

import java.util.List;

import org.springframework.web.bind.annotation.*;

import io.github.joaorelvas.dms.evaluation.domain.Evaluation;
import io.github.joaorelvas.dms.evaluation.service.EvaluationService;
import io.github.joaorelvas.dms.exceptions.AppException;
import io.github.joaorelvas.dms.exceptions.ErrorMessage;
import io.github.joaorelvas.dms.revision.domain.RevisionRequest;
import io.github.joaorelvas.dms.revision.domain.RevisionRequest.RevisionStatus;
import io.github.joaorelvas.dms.revision.dto.RevisionRequestDto;
import io.github.joaorelvas.dms.revision.service.RevisionService;
import io.github.joaorelvas.dms.security.AccessGuard;
import io.github.joaorelvas.dms.security.CurrentUser;

@RestController
public class RevisionController {
    private final RevisionService revisionService;
    private final EvaluationService evaluationService;
    private final AccessGuard access;
    private final CurrentUser me;

    public RevisionController(RevisionService revisionService, EvaluationService evaluationService,
            AccessGuard access, CurrentUser me) {
        this.revisionService = revisionService;
        this.evaluationService = evaluationService;
        this.access = access;
        this.me = me;
    }

    public record CreateRevisionRequest(Long evaluationId, String reason) {}

    public record ReviewRequest(String comments, boolean approved) {}

    public record CompleteRequest(Double newGrade, String comments) {}

    /** Aluno pede revisão de uma nota sua. */
    @PostMapping("/revision-requests")
    public RevisionRequestDto create(@RequestBody CreateRevisionRequest req) {
        Evaluation e = evaluationService.fetchEvaluationOrThrow(req.evaluationId());
        if (!me.isStudent() || !access.isEnrolled(e.getUc().getId())) {
            throw new AppException(ErrorMessage.ACCESS_DENIED);
        }
        return revisionService.create(e, me.id(), req.reason());
    }

    @GetMapping("/students/{studentId}/revision-requests")
    public List<RevisionRequestDto> byStudent(@PathVariable Long studentId) {
        access.requireSelfOrAdmin(studentId);
        return revisionService.byStudent(studentId);
    }

    @GetMapping("/ucs/{ucId}/revision-requests")
    public List<RevisionRequestDto> byUc(@PathVariable Long ucId) {
        access.requireStaffOrAdmin(ucId);
        return revisionService.byUc(ucId);
    }

    @GetMapping("/ucs/{ucId}/revision-requests/pending")
    public List<RevisionRequestDto> pending(@PathVariable Long ucId) {
        access.requireStaffOrAdmin(ucId);
        return revisionService.byUcAndStatus(ucId, RevisionStatus.PENDING);
    }

    @GetMapping("/ucs/{ucId}/revision-requests/approved")
    public List<RevisionRequestDto> approved(@PathVariable Long ucId) {
        access.requireStaffOrAdmin(ucId);
        return revisionService.byUcAndStatus(ucId, RevisionStatus.APPROVED_BY_ASSISTANT);
    }

    /** Assistente (ou regente) aprova/rejeita. */
    @PostMapping("/revision-requests/{id}/approve")
    public RevisionRequestDto review(@PathVariable Long id, @RequestBody ReviewRequest req) {
        RevisionRequest r = revisionService.fetchOrThrow(id);
        access.requireStaff(r.getEvaluation().getUc().getId());
        return revisionService.review(r, me.id(), req.comments(), req.approved());
    }

    /** Regente atribui a nova nota. */
    @PostMapping("/revision-requests/{id}/complete")
    public RevisionRequestDto complete(@PathVariable Long id, @RequestBody CompleteRequest req) {
        RevisionRequest r = revisionService.fetchOrThrow(id);
        access.requireRegente(r.getEvaluation().getUc().getId());
        return revisionService.complete(r, me.id(), req.newGrade(), req.comments());
    }
}
