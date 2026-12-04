package io.github.joaorelvas.dms.course.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.joaorelvas.dms.course.domain.Course;
import io.github.joaorelvas.dms.course.dto.CourseDto;
import io.github.joaorelvas.dms.course.repository.CourseRepository;
import io.github.joaorelvas.dms.exceptions.AppException;
import io.github.joaorelvas.dms.exceptions.ErrorMessage;
import io.github.joaorelvas.dms.person.repository.PersonRepository;
import io.github.joaorelvas.dms.uc.domain.UC;
import io.github.joaorelvas.dms.uc.repository.UCRepository;

@Service
@Transactional
public class CourseService {
    private final CourseRepository courseRepository;
    private final UCRepository ucRepository;
    private final PersonRepository personRepository;

    public CourseService(CourseRepository courseRepository, UCRepository ucRepository, PersonRepository personRepository) {
        this.courseRepository = courseRepository;
        this.ucRepository = ucRepository;
        this.personRepository = personRepository;
    }

    private Course fetchCourseOrThrow(Long id) {
        return courseRepository.findById(id)
            .orElseThrow(() -> new AppException(ErrorMessage.NO_SUCH_COURSE, id));
    }

    @Transactional(readOnly = true)
    public List<CourseDto> getCourses() {
        return courseRepository.findAll().stream()
            .sorted(Comparator.comparing(Course::getCode, String.CASE_INSENSITIVE_ORDER))
            .map(CourseDto::new)
            .toList();
    }

    @Transactional(readOnly = true)
    public CourseDto getCourse(Long id) {
        return new CourseDto(fetchCourseOrThrow(id));
    }

    public CourseDto saveCourse(Long id, CourseDto dto) {
        String code = dto.code().trim();
        boolean duplicate = id == null
            ? courseRepository.existsByCodeIgnoreCase(code)
            : courseRepository.existsByCodeIgnoreCaseAndIdNot(code, id);
        if (duplicate) throw new AppException(ErrorMessage.COURSE_ALREADY_EXISTS, code);

        Course course = id == null ? new Course(code, dto.name().trim(), dto.duration()) : fetchCourseOrThrow(id);
        course.setCode(code);
        course.setName(dto.name().trim());
        course.setDuration(dto.duration());
        course = courseRepository.save(course);

        // A relação é gerida pelo lado da UC (UC.cursos): sincronizar ambos os lados.
        Set<UC> wanted = new HashSet<>(dto.ucIds() == null ? List.of() : ucRepository.findAllById(dto.ucIds()));
        for (UC uc : new ArrayList<>(course.getUCs())) {
            if (!wanted.contains(uc)) {
                uc.getCursos().remove(course);
                course.getUCs().remove(uc);
            }
        }
        for (UC uc : wanted) {
            uc.getCursos().add(course);
            course.getUCs().add(uc);
        }
        return new CourseDto(course);
    }

    public void deleteCourse(Long id) {
        Course course = fetchCourseOrThrow(id);
        for (UC uc : new ArrayList<>(course.getUCs())) {
            uc.getCursos().remove(course);
        }
        course.getUCs().clear();
        personRepository.findByCurso_Id(id).forEach(p -> p.setCurso(null));
        courseRepository.delete(course);
    }
}
