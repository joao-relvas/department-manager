package io.github.joaorelvas.dms.statistics.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.joaorelvas.dms.evaluation.domain.Evaluation;
import io.github.joaorelvas.dms.evaluation.repository.EvaluationRepository;
import io.github.joaorelvas.dms.evaluation.service.GradeService;
import io.github.joaorelvas.dms.exceptions.AppException;
import io.github.joaorelvas.dms.exceptions.ErrorMessage;
import io.github.joaorelvas.dms.person.repository.PersonUCRepository;
import io.github.joaorelvas.dms.revision.domain.RevisionRequest;
import io.github.joaorelvas.dms.revision.domain.RevisionRequest.RevisionStatus;
import io.github.joaorelvas.dms.revision.repository.RevisionRequestRepository;
import io.github.joaorelvas.dms.statistics.dto.UCStatisticsDto;
import io.github.joaorelvas.dms.statistics.dto.UCStatisticsDto.EvaluationAverage;
import io.github.joaorelvas.dms.statistics.dto.UCStatisticsDto.EvaluationGradeDistribution;
import io.github.joaorelvas.dms.statistics.dto.UCStatisticsDto.ReviewStatistics;
import io.github.joaorelvas.dms.submission.domain.Submission;
import io.github.joaorelvas.dms.submission.repository.SubmissionRepository;
import io.github.joaorelvas.dms.uc.domain.UC;
import io.github.joaorelvas.dms.uc.repository.UCRepository;

@Service
@Transactional(readOnly = true)
public class UCStatisticsService {
    private static final double PASS_GRADE = 9.5;

    private final UCRepository ucRepository;
    private final EvaluationRepository evaluationRepository;
    private final SubmissionRepository submissionRepository;
    private final RevisionRequestRepository revisionRepository;
    private final PersonUCRepository personUCRepository;
    private final GradeService gradeService;

    public UCStatisticsService(UCRepository ucRepository, EvaluationRepository evaluationRepository,
            SubmissionRepository submissionRepository, RevisionRequestRepository revisionRepository,
            PersonUCRepository personUCRepository, GradeService gradeService) {
        this.ucRepository = ucRepository;
        this.evaluationRepository = evaluationRepository;
        this.submissionRepository = submissionRepository;
        this.revisionRepository = revisionRepository;
        this.personUCRepository = personUCRepository;
        this.gradeService = gradeService;
    }

    private static String bucket(double g) {
        if (g < 5) return "0-4";
        if (g < 10) return "5-9";
        if (g < 15) return "10-14";
        return "15-20";
    }

    public UCStatisticsDto getUCStatistics(Long ucId) {
        UC uc = ucRepository.findById(ucId).orElseThrow(() -> new AppException(ErrorMessage.NO_SUCH_UC, ucId));
        List<Evaluation> evaluations = evaluationRepository.findByUcIdOrderByDateTimeAsc(ucId);
        List<Long> students = personUCRepository.findStudentIdsByUcId(ucId);

        List<EvaluationGradeDistribution> distributions = new ArrayList<>();
        List<EvaluationAverage> averages = new ArrayList<>();
        Map<String, Integer> submissionsByType = new LinkedHashMap<>();
        int totalSubmissions = 0;

        for (Evaluation e : evaluations) {
            Map<String, Integer> ranges = new LinkedHashMap<>();
            for (String k : List.of("0-4", "5-9", "10-14", "15-20")) ranges.put(k, 0);

            List<Double> grades = students.stream()
                .map(sid -> gradeService.gradeFor(e, sid).finalGrade())
                .filter(Objects::nonNull).toList();
            grades.forEach(g -> ranges.merge(bucket(g), 1, Integer::sum));

            List<Submission> subs = e.getType() == Evaluation.EvaluationType.PROJETO
                ? submissionRepository.findByEvaluationIdOrderBySubmissionDateTimeDesc(e.getId()) : List.of();
            totalSubmissions += subs.size();
            submissionsByType.merge(e.getType().name(), subs.size(), Integer::sum);

            Double avg = grades.isEmpty() ? null : grades.stream().mapToDouble(Double::doubleValue).average().orElse(0);
            distributions.add(new EvaluationGradeDistribution(e.getId(), e.getTitle(), e.getType().name(), ranges));
            averages.add(new EvaluationAverage(e.getId(), e.getTitle(), e.getType().name(), avg, subs.size(),
                grades.size(), e.getWeight()));
        }

        List<Double> ucAverages = students.stream().map(sid -> gradeService.ucAverage(sid, ucId))
            .filter(Objects::nonNull).toList();
        long approved = ucAverages.stream().filter(a -> a >= PASS_GRADE).count();
        Double approvalRate = ucAverages.isEmpty() ? null : approved * 100.0 / ucAverages.size();
        Double averageGrade = ucAverages.isEmpty() ? null
            : ucAverages.stream().mapToDouble(Double::doubleValue).average().orElse(0);

        return new UCStatisticsDto(ucId, uc.getName(), students.size(), evaluations.size(), totalSubmissions,
            approvalRate, averageGrade, ucAverages.size(), distributions, averages,
            reviewStatistics(evaluations), submissionsByType);
    }

    private ReviewStatistics reviewStatistics(List<Evaluation> evaluations) {
        if (evaluations.isEmpty()) return new ReviewStatistics(0, 0, 0, 0, null);
        List<RevisionRequest> all = revisionRepository.findByEvaluation_IdIn(
            evaluations.stream().map(Evaluation::getId).toList());
        int approved = (int) all.stream().filter(r -> r.getStatus() == RevisionStatus.COMPLETED
            || r.getStatus() == RevisionStatus.APPROVED_BY_ASSISTANT).count();
        int pending = (int) all.stream().filter(r -> r.getStatus() == RevisionStatus.PENDING).count();
        int rejected = (int) all.stream().filter(r -> r.getStatus() == RevisionStatus.REJECTED).count();
        int decided = approved + rejected;
        return new ReviewStatistics(all.size(), approved, pending, rejected,
            decided == 0 ? null : approved * 100.0 / decided);
    }
}
