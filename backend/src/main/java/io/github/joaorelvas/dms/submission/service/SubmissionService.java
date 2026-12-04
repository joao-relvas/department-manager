package io.github.joaorelvas.dms.submission.service;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import io.github.joaorelvas.dms.evaluation.domain.Evaluation;
import io.github.joaorelvas.dms.evaluation.domain.Evaluation.EvaluationType;
import io.github.joaorelvas.dms.evaluation.domain.EvaluationGroup;
import io.github.joaorelvas.dms.evaluation.domain.EvaluationGroupMember;
import io.github.joaorelvas.dms.evaluation.repository.EvaluationGroupRepository;
import io.github.joaorelvas.dms.evaluation.repository.EvaluationRepository;
import io.github.joaorelvas.dms.exceptions.AppException;
import io.github.joaorelvas.dms.exceptions.ErrorMessage;
import io.github.joaorelvas.dms.notification.service.NotificationService;
import io.github.joaorelvas.dms.person.domain.Person;
import io.github.joaorelvas.dms.person.repository.PersonRepository;
import io.github.joaorelvas.dms.storage.StorageService;
import io.github.joaorelvas.dms.storage.StorageService.Category;
import io.github.joaorelvas.dms.storage.StorageService.StoredFile;
import io.github.joaorelvas.dms.submission.domain.Submission;
import io.github.joaorelvas.dms.submission.dto.SubmissionDto;
import io.github.joaorelvas.dms.submission.repository.SubmissionRepository;

@Service
@Transactional
public class SubmissionService {
    private final SubmissionRepository submissionRepository;
    private final PersonRepository personRepository;
    private final EvaluationRepository evaluationRepository;
    private final EvaluationGroupRepository groupRepository;
    private final NotificationService notificationService;
    private final StorageService storage;

    public SubmissionService(SubmissionRepository submissionRepository, PersonRepository personRepository,
            EvaluationRepository evaluationRepository, EvaluationGroupRepository groupRepository,
            NotificationService notificationService, StorageService storage) {
        this.submissionRepository = submissionRepository;
        this.personRepository = personRepository;
        this.evaluationRepository = evaluationRepository;
        this.groupRepository = groupRepository;
        this.notificationService = notificationService;
        this.storage = storage;
    }

    public Submission fetchOrThrow(Long id) {
        return submissionRepository.findById(id).orElseThrow(() -> new AppException(ErrorMessage.NO_SUCH_SUBMISSION, id));
    }

    public Evaluation evaluationOf(Submission s) {
        return evaluationRepository.findById(s.getEvaluationId())
            .orElseThrow(() -> new AppException(ErrorMessage.NO_SUCH_EVALUATION, s.getEvaluationId()));
    }

    /** O aluno fez esta entrega ou pertence ao grupo que a fez. */
    @Transactional(readOnly = true)
    public boolean isOwner(Submission s, Long studentId) {
        if (s.getStudentId().equals(studentId)) return true;
        return s.getGroupId() != null && groupRepository.findById(s.getGroupId())
            .map(g -> g.hasMember(studentId)).orElse(false);
    }

    public List<SubmissionDto> toDtos(Collection<Submission> subs) {
        Set<Long> personIds = subs.stream().map(Submission::getStudentId).collect(Collectors.toSet());
        Set<Long> groupIds = subs.stream().map(Submission::getGroupId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> names = personRepository.findAllById(personIds).stream()
            .collect(Collectors.toMap(Person::getId, Person::getName));
        Map<Long, String> groups = groupRepository.findAllById(groupIds).stream()
            .collect(Collectors.toMap(EvaluationGroup::getId, EvaluationGroup::getGroupName));
        return subs.stream()
            .map(s -> SubmissionDto.of(s, names.get(s.getStudentId()),
                s.getGroupId() == null ? null : groups.get(s.getGroupId())))
            .toList();
    }

    public SubmissionDto create(Evaluation evaluation, Long studentId, MultipartFile file) {
        if (evaluation.getType() != EvaluationType.PROJETO) {
            throw new AppException(ErrorMessage.INVALID_REQUEST, "Só é possível entregar ficheiros para projetos.");
        }
        // Se o aluno está num grupo desta avaliação, a entrega é do grupo.
        Long groupId = groupRepository.findByEvaluationAndMember(evaluation.getId(), studentId).stream()
            .findFirst().map(EvaluationGroup::getId).orElse(null);

        StoredFile stored = storage.store(file, Category.SUBMISSION);
        LocalDateTime now = LocalDateTime.now();
        boolean late = evaluation.getDateTime() != null && now.isAfter(evaluation.getDateTime());

        Submission s = new Submission();
        s.setFileName(stored.originalName());
        s.setFilePath(stored.storageKey());
        s.setFileSize(stored.size());
        s.setSubmissionDateTime(now);
        s.setEvaluationId(evaluation.getId());
        s.setStudentId(studentId);
        s.setGroupId(groupId);
        s.setStatus(late ? Submission.LATE : Submission.SUBMITTED);
        s = submissionRepository.save(s);

        notificationService.notifyProjectSubmitted(evaluation.getUc().getId(), evaluation.getId(), evaluation.getTitle());
        return toDtos(List.of(s)).get(0);
    }

    public SubmissionDto grade(Submission s, Long graderId, Double grade, String comments) {
        if (grade == null || grade < 0 || grade > 20) throw new AppException(ErrorMessage.INVALID_GRADE);
        s.setGrade(grade);
        s.setComments(comments);
        s.setStatus(Submission.GRADED);
        s.setGradedBy(graderId);
        s.setGradedAt(LocalDateTime.now());

        Evaluation e = evaluationOf(s);
        Set<Long> recipients = s.getGroupId() == null ? Set.of(s.getStudentId())
            : groupRepository.findById(s.getGroupId()).map(g -> g.getMembers().stream()
                .map(EvaluationGroupMember::getStudentId).collect(Collectors.toSet())).orElse(Set.of(s.getStudentId()));
        for (Long sid : recipients) {
            notificationService.notifyGradeAvailable(e.getUc().getId(), e.getId(), e.getTitle(), sid);
        }
        return toDtos(List.of(s)).get(0);
    }

    public void delete(Submission s) {
        storage.delete(s.getFilePath());
        submissionRepository.delete(s);
    }

    @Transactional(readOnly = true)
    public List<SubmissionDto> byEvaluation(Long evaluationId) {
        return toDtos(submissionRepository.findByEvaluationIdOrderBySubmissionDateTimeDesc(evaluationId));
    }

    @Transactional(readOnly = true)
    public List<SubmissionDto> byEvaluations(Collection<Long> evaluationIds) {
        if (evaluationIds.isEmpty()) return List.of();
        return toDtos(submissionRepository.findByEvaluationIdInOrderBySubmissionDateTimeDesc(evaluationIds));
    }

    @Transactional(readOnly = true)
    public List<SubmissionDto> visibleToStudent(Long studentId) {
        return toDtos(submissionRepository.findVisibleToStudent(studentId));
    }

    @Transactional(readOnly = true)
    public List<SubmissionDto> byGroup(Long groupId) {
        return toDtos(submissionRepository.findByGroupIdOrderBySubmissionDateTimeDesc(groupId));
    }

    @Transactional(readOnly = true)
    public Map<Long, Evaluation> evaluationsById(Collection<Long> ids) {
        return evaluationRepository.findAllById(ids).stream().collect(Collectors.toMap(Evaluation::getId, Function.identity()));
    }
}
