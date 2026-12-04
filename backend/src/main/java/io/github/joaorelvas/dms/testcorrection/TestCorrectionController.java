package io.github.joaorelvas.dms.testcorrection;

import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import io.github.joaorelvas.dms.evaluation.domain.Evaluation;
import io.github.joaorelvas.dms.evaluation.service.EvaluationService;
import io.github.joaorelvas.dms.exceptions.AppException;
import io.github.joaorelvas.dms.exceptions.ErrorMessage;
import io.github.joaorelvas.dms.security.AccessGuard;
import io.github.joaorelvas.dms.security.CurrentUser;
import io.github.joaorelvas.dms.storage.StorageService;
import io.github.joaorelvas.dms.testcorrection.domain.TestCorrection;
import io.github.joaorelvas.dms.testcorrection.dto.TestCorrectionDto;
import io.github.joaorelvas.dms.testcorrection.service.TestCorrectionService;

@RestController
public class TestCorrectionController {
    private final TestCorrectionService correctionService;
    private final EvaluationService evaluationService;
    private final StorageService storage;
    private final AccessGuard access;
    private final CurrentUser me;

    public TestCorrectionController(TestCorrectionService correctionService, EvaluationService evaluationService,
            StorageService storage, AccessGuard access, CurrentUser me) {
        this.correctionService = correctionService;
        this.evaluationService = evaluationService;
        this.storage = storage;
        this.access = access;
        this.me = me;
    }

    /** Docente (regente/assistente) submete a correção de um teste. */
    @PostMapping("/evaluations/{evaluationId}/students/{studentId}/correction")
    public TestCorrectionDto submit(
            @PathVariable Long evaluationId,
            @PathVariable Long studentId,
            @RequestParam Double grade,
            @RequestParam(required = false) String comments,
            @RequestParam(required = false) MultipartFile correctedPdf) {
        Evaluation e = evaluationService.fetchEvaluationOrThrow(evaluationId);
        access.requireStaff(e.getUc().getId());
        return correctionService.submit(e, studentId, me.id(), grade, comments, correctedPdf);
    }

    private TestCorrection findAuthorized(Long studentId, Long evaluationId) {
        Evaluation e = evaluationService.fetchEvaluationOrThrow(evaluationId);
        if (!access.isSelf(studentId)) access.requireStaffOrAdmin(e.getUc().getId());
        return correctionService.find(studentId, evaluationId)
            .orElseThrow(() -> new AppException(ErrorMessage.NO_SUCH_FILE));
    }

    @GetMapping({ "/evaluations/{evaluationId}/students/{studentId}/correction",
                  "/students/{studentId}/evaluations/{evaluationId}/correction" })
    public TestCorrectionDto get(@PathVariable Long evaluationId, @PathVariable Long studentId) {
        return new TestCorrectionDto(findAuthorized(studentId, evaluationId));
    }

    @GetMapping("/students/{studentId}/evaluations/{evaluationId}/correction/download")
    public ResponseEntity<Resource> download(@PathVariable Long studentId, @PathVariable Long evaluationId) {
        TestCorrection tc = findAuthorized(studentId, evaluationId);
        String name = tc.getCorrectedPdfName() != null ? tc.getCorrectedPdfName() : "correcao.pdf";
        return storage.download(tc.getCorrectedPdfPath(), name);
    }

    @GetMapping("/evaluations/{evaluationId}/corrections")
    public List<TestCorrectionDto> byEvaluation(@PathVariable Long evaluationId) {
        Evaluation e = evaluationService.fetchEvaluationOrThrow(evaluationId);
        access.requireStaffOrAdmin(e.getUc().getId());
        return correctionService.byEvaluation(evaluationId);
    }

    @GetMapping("/evaluations/{evaluationId}/corrections/count")
    public Long count(@PathVariable Long evaluationId) {
        Evaluation e = evaluationService.fetchEvaluationOrThrow(evaluationId);
        access.requireStaffOrAdmin(e.getUc().getId());
        return correctionService.count(evaluationId);
    }
}
