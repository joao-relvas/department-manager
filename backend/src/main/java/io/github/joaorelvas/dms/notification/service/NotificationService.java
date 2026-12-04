package io.github.joaorelvas.dms.notification.service;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.joaorelvas.dms.exceptions.AppException;
import io.github.joaorelvas.dms.exceptions.ErrorMessage;
import io.github.joaorelvas.dms.notification.domain.Notification;
import io.github.joaorelvas.dms.notification.domain.NotificationRead;
import io.github.joaorelvas.dms.notification.dto.NotificationDto;
import io.github.joaorelvas.dms.notification.repository.NotificationReadRepository;
import io.github.joaorelvas.dms.notification.repository.NotificationRepository;
import io.github.joaorelvas.dms.person.domain.Person;
import io.github.joaorelvas.dms.person.domain.Person.PersonType;
import io.github.joaorelvas.dms.person.repository.PersonRepository;
import io.github.joaorelvas.dms.uc.domain.UC;
import io.github.joaorelvas.dms.uc.repository.UCRepository;

@Service
@Transactional
public class NotificationService {
    private static final int MAX_RESULTS = 100;
    private static final String STUDENT = PersonType.STUDENT.name();
    private static final String MAIN_TEACHER = PersonType.MAIN_TEACHER.name();
    private static final String ASSISTANT = PersonType.TEACHING_ASSISTANT.name();

    private final NotificationRepository notificationRepository;
    private final NotificationReadRepository readRepository;
    private final PersonRepository personRepository;
    private final UCRepository ucRepository;

    public NotificationService(NotificationRepository notificationRepository, NotificationReadRepository readRepository,
            PersonRepository personRepository, UCRepository ucRepository) {
        this.notificationRepository = notificationRepository;
        this.readRepository = readRepository;
        this.personRepository = personRepository;
        this.ucRepository = ucRepository;
    }

    // ---- Criação ----------------------------------------------------------

    private void create(String message, Long ucId, String destineType, String type, Long evaluationId, Long recipientId) {
        Notification n = new Notification();
        n.setMessage(message.length() > 500 ? message.substring(0, 500) : message);
        n.setUcId(ucId);
        n.setDestineType(destineType);
        n.setNotificationType(type);
        n.setEvaluationId(evaluationId);
        n.setRecipientId(recipientId);
        notificationRepository.save(n);
    }

    public void notifyNewTest(Long ucId, Long evaluationId, String title) {
        create("Novo teste agendado: " + title, ucId, STUDENT, "NEW_TEST", evaluationId, null);
    }

    public void notifyNewProject(Long ucId, Long evaluationId, String title) {
        create("Novo projeto disponível: " + title, ucId, STUDENT, "NEW_PROJECT", evaluationId, null);
    }

    public void notifyProjectSubmitted(Long ucId, Long evaluationId, String title) {
        String msg = "Nova entrega para avaliar: " + title;
        create(msg, ucId, MAIN_TEACHER, "PROJECT_SUBMITTED", evaluationId, null);
        create(msg, ucId, ASSISTANT, "PROJECT_SUBMITTED", evaluationId, null);
    }

    public void notifyGradeAvailable(Long ucId, Long evaluationId, String title, Long studentId) {
        create("Nova nota disponível: " + title, ucId, STUDENT, "GRADE_AVAILABLE", evaluationId, studentId);
    }

    public void notifyRevisionRequested(Long ucId, Long evaluationId, String title) {
        String msg = "Novo pedido de revisão: " + title;
        create(msg, ucId, ASSISTANT, "REVISION_REQUESTED", evaluationId, null);
        create(msg, ucId, MAIN_TEACHER, "REVISION_REQUESTED", evaluationId, null);
    }

    public void notifyRevisionResult(Long ucId, Long evaluationId, String title, Long studentId, boolean completed) {
        String msg = completed ? "A revisão de \"" + title + "\" foi concluída. Consulte a nova nota."
            : "O seu pedido de revisão de \"" + title + "\" foi rejeitado.";
        create(msg, ucId, STUDENT, "REVISION_RESULT", evaluationId, studentId);
    }

    // ---- Consulta ---------------------------------------------------------

    private List<Notification> forPerson(Person p) {
        Set<Long> ucIds = new HashSet<>();
        switch (p.getType()) {
            case STUDENT -> p.getUnidadesCurriculares().forEach(e -> ucIds.add(e.getUc().getId()));
            case MAIN_TEACHER -> p.getUcsRegente().forEach(uc -> ucIds.add(uc.getId()));
            case TEACHING_ASSISTANT -> p.getUcsAssist().forEach(uc -> ucIds.add(uc.getId()));
            default -> { return List.of(); }
        }
        if (ucIds.isEmpty()) return List.of();
        return notificationRepository.findForPerson(ucIds, p.getType().name(), p.getId(), PageRequest.of(0, MAX_RESULTS));
    }

    private Person person(Long id) {
        return personRepository.findById(id).orElseThrow(() -> new AppException(ErrorMessage.NO_SUCH_PERSON, id));
    }

    @Transactional(readOnly = true)
    public List<NotificationDto> getNotificationsForUser(Long userId) {
        List<Notification> list = forPerson(person(userId));
        if (list.isEmpty()) return List.of();
        Set<Long> read = new HashSet<>(readRepository.findReadIds(userId, list.stream().map(Notification::getId).toList()));
        Map<Long, String> ucNames = ucRepository.findAllById(list.stream().map(Notification::getUcId).collect(Collectors.toSet()))
            .stream().collect(Collectors.toMap(UC::getId, UC::getName));
        return list.stream().map(n -> new NotificationDto(n.getId(), n.getMessage(), n.getUcId(),
            ucNames.getOrDefault(n.getUcId(), "—"), n.getCreatedAt(), read.contains(n.getId()),
            n.getEvaluationId(), n.getNotificationType())).toList();
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(Long userId) {
        List<Notification> list = forPerson(person(userId));
        if (list.isEmpty()) return 0;
        return list.size() - readRepository.findReadIds(userId, list.stream().map(Notification::getId).toList()).size();
    }

    /** Marca como lida, verificando que a notificação é mesmo visível para este utilizador. */
    public void markAsRead(Long notificationId, Long userId) {
        Map<Long, Notification> visible = forPerson(person(userId)).stream()
            .collect(Collectors.toMap(Notification::getId, Function.identity()));
        if (!visible.containsKey(notificationId)) throw new AppException(ErrorMessage.NO_SUCH_NOTIFICATION, notificationId);
        if (!readRepository.existsByNotificationIdAndPersonId(notificationId, userId)) {
            readRepository.save(new NotificationRead(notificationId, userId));
        }
    }

    public void markAllAsRead(Long userId) {
        List<Notification> list = forPerson(person(userId));
        if (list.isEmpty()) return;
        Set<Long> read = new HashSet<>(readRepository.findReadIds(userId, list.stream().map(Notification::getId).toList()));
        list.stream().filter(n -> !read.contains(n.getId()))
            .forEach(n -> readRepository.save(new NotificationRead(n.getId(), userId)));
    }

    /** Remove notificações (e recibos de leitura) — usado ao apagar avaliações. */
    public void deleteAll(List<Notification> notifications) {
        if (notifications.isEmpty()) return;
        readRepository.deleteByNotificationIdIn(notifications.stream().map(Notification::getId).toList());
        notificationRepository.deleteAll(notifications);
    }
}
