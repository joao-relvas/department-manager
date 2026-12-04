package io.github.joaorelvas.dms.testcorrection.service;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import io.github.joaorelvas.dms.evaluation.domain.Evaluation;
import io.github.joaorelvas.dms.evaluation.domain.Evaluation.EvaluationType;
import io.github.joaorelvas.dms.evaluation.domain.EvaluationGrade;
import io.github.joaorelvas.dms.evaluation.domain.EvaluationGrade.GradeType;
import io.github.joaorelvas.dms.evaluation.repository.EvaluationGradeRepository;
import io.github.joaorelvas.dms.exceptions.AppException;
import io.github.joaorelvas.dms.exceptions.ErrorMessage;
import io.github.joaorelvas.dms.notification.service.NotificationService;
import io.github.joaorelvas.dms.person.domain.Person;
import io.github.joaorelvas.dms.person.repository.PersonRepository;
import io.github.joaorelvas.dms.person.repository.PersonUCRepository;
import io.github.joaorelvas.dms.storage.StorageService;
import io.github.joaorelvas.dms.storage.StorageService.Category;
import io.github.joaorelvas.dms.storage.StorageService.StoredFile;
import io.github.joaorelvas.dms.testcorrection.domain.TestCorrection;
import io.github.joaorelvas.dms.testcorrection.dto.TestCorrectionDto;
import io.github.joaorelvas.dms.testcorrection.repository.TestCorrectionRepository;

@Service
@Transactional
public class TestCorrectionService {
    private final TestCorrectionRepository correctionRepository;
    private final PersonRepository personRepository;
    private final PersonUCRepository personUCRepository;
    private final EvaluationGradeRepository gradeRepository;
    private final StorageService storage;
    private final NotificationService notificationService;

    public TestCorrectionService(TestCorrectionRepository correctionRepository, PersonRepository personRepository,
            PersonUCRepository personUCRepository, EvaluationGradeRepository gradeRepository, StorageService storage,
            NotificationService notificationService) {
        this.correctionRepository = correctionRepository;
        this.personRepository = personRepository;
        this.personUCRepository = personUCRepository;
        this.gradeRepository = gradeRepository;
        this.storage = storage;
        this.notificationService = notificationService;
    }

    public TestCorrectionDto submit(Evaluation evaluation, Long studentId, Long correctorId, Double grade,
            String comments, MultipartFile pdf) {
        if (evaluation.getType() != EvaluationType.TESTE) {
            throw new AppException(ErrorMessage.INVALID_REQUEST, "Só é possível corrigir avaliações do tipo teste.");
        }
        if (grade == null || grade < 0 || grade > 20) throw new AppException(ErrorMessage.INVALID_GRADE);
        Long ucId = evaluation.getUc().getId();
        if (!personUCRepository.existsByUc_IdAndPerson_Id(ucId, studentId)) {
            throw new AppException(ErrorMessage.INVALID_REQUEST, "O aluno não está inscrito nesta UC.");
        }
        Person student = personRepository.findById(studentId)
            .orElseThrow(() -> new AppException(ErrorMessage.NO_SUCH_PERSON, studentId));

        TestCorrection tc = correctionRepository.findByStudentIdAndEvaluationId(studentId, evaluation.getId())
            .orElseGet(() -> {
                TestCorrection n = new TestCorrection();
                n.setStudent(student);
                n.setUc(evaluation.getUc());
                n.setEvaluation(evaluation);
                return n;
            });
        tc.setGrade(grade);
        tc.setComments(comments);
        tc.setCorrectedBy(personRepository.findById(correctorId).orElse(null));

        if (pdf != null && !pdf.isEmpty()) {
            StoredFile stored = storage.store(pdf, Category.CORRECTION);
            storage.delete(tc.getCorrectedPdfPath()); // substitui o PDF anterior
            tc.setCorrectedPdfPath(stored.storageKey());
            tc.setCorrectedPdfName(stored.originalName());
        }
        tc = correctionRepository.save(tc);

        // A nota "oficial" da avaliação vive em EvaluationGrade (ORIGINAL).
        List<EvaluationGrade> originals = gradeRepository
            .findByEvaluation_IdAndStudentIdAndGradeTypeOrderByCreatedAtDesc(evaluation.getId(), studentId, GradeType.ORIGINAL);
        EvaluationGrade g = originals.isEmpty()
            ? gradeRepository.save(EvaluationGrade.original(evaluation, studentId, grade))
            : originals.get(0);
        g.setGrade(grade);
        g.setComments(comments);

        notificationService.notifyGradeAvailable(ucId, evaluation.getId(), evaluation.getTitle(), studentId);
        return new TestCorrectionDto(tc);
    }

    @Transactional(readOnly = true)
    public Optional<TestCorrection> find(Long studentId, Long evaluationId) {
        return correctionRepository.findByStudentIdAndEvaluationId(studentId, evaluationId);
    }

    @Transactional(readOnly = true)
    public List<TestCorrectionDto> byEvaluation(Long evaluationId) {
        return correctionRepository.findByEvaluationId(evaluationId).stream().map(TestCorrectionDto::new).toList();
    }

    @Transactional(readOnly = true)
    public Long count(Long evaluationId) {
        return correctionRepository.countByEvaluationId(evaluationId);
    }
}
