package io.github.joaorelvas.dms.evaluation.service;

import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.joaorelvas.dms.evaluation.domain.Evaluation;
import io.github.joaorelvas.dms.evaluation.domain.Evaluation.EvaluationType;
import io.github.joaorelvas.dms.evaluation.domain.EvaluationGrade;
import io.github.joaorelvas.dms.evaluation.domain.EvaluationGrade.GradeType;
import io.github.joaorelvas.dms.evaluation.repository.EvaluationGradeRepository;
import io.github.joaorelvas.dms.evaluation.repository.EvaluationRepository;
import io.github.joaorelvas.dms.submission.domain.Submission;
import io.github.joaorelvas.dms.submission.repository.SubmissionRepository;
import io.github.joaorelvas.dms.uc.domain.UC;

/**
 * Fonte única de verdade para notas:
 *  - Teste: nota da correção (EvaluationGrade ORIGINAL).
 *  - Projeto: melhor nota entre as entregas do aluno e dos seus grupos.
 *  - Revisão: nota atribuída pelo regente (EvaluationGrade REVISION).
 *  - Nota final da avaliação: a maior entre original e revisão.
 */
@Service
@Transactional(readOnly = true)
public class GradeService {
    private final EvaluationGradeRepository gradeRepository;
    private final SubmissionRepository submissionRepository;
    private final EvaluationRepository evaluationRepository;

    public GradeService(EvaluationGradeRepository gradeRepository, SubmissionRepository submissionRepository,
            EvaluationRepository evaluationRepository) {
        this.gradeRepository = gradeRepository;
        this.submissionRepository = submissionRepository;
        this.evaluationRepository = evaluationRepository;
    }

    public record StudentGrade(Double original, Double revision, Double finalGrade) {
        public boolean isGraded() {
            return finalGrade != null;
        }
    }

    public StudentGrade gradeFor(Evaluation evaluation, Long studentId) {
        Double original = evaluation.getType() == EvaluationType.PROJETO
                ? bestProjectGrade(evaluation.getId(), studentId)
                : latest(evaluation.getId(), studentId, GradeType.ORIGINAL);
        Double revision = latest(evaluation.getId(), studentId, GradeType.REVISION);
        Double finalGrade = Stream.of(original, revision).filter(Objects::nonNull).max(Double::compare).orElse(null);
        return new StudentGrade(original, revision, finalGrade);
    }

    private Double latest(Long evaluationId, Long studentId, GradeType type) {
        return gradeRepository
                .findByEvaluation_IdAndStudentIdAndGradeTypeOrderByCreatedAtDesc(evaluationId, studentId, type)
                .stream().map(EvaluationGrade::getGrade).filter(Objects::nonNull).findFirst().orElse(null);
    }

    private Double bestProjectGrade(Long evaluationId, Long studentId) {
        return submissionRepository.findForStudentInEvaluation(evaluationId, studentId).stream()
                .map(Submission::getGrade).filter(Objects::nonNull).max(Double::compare).orElse(null);
    }

    /** Média ponderada (pelos pesos) das avaliações já classificadas da UC; null se nenhuma. */
    public Double ucAverage(Long studentId, Long ucId) {
        double weighted = 0, weights = 0;
        for (Evaluation e : evaluationRepository.findByUcId(ucId)) {
            Double g = gradeFor(e, studentId).finalGrade();
            double w = e.getWeight() == null ? 0 : e.getWeight();
            if (g != null && w > 0) {
                weighted += g * w;
                weights += w;
            }
        }
        return weights == 0 ? null : weighted / weights;
    }

    /** Média global ponderada pelos ECTS das UCs com nota; null se nenhuma. */
    public Double overallAverage(Long studentId, List<UC> ucs) {
        double weighted = 0, ects = 0;
        for (UC uc : ucs) {
            Double avg = ucAverage(studentId, uc.getId());
            if (avg != null && uc.getEcts() != null && uc.getEcts() > 0) {
                weighted += avg * uc.getEcts();
                ects += uc.getEcts();
            }
        }
        return ects == 0 ? null : weighted / ects;
    }
}
