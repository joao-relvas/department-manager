package io.github.joaorelvas.dms.uc.dto;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import io.github.joaorelvas.dms.course.domain.Course;
import io.github.joaorelvas.dms.person.domain.PersonUC;
import io.github.joaorelvas.dms.person.dto.PersonDto;
import io.github.joaorelvas.dms.uc.domain.UC;

/**
 * Representação de uma UC. A lista de alunos inscritos só é incluída para quem
 * é membro da UC (ou admin) — ver {@link #of(UC, boolean)}.
 */
public record UCDto(
    Long id,
    String code,
    String name,
    Long semester,
    Long ects,
    List<Course> cursos,
    PersonDto profRegente,
    List<PersonDto> profAssist,
    List<EnrollmentDto> students
) {
    /** Inscrição: o "id" é o da inscrição (usado para remover o aluno da UC). */
    public record EnrollmentDto(Long id, PersonDto person, Double grade, String status) {
        public EnrollmentDto(PersonUC puc) {
            this(puc.getId(), new PersonDto(puc.getPerson()), puc.getGrade(), puc.getStatus().name());
        }
    }

    public static UCDto of(UC uc, boolean includeStudents) {
        List<EnrollmentDto> students = null;
        if (includeStudents) {
            students = uc.getStudents().stream()
                .map(EnrollmentDto::new)
                .sorted(Comparator.comparing(e -> e.person().name(), String.CASE_INSENSITIVE_ORDER))
                .toList();
        }
        return new UCDto(
            uc.getId(),
            uc.getCode(),
            uc.getName(),
            uc.getSemester(),
            uc.getEcts(),
            new ArrayList<>(uc.getCursos()),
            uc.getProfRegente() != null ? new PersonDto(uc.getProfRegente()) : null,
            uc.getProfAssist().stream().map(PersonDto::new)
                .sorted(Comparator.comparing(PersonDto::name, String.CASE_INSENSITIVE_ORDER)).toList(),
            students
        );
    }
}
