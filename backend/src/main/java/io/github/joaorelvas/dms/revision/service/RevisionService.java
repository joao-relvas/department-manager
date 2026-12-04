package io.github.joaorelvas.dms.revision.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.joaorelvas.dms.evaluation.domain.Evaluation;
import io.github.joaorelvas.dms.evaluation.domain.EvaluationGrade;
import io.github.joaorelvas.dms.evaluation.repository.EvaluationGradeRepository;
import io.github.joaorelvas.dms.evaluation.service.GradeService;
import io.github.joaorelvas.dms.exceptions.AppException;
import io.github.joaorelvas.dms.exceptions.ErrorMessage;
import io.github.joaorelvas.dms.notification.service.NotificationService;
import io.github.joaorelvas.dms.person.domain.Person;
import io.github.joaorelvas.dms.person.repository.PersonRepository;
import io.github.joaorelvas.dms.revision.domain.RevisionRequest;
import io.github.joaorelvas.dms.revision.domain.RevisionRequest.RevisionStatus;
import io.github.joaorelvas.dms.revision.dto.RevisionRequestDto;
import io.github.joaorelvas.dms.revision.repository.RevisionRequestRepository;

/**
 * Fluxo: aluno pede (PENDING) → assistente/regente aprova (APPROVED_BY_ASSISTANT)
 * ou rejeita (REJECTED) → regente atribui a nova nota (COMPLETED).
 */
@Service
@Transactional
public class RevisionService {
    private static final List<RevisionStatus> ACTIVE =
        List.of(RevisionStatus.PENDING, RevisionStatus.APPROVED_BY_ASSISTANT);

    private final RevisionRequestRepository revisionRepository;
    private final EvaluationGradeRepository gradeRepository;
    private final PersonRepository personRepository;
    private final GradeService gradeService;
    private final NotificationService notificationService;

    public RevisionService(RevisionRequestRepository revisionRepository, EvaluationGradeRepository gradeRepository,
            PersonRepository personRepository, GradeService gradeService, NotificationService notificationService) {
        this.revisionRepository = revisionRepository;
        this.gradeRepository = gradeRepository;
        this.personRepository = personRepository;
        this.gradeService = gradeService;
        this.notificationService = notificationService;
    }

    public RevisionRequest fetchOrThrow(Long id) {
        return revisionRepository.findById(id).orElseThrow(() -> new AppException(ErrorMessage.NO_SUCH_REVISION, id));
    }

    private Person person(Long id) {
        return personRepository.findById(id).orElseThrow(() -> new AppException(ErrorMessage.NO_SUCH_PERSON, id));
    }

    public RevisionRequestDto create(Evaluation evaluation, Long studentId, String reason) {
        if (reason == null || reason.isBlank()) {
            throw new AppException(ErrorMessage.INVALID_REQUEST, "Indique o motivo do pedido de revisão.");
        }
        if (reason.length() > 1000) {
            throw new AppException(ErrorMessage.INVALID_REQUEST, "O motivo não pode exceder 1000 caracteres.");
        }
        if (revisionRepository.existsByEvaluation_IdAndStudent_IdAndStatusIn(evaluation.getId(), studentId, ACTIVE)) {
            throw new AppException(ErrorMessage.CONFLICT, "Já existe um pedido de revisão ativo para esta avaliação.");
        }
        Double current = gradeService.gradeFor(evaluation, studentId).finalGrade();
        if (current == null) {
            throw new AppException(ErrorMessage.INVALID_REQUEST, "Ainda não existe nota para esta avaliação.");
        }
        RevisionRequest r = new RevisionRequest(evaluation, person(studentId), reason.trim(), current);
        r = revisionRepository.save(r);
        notificationService.notifyRevisionRequested(evaluation.getUc().getId(), evaluation.getId(), evaluation.getTitle());
        return new RevisionRequestDto(r);
    }

    public RevisionRequestDto review(RevisionRequest r, Long reviewerId, String comments, boolean approved) {
        if (r.getStatus() != RevisionStatus.PENDING) {
            throw new AppException(ErrorMessage.CONFLICT, "Este pedido já foi analisado.");
        }
        r.setApprovedByAssistant(person(reviewerId));
        r.setAssistantComments(comments);
        r.setApprovedAt(LocalDateTime.now());
        r.setStatus(approved ? RevisionStatus.APPROVED_BY_ASSISTANT : RevisionStatus.REJECTED);
        if (!approved) {
            notificationService.notifyRevisionResult(r.getEvaluation().getUc().getId(), r.getEvaluation().getId(),
                r.getEvaluation().getTitle(), r.getStudent().getId(), false);
        }
        return new RevisionRequestDto(r);
    }

    public RevisionRequestDto complete(RevisionRequest r, Long teacherId, Double newGrade, String comments) {
        if (r.getStatus() != RevisionStatus.APPROVED_BY_ASSISTANT) {
            throw new AppException(ErrorMessage.CONFLICT, "Só é possível atribuir nota a pedidos aprovados.");
        }
        if (newGrade == null || newGrade < 0 || newGrade > 20) throw new AppException(ErrorMessage.INVALID_GRADE);
        r.setStatus(RevisionStatus.COMPLETED);
        r.setRevisedByTeacher(person(teacherId));
        r.setRevisedGrade(newGrade);
        r.setTeacherComments(comments);
        r.setCompletedAt(LocalDateTime.now());
        gradeRepository.save(EvaluationGrade.revision(r.getEvaluation(), r.getStudent().getId(), newGrade, comments, r));
        notificationService.notifyRevisionResult(r.getEvaluation().getUc().getId(), r.getEvaluation().getId(),
            r.getEvaluation().getTitle(), r.getStudent().getId(), true);
        return new RevisionRequestDto(r);
    }

    @Transactional(readOnly = true)
    public List<RevisionRequestDto> byStudent(Long studentId) {
        return revisionRepository.findByStudent_IdOrderByCreatedAtDesc(studentId).stream()
            .map(RevisionRequestDto::new).toList();
    }

    @Transactional(readOnly = true)
    public List<RevisionRequestDto> byUcAndStatus(Long ucId, RevisionStatus status) {
        return revisionRepository.findByEvaluation_Uc_IdAndStatusOrderByCreatedAtAsc(ucId, status).stream()
            .map(RevisionRequestDto::new).toList();
    }

    @Transactional(readOnly = true)
    public List<RevisionRequestDto> byUc(Long ucId) {
        return revisionRepository.findByEvaluation_Uc_IdOrderByCreatedAtDesc(ucId).stream()
            .map(RevisionRequestDto::new).toList();
    }
}
