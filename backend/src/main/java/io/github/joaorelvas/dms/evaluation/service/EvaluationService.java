package io.github.joaorelvas.dms.evaluation.service;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.joaorelvas.dms.evaluation.domain.Evaluation;
import io.github.joaorelvas.dms.evaluation.domain.Evaluation.EvaluationType;
import io.github.joaorelvas.dms.evaluation.dto.EvaluationDto;
import io.github.joaorelvas.dms.evaluation.repository.EvaluationGroupRepository;
import io.github.joaorelvas.dms.evaluation.repository.EvaluationRepository;
import io.github.joaorelvas.dms.exceptions.AppException;
import io.github.joaorelvas.dms.exceptions.ErrorMessage;
import io.github.joaorelvas.dms.notification.repository.NotificationRepository;
import io.github.joaorelvas.dms.notification.service.NotificationService;
import io.github.joaorelvas.dms.person.repository.PersonUCRepository;
import io.github.joaorelvas.dms.revision.repository.RevisionRequestRepository;
import io.github.joaorelvas.dms.storage.StorageService;
import io.github.joaorelvas.dms.submission.domain.Submission;
import io.github.joaorelvas.dms.submission.repository.SubmissionRepository;
import io.github.joaorelvas.dms.testcorrection.domain.TestCorrection;
import io.github.joaorelvas.dms.testcorrection.repository.TestCorrectionRepository;
import io.github.joaorelvas.dms.uc.domain.UC;
import io.github.joaorelvas.dms.uc.service.UCService;

@Service
@Transactional
public class EvaluationService {
    private final EvaluationRepository evaluationRepository;
    private final UCService ucService;
    private final TestCorrectionRepository testCorrectionRepository;
    private final SubmissionRepository submissionRepository;
    private final EvaluationGroupRepository groupRepository;
    private final RevisionRequestRepository revisionRepository;
    private final NotificationRepository notificationRepository;
    private final NotificationService notificationService;
    private final PersonUCRepository personUCRepository;
    private final GradeService gradeService;
    private final StorageService storage;

    public EvaluationService(EvaluationRepository evaluationRepository, UCService ucService,
            TestCorrectionRepository testCorrectionRepository, SubmissionRepository submissionRepository,
            EvaluationGroupRepository groupRepository, RevisionRequestRepository revisionRepository,
            NotificationRepository notificationRepository, NotificationService notificationService,
            PersonUCRepository personUCRepository, GradeService gradeService, StorageService storage) {
        this.evaluationRepository = evaluationRepository;
        this.ucService = ucService;
        this.testCorrectionRepository = testCorrectionRepository;
        this.submissionRepository = submissionRepository;
        this.groupRepository = groupRepository;
        this.revisionRepository = revisionRepository;
        this.notificationRepository = notificationRepository;
        this.notificationService = notificationService;
        this.personUCRepository = personUCRepository;
        this.gradeService = gradeService;
        this.storage = storage;
    }

    public Evaluation fetchEvaluationOrThrow(Long id) {
        return evaluationRepository.findById(id)
            .orElseThrow(() -> new AppException(ErrorMessage.NO_SUCH_EVALUATION, id));
    }

    @Transactional(readOnly = true)
    public List<EvaluationDto> getByUC(Long ucId) {
        return evaluationRepository.findByUcIdOrderByDateTimeAsc(ucId).stream().map(EvaluationDto::new).toList();
    }

    @Transactional(readOnly = true)
    public List<EvaluationDto> getByUCs(Collection<Long> ucIds) {
        if (ucIds.isEmpty()) return List.of();
        return evaluationRepository.findByUcIdInOrderByDateTimeAsc(ucIds).stream().map(EvaluationDto::new).toList();
    }

    @Transactional(readOnly = true)
    public EvaluationDto getEvaluation(Long id) {
        return new EvaluationDto(fetchEvaluationOrThrow(id));
    }

