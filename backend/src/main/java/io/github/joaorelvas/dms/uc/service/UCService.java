package io.github.joaorelvas.dms.uc.service;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.joaorelvas.dms.course.domain.Course;
import io.github.joaorelvas.dms.evaluation.repository.EvaluationRepository;
import io.github.joaorelvas.dms.exceptions.AppException;
import io.github.joaorelvas.dms.exceptions.ErrorMessage;
import io.github.joaorelvas.dms.person.domain.Person;
import io.github.joaorelvas.dms.person.domain.Person.PersonType;
import io.github.joaorelvas.dms.person.domain.PersonUC;
import io.github.joaorelvas.dms.person.dto.PersonDto;
import io.github.joaorelvas.dms.person.repository.PersonRepository;
import io.github.joaorelvas.dms.person.repository.PersonUCRepository;
import io.github.joaorelvas.dms.security.CurrentUser;
import io.github.joaorelvas.dms.uc.UCController.UCRequest;
import io.github.joaorelvas.dms.uc.domain.UC;
import io.github.joaorelvas.dms.uc.dto.UCDto;
import io.github.joaorelvas.dms.uc.repository.UCRepository;

@Service
@Transactional
public class UCService {
    private final UCRepository ucRepository;
    private final PersonRepository personRepository;
    private final PersonUCRepository personUCRepository;
    private final EvaluationRepository evaluationRepository;
    private final CurrentUser me;

    public UCService(UCRepository ucRepository, PersonRepository personRepository,
            PersonUCRepository personUCRepository, EvaluationRepository evaluationRepository, CurrentUser me) {
        this.ucRepository = ucRepository;
        this.personRepository = personRepository;
        this.personUCRepository = personUCRepository;
        this.evaluationRepository = evaluationRepository;
        this.me = me;
    }

    public UC fetchUCOrThrow(Long id) {
        return ucRepository.findById(id)
            .orElseThrow(() -> new AppException(ErrorMessage.NO_SUCH_UC, id));
    }

    private Person fetchPersonOrThrow(Long id) {
        if (id == null) throw new AppException(ErrorMessage.INVALID_REQUEST, "ID de pessoa em falta.");
        return personRepository.findById(id)
            .orElseThrow(() -> new AppException(ErrorMessage.NO_SUCH_PERSON, id));
    }

    static List<UCDto> toSortedDtos(java.util.Collection<UC> ucs) {
        return ucs.stream()
            .sorted(Comparator.comparing(UC::getCode, String.CASE_INSENSITIVE_ORDER))
            .map(uc -> UCDto.of(uc, false))
            .toList();
    }

    @Transactional(readOnly = true)
    public List<UCDto> getUCs() {
        return toSortedDtos(ucRepository.findAll());
    }

    @Transactional(readOnly = true)
    public List<UCDto> getMyUCs() {
        if (me.isAdmin()) return getUCs();
        Set<UC> ucs = new LinkedHashSet<>();
        ucs.addAll(ucRepository.findByProfRegente_Id(me.id()));
        ucs.addAll(ucRepository.findByProfAssist_Id(me.id()));
        ucs.addAll(ucRepository.findEnrolledByPersonId(me.id()));
        return toSortedDtos(ucs);
    }

    /** UCs onde uma pessoa participa (inscrito, regente ou assistente). */
    @Transactional(readOnly = true)
    public List<UCDto> getUCsOf(Long personId) {
        Set<UC> ucs = new LinkedHashSet<>();
        ucs.addAll(ucRepository.findByProfRegente_Id(personId));
        ucs.addAll(ucRepository.findByProfAssist_Id(personId));
        ucs.addAll(ucRepository.findEnrolledByPersonId(personId));
        return toSortedDtos(ucs);
    }

    @Transactional(readOnly = true)
    public UCDto getUC(Long id, boolean includeStudents) {
        return UCDto.of(fetchUCOrThrow(id), includeStudents);
    }

