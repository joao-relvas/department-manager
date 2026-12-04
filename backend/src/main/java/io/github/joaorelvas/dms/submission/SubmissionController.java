package io.github.joaorelvas.dms.submission;

import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import io.github.joaorelvas.dms.evaluation.domain.Evaluation;
import io.github.joaorelvas.dms.evaluation.domain.EvaluationGroup;
import io.github.joaorelvas.dms.evaluation.repository.EvaluationRepository;
import io.github.joaorelvas.dms.evaluation.service.EvaluationGroupService;
import io.github.joaorelvas.dms.evaluation.service.EvaluationService;
import io.github.joaorelvas.dms.exceptions.AppException;
import io.github.joaorelvas.dms.exceptions.ErrorMessage;
import io.github.joaorelvas.dms.security.AccessGuard;
import io.github.joaorelvas.dms.security.CurrentUser;
import io.github.joaorelvas.dms.storage.StorageService;
import io.github.joaorelvas.dms.submission.domain.Submission;
import io.github.joaorelvas.dms.submission.dto.SubmissionDto;
import io.github.joaorelvas.dms.submission.service.SubmissionService;
import io.github.joaorelvas.dms.uc.domain.UC;
import io.github.joaorelvas.dms.uc.repository.UCRepository;

@RestController
public class SubmissionController {
    private final SubmissionService submissionService;
    private final EvaluationService evaluationService;
    private final EvaluationGroupService groupService;
    private final EvaluationRepository evaluationRepository;
    private final UCRepository ucRepository;
    private final StorageService storage;
    private final AccessGuard access;
    private final CurrentUser me;

    public SubmissionController(SubmissionService submissionService, EvaluationService evaluationService,
            EvaluationGroupService groupService, EvaluationRepository evaluationRepository, UCRepository ucRepository,
            StorageService storage, AccessGuard access, CurrentUser me) {
        this.submissionService = submissionService;
        this.evaluationService = evaluationService;
        this.groupService = groupService;
        this.evaluationRepository = evaluationRepository;
        this.ucRepository = ucRepository;
        this.storage = storage;
        this.access = access;
        this.me = me;
    }

    public record GradeRequest(Double grade, String comments) {}

    /** Aluno entrega um ficheiro (multipart, campo "file"). */
    @PostMapping("/evaluations/{evaluationId}/submissions")
    public SubmissionDto create(@PathVariable Long evaluationId, @RequestParam("file") MultipartFile file) {
        Evaluation e = evaluationService.fetchEvaluationOrThrow(evaluationId);
        if (!me.isStudent() || !access.isEnrolled(e.getUc().getId())) {
            throw new AppException(ErrorMessage.ACCESS_DENIED);
        }
        return submissionService.create(e, me.id(), file);
    }

    @GetMapping("/evaluations/{evaluationId}/submissions")
    public List<SubmissionDto> byEvaluation(@PathVariable Long evaluationId) {
        Evaluation e = evaluationService.fetchEvaluationOrThrow(evaluationId);
        access.requireStaffOrAdmin(e.getUc().getId());
        return submissionService.byEvaluation(evaluationId);
    }

    /** Entregas do aluno (incluindo as dos seus grupos). */
    @GetMapping("/students/{studentId}/submissions")
    public List<SubmissionDto> byStudent(@PathVariable Long studentId) {
        access.requireStudentAccess(studentId);
        return submissionService.visibleToStudent(studentId);
    }

    @GetMapping("/groups/{groupId}/submissions")
    public List<SubmissionDto> byGroup(@PathVariable Long groupId) {
        EvaluationGroup g = groupService.fetchGroupOrThrow(groupId);
        if (!g.hasMember(me.id())) access.requireStaffOrAdmin(g.getEvaluation().getUc().getId());
        return submissionService.byGroup(groupId);
    }

    /** Entregas de todas as UCs que o docente leciona. */
    @GetMapping("/teachers/{teacherId}/submissions")
    public List<SubmissionDto> forTeacher(@PathVariable Long teacherId) {
        access.requireSelfOrAdmin(teacherId);
        List<Long> ucIds = java.util.stream.Stream.concat(
                ucRepository.findByProfRegente_Id(teacherId).stream(),
                ucRepository.findByProfAssist_Id(teacherId).stream())
            .map(UC::getId).distinct().toList();
        List<Long> evalIds = ucIds.isEmpty() ? List.of()
            : evaluationRepository.findByUcIdInOrderByDateTimeAsc(ucIds).stream().map(Evaluation::getId).toList();
        return submissionService.byEvaluations(evalIds);
    }

    private Submission authorizedRead(Long id) {
        Submission s = submissionService.fetchOrThrow(id);
        if (!submissionService.isOwner(s, me.id())) {
            access.requireStaffOrAdmin(submissionService.evaluationOf(s).getUc().getId());
        }
        return s;
    }

    @GetMapping("/submissions/{id}")
    public SubmissionDto get(@PathVariable Long id) {
        return submissionService.toDtos(List.of(authorizedRead(id))).get(0);
    }

    @GetMapping("/submissions/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable Long id) {
        Submission s = authorizedRead(id);
        return storage.download(s.getFilePath(), s.getFileName());
    }

    @PutMapping("/submissions/{id}/grade")
    public SubmissionDto grade(@PathVariable Long id, @RequestBody GradeRequest req) {
        Submission s = submissionService.fetchOrThrow(id);
        access.requireStaff(submissionService.evaluationOf(s).getUc().getId());
        return submissionService.grade(s, me.id(), req.grade(), req.comments());
    }

    @DeleteMapping("/submissions/{id}")
    public void delete(@PathVariable Long id) {
        Submission s = submissionService.fetchOrThrow(id);
        access.requireStaffOrAdmin(submissionService.evaluationOf(s).getUc().getId());
        submissionService.delete(s);
    }
}