    private void validate(Long ucId, Long selfId, EvaluationDto dto) {
        List<Evaluation> others = evaluationRepository.findByUcId(ucId).stream()
            .filter(e -> !e.getId().equals(selfId)).toList();

        boolean sameDay = others.stream().anyMatch(e -> e.getDateTime() != null
            && e.getDateTime().toLocalDate().equals(dto.dateTime().toLocalDate()));
        if (sameDay) throw new AppException(ErrorMessage.EVALUATION_DATE_TAKEN);

        double total = others.stream().map(Evaluation::getWeight).filter(Objects::nonNull)
            .mapToDouble(Double::doubleValue).sum() + dto.weight();
        if (total > 100.0001) {
            throw new AppException(ErrorMessage.INVALID_REQUEST, String.format(
                "A soma dos pesos das avaliações da UC não pode exceder 100%% (ficaria %.1f%%).", total));
        }
    }

    private static void apply(Evaluation e, EvaluationDto dto) {
        e.setTitle(dto.title().trim());
        e.setType(dto.type());
        e.setDateTime(dto.dateTime());
        e.setWeight(dto.weight());
        e.setNotes(dto.notes());
    }

    public EvaluationDto createEvaluation(Long ucId, EvaluationDto dto) {
        UC uc = ucService.fetchUCOrThrow(ucId);
        validate(ucId, null, dto);
        Evaluation e = new Evaluation();
        e.setUc(uc);
        apply(e, dto);
        e = evaluationRepository.save(e);

        if (e.getType() == EvaluationType.TESTE) {
            notificationService.notifyNewTest(ucId, e.getId(), e.getTitle());
        } else {
            notificationService.notifyNewProject(ucId, e.getId(), e.getTitle());
        }
        return new EvaluationDto(e);
    }

    public EvaluationDto updateEvaluation(Long ucId, Long id, EvaluationDto dto) {
        Evaluation e = fetchEvaluationOrThrow(id);
        if (!e.getUc().getId().equals(ucId)) throw new AppException(ErrorMessage.NO_SUCH_EVALUATION, id);
        validate(ucId, id, dto);
        apply(e, dto);
        return new EvaluationDto(e);
    }

    /** Remove a avaliação e tudo o que dela depende (notas, revisões, entregas, grupos, ficheiros). */
    public void deleteEvaluation(Long ucId, Long id) {
        Evaluation e = fetchEvaluationOrThrow(id);
        if (!e.getUc().getId().equals(ucId)) throw new AppException(ErrorMessage.NO_SUCH_EVALUATION, id);

        e.getGrades().clear(); // orphanRemoval: inclui notas de revisão que referem pedidos
        evaluationRepository.flush();
        revisionRepository.deleteAll(revisionRepository.findByEvaluation_Id(id));

        for (TestCorrection tc : testCorrectionRepository.findByEvaluationId(id)) {
            storage.delete(tc.getCorrectedPdfPath());
            testCorrectionRepository.delete(tc);
        }
        for (Submission s : submissionRepository.findByEvaluationIdOrderBySubmissionDateTimeDesc(id)) {
            storage.delete(s.getFilePath());
            submissionRepository.delete(s);
        }
        groupRepository.deleteAll(groupRepository.findByEvaluation_Id(id));
        notificationService.deleteAll(notificationRepository.findByEvaluationId(id));
        evaluationRepository.delete(e);
    }

    public record EvaluationStats(int corrected, int total) {}

    @Transactional(readOnly = true)
    public EvaluationStats getEvaluationStats(Long evaluationId) {
        Evaluation e = fetchEvaluationOrThrow(evaluationId);
        List<Long> students = personUCRepository.findStudentIdsByUcId(e.getUc().getId());
        int corrected = (int) students.stream()
            .filter(sid -> gradeService.gradeFor(e, sid).isGraded())
            .count();
        return new EvaluationStats(corrected, students.size());
    }
}