    public UCDto createUC(UCRequest req) {
        UC uc = new UC(req.code().trim(), req.name().trim(), req.semester(), req.ects());
        return UCDto.of(ucRepository.save(uc), true);
    }

    public UCDto updateUC(Long id, UCRequest req) {
        UC uc = fetchUCOrThrow(id);
        uc.setCode(req.code().trim());
        uc.setName(req.name().trim());
        uc.setSemester(req.semester());
        uc.setEcts(req.ects());
        return UCDto.of(uc, true);
    }

    public void deleteUC(Long id) {
        UC uc = fetchUCOrThrow(id);
        if (!evaluationRepository.findByUcId(id).isEmpty()) {
            throw new AppException(ErrorMessage.CONFLICT,
                "Não é possível remover uma UC que já tem avaliações. Remova primeiro as avaliações.");
        }
        personUCRepository.deleteAll(personUCRepository.findByUc_Id(id));
        uc.getProfAssist().clear();
        for (Course c : uc.getCursos()) {
            c.getUCs().remove(uc);
        }
        uc.getCursos().clear();
        ucRepository.delete(uc);
    }

    public UCDto associateRegente(Long ucId, Long regenteId) {
        UC uc = fetchUCOrThrow(ucId);
        Person regente = fetchPersonOrThrow(regenteId);
        if (regente.getType() != PersonType.MAIN_TEACHER) {
            throw new AppException(ErrorMessage.INVALID_PERSON_TYPE, "é necessário um Professor Regente");
        }
        uc.setProfRegente(regente);
        return UCDto.of(uc, true);
    }

    public UCDto associateAssistant(Long ucId, Long assistantId) {
        UC uc = fetchUCOrThrow(ucId);
        Person assistant = fetchPersonOrThrow(assistantId);
        if (assistant.getType() != PersonType.TEACHING_ASSISTANT) {
            throw new AppException(ErrorMessage.INVALID_PERSON_TYPE, "é necessário um Professor Assistente");
        }
        uc.getProfAssist().add(assistant);
        return UCDto.of(uc, true);
    }

    public UCDto removeAssistant(Long ucId, Long assistantId) {
        UC uc = fetchUCOrThrow(ucId);
        uc.getProfAssist().removeIf(p -> p.getId().equals(assistantId));
        return UCDto.of(uc, true);
    }

    public UCDto enrollStudents(Long ucId, List<Long> studentIds) {
        UC uc = fetchUCOrThrow(ucId);
        for (Long studentId : studentIds) {
            Person person = fetchPersonOrThrow(studentId);
            if (person.getType() != PersonType.STUDENT) {
                throw new AppException(ErrorMessage.INVALID_PERSON_TYPE, person.getName() + " não é aluno");
            }
            if (!personUCRepository.existsByUc_IdAndPerson_Id(ucId, studentId)) {
                PersonUC enrollment = new PersonUC();
                enrollment.setPerson(person);
                enrollment.setUc(uc);
                uc.getStudents().add(personUCRepository.save(enrollment));
            }
        }
        return UCDto.of(uc, true);
    }

    public UCDto removeStudent(Long ucId, Long enrollmentId) {
        UC uc = fetchUCOrThrow(ucId);
        PersonUC enrollment = personUCRepository.findById(enrollmentId)
            .filter(e -> e.getUc().getId().equals(ucId))
            .orElseThrow(() -> new AppException(ErrorMessage.NO_SUCH_PERSON, enrollmentId));
        uc.getStudents().remove(enrollment);
        personUCRepository.delete(enrollment);
        return UCDto.of(uc, true);
    }

    @Transactional(readOnly = true)
    public List<PersonDto> getStudentsByUC(Long ucId) {
        fetchUCOrThrow(ucId);
        return personUCRepository.findByUc_Id(ucId).stream()
            .map(e -> new PersonDto(e.getPerson()))
            .sorted(Comparator.comparing(PersonDto::name, String.CASE_INSENSITIVE_ORDER))
            .toList();
    }
}
