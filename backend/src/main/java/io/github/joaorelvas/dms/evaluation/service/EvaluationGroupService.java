package io.github.joaorelvas.dms.evaluation.service;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.joaorelvas.dms.evaluation.domain.Evaluation;
import io.github.joaorelvas.dms.evaluation.domain.EvaluationGroup;
import io.github.joaorelvas.dms.evaluation.domain.EvaluationGroupMember;
import io.github.joaorelvas.dms.evaluation.dto.GroupDto;
import io.github.joaorelvas.dms.evaluation.repository.EvaluationGroupRepository;
import io.github.joaorelvas.dms.exceptions.AppException;
import io.github.joaorelvas.dms.exceptions.ErrorMessage;
import io.github.joaorelvas.dms.person.domain.Person;
import io.github.joaorelvas.dms.person.repository.PersonRepository;
import io.github.joaorelvas.dms.person.repository.PersonUCRepository;
import io.github.joaorelvas.dms.submission.repository.SubmissionRepository;

@Service
@Transactional
public class EvaluationGroupService {
    private final EvaluationGroupRepository groupRepository;
    private final EvaluationService evaluationService;
    private final PersonRepository personRepository;
    private final PersonUCRepository personUCRepository;
    private final SubmissionRepository submissionRepository;

    public EvaluationGroupService(EvaluationGroupRepository groupRepository, EvaluationService evaluationService,
            PersonRepository personRepository, PersonUCRepository personUCRepository,
            SubmissionRepository submissionRepository) {
        this.groupRepository = groupRepository;
        this.evaluationService = evaluationService;
        this.personRepository = personRepository;
        this.personUCRepository = personUCRepository;
        this.submissionRepository = submissionRepository;
    }

    public EvaluationGroup fetchGroupOrThrow(Long id) {
        return groupRepository.findById(id).orElseThrow(() -> new AppException(ErrorMessage.NO_SUCH_GROUP, id));
    }

    public List<GroupDto> toDtos(List<EvaluationGroup> groups) {
        Set<Long> ids = groups.stream().flatMap(g -> g.getMembers().stream())
            .map(EvaluationGroupMember::getStudentId).collect(Collectors.toSet());
        Map<Long, Person> people = personRepository.findAllById(ids).stream()
            .collect(Collectors.toMap(Person::getId, Function.identity()));
        return groups.stream()
            .sorted(Comparator.comparing(EvaluationGroup::getGroupName, String.CASE_INSENSITIVE_ORDER))
            .map(g -> {
                List<GroupDto.Member> members = g.getMembers().stream()
                    .map(m -> people.get(m.getStudentId()))
                    .filter(java.util.Objects::nonNull)
                    .map(p -> new GroupDto.Member(p.getId(), p.getName(), p.getUsername()))
                    .sorted(Comparator.comparing(GroupDto.Member::name, String.CASE_INSENSITIVE_ORDER))
                    .toList();
                Evaluation e = g.getEvaluation();
                return new GroupDto(g.getId(), g.getGroupName(), e.getId(), e.getTitle(), e.getUc().getId(),
                    g.getGrade(), members, members.stream().map(GroupDto.Member::id).toList());
            }).toList();
    }

    @Transactional(readOnly = true)
    public List<GroupDto> getGroupsByUC(Long ucId) {
        return toDtos(groupRepository.findByEvaluation_Uc_Id(ucId));
    }

    @Transactional(readOnly = true)
    public List<GroupDto> getGroupsByEvaluation(Long evaluationId) {
        return toDtos(groupRepository.findByEvaluation_Id(evaluationId));
    }

    @Transactional(readOnly = true)
    public List<GroupDto> getGroupsOfStudent(Long studentId) {
        return toDtos(groupRepository.findByMember(studentId));
    }

    private void validateMembers(Evaluation evaluation, Long groupId, List<Long> memberIds) {
        if (memberIds == null || memberIds.isEmpty()) {
            throw new AppException(ErrorMessage.INVALID_REQUEST, "O grupo tem de ter pelo menos um membro.");
        }
        Long ucId = evaluation.getUc().getId();
        for (Long sid : memberIds) {
            if (!personUCRepository.existsByUc_IdAndPerson_Id(ucId, sid)) {
                throw new AppException(ErrorMessage.INVALID_REQUEST, "O aluno " + sid + " não está inscrito nesta UC.");
            }
            boolean inOtherGroup = groupRepository.findByEvaluationAndMember(evaluation.getId(), sid).stream()
                .anyMatch(g -> !g.getId().equals(groupId));
            if (inOtherGroup) {
                String name = personRepository.findById(sid).map(Person::getName).orElse(String.valueOf(sid));
                throw new AppException(ErrorMessage.CONFLICT, name + " já pertence a outro grupo nesta avaliação.");
            }
        }
    }

    private static void setMembers(EvaluationGroup group, List<Long> memberIds) {
        group.getMembers().clear();
        for (Long sid : new LinkedHashSet<>(memberIds)) {
            EvaluationGroupMember m = new EvaluationGroupMember();
            m.setGroup(group);
            m.setStudentId(sid);
            group.getMembers().add(m);
        }
    }

    public GroupDto createGroup(Long ucId, Long evaluationId, String name, List<Long> memberIds) {
        Evaluation evaluation = evaluationService.fetchEvaluationOrThrow(evaluationId);
        if (!evaluation.getUc().getId().equals(ucId)) throw new AppException(ErrorMessage.NO_SUCH_EVALUATION, evaluationId);
        if (name == null || name.isBlank()) throw new AppException(ErrorMessage.INVALID_REQUEST, "O grupo precisa de um nome.");
        validateMembers(evaluation, null, memberIds);
        EvaluationGroup group = new EvaluationGroup();
        group.setEvaluation(evaluation);
        group.setGroupName(name.trim());
        setMembers(group, memberIds);
        return toDtos(List.of(groupRepository.save(group))).get(0);
    }

    public GroupDto updateGroup(Long groupId, Long evaluationId, String name, List<Long> memberIds) {
        EvaluationGroup group = fetchGroupOrThrow(groupId);
        Evaluation evaluation = evaluationId != null
            ? evaluationService.fetchEvaluationOrThrow(evaluationId) : group.getEvaluation();
        if (!evaluation.getUc().getId().equals(group.getEvaluation().getUc().getId())) {
            throw new AppException(ErrorMessage.INVALID_REQUEST, "A avaliação pertence a outra UC.");
        }
        if (name == null || name.isBlank()) throw new AppException(ErrorMessage.INVALID_REQUEST, "O grupo precisa de um nome.");
        validateMembers(evaluation, groupId, memberIds);
        group.setEvaluation(evaluation);
        group.setGroupName(name.trim());
        setMembers(group, memberIds);
        return toDtos(List.of(group)).get(0);
    }

    public void deleteGroup(Long groupId) {
        EvaluationGroup group = fetchGroupOrThrow(groupId);
        if (!submissionRepository.findByGroupIdOrderBySubmissionDateTimeDesc(groupId).isEmpty()) {
            throw new AppException(ErrorMessage.CONFLICT, "Não é possível remover um grupo que já fez entregas.");
        }
        groupRepository.delete(group);
    }
}
