package io.github.joaorelvas.dms.person.service;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.joaorelvas.dms.course.domain.Course;
import io.github.joaorelvas.dms.course.repository.CourseRepository;
import io.github.joaorelvas.dms.evaluation.domain.Evaluation;
import io.github.joaorelvas.dms.evaluation.dto.EvaluationWithGradeDto;
import io.github.joaorelvas.dms.evaluation.repository.EvaluationGroupMemberRepository;
import io.github.joaorelvas.dms.evaluation.repository.EvaluationRepository;
import io.github.joaorelvas.dms.evaluation.service.GradeService;
import io.github.joaorelvas.dms.exceptions.AppException;
import io.github.joaorelvas.dms.exceptions.ErrorMessage;
import io.github.joaorelvas.dms.person.domain.Person;
import io.github.joaorelvas.dms.person.domain.Person.PersonType;
import io.github.joaorelvas.dms.person.dto.PersonDto;
import io.github.joaorelvas.dms.person.repository.PersonRepository;
import io.github.joaorelvas.dms.person.repository.PersonUCRepository;
import io.github.joaorelvas.dms.revision.repository.RevisionRequestRepository;
import io.github.joaorelvas.dms.submission.repository.SubmissionRepository;
import io.github.joaorelvas.dms.testcorrection.repository.TestCorrectionRepository;
import io.github.joaorelvas.dms.uc.domain.UC;
import io.github.joaorelvas.dms.uc.repository.UCRepository;

@Service
@Transactional
public class PersonService {
	public static final int MIN_PASSWORD_LENGTH = 8;

	private final PersonRepository personRepository;
	private final PersonUCRepository personUCRepository;
	private final CourseRepository courseRepository;
	private final UCRepository ucRepository;
	private final EvaluationRepository evaluationRepository;
	private final EvaluationGroupMemberRepository groupMemberRepository;
	private final SubmissionRepository submissionRepository;
	private final TestCorrectionRepository testCorrectionRepository;
	private final RevisionRequestRepository revisionRepository;
	private final GradeService gradeService;
	private final PasswordEncoder passwordEncoder;

	public PersonService(PersonRepository personRepository, PersonUCRepository personUCRepository,
			CourseRepository courseRepository, UCRepository ucRepository, EvaluationRepository evaluationRepository,
			EvaluationGroupMemberRepository groupMemberRepository, SubmissionRepository submissionRepository,
			TestCorrectionRepository testCorrectionRepository, RevisionRequestRepository revisionRepository,
			GradeService gradeService, PasswordEncoder passwordEncoder) {
		this.personRepository = personRepository;
		this.personUCRepository = personUCRepository;
		this.courseRepository = courseRepository;
		this.ucRepository = ucRepository;
		this.evaluationRepository = evaluationRepository;
		this.groupMemberRepository = groupMemberRepository;
		this.submissionRepository = submissionRepository;
		this.testCorrectionRepository = testCorrectionRepository;
		this.revisionRepository = revisionRepository;
		this.gradeService = gradeService;
		this.passwordEncoder = passwordEncoder;
	}

	public Person fetchPersonOrThrow(Long id) {
		return personRepository.findById(id).orElseThrow(() -> new AppException(ErrorMessage.NO_SUCH_PERSON, id));
	}

	/** Aceita o nome do enum ou as etiquetas em português usadas no frontend antigo. */
	public static PersonType parseType(String type) {
		if (type == null) throw new AppException(ErrorMessage.INVALID_PERSON_TYPE, "(vazio)");
		return switch (type.trim()) {
			case "Professor Regente" -> PersonType.MAIN_TEACHER;
			case "Professor Assistente" -> PersonType.TEACHING_ASSISTANT;
			case "Aluno" -> PersonType.STUDENT;
			case "Administrador" -> PersonType.ADMINISTRATOR;
			default -> {
				try {
					yield PersonType.valueOf(type.trim().toUpperCase(Locale.ROOT));
				} catch (IllegalArgumentException e) {
					throw new AppException(ErrorMessage.INVALID_PERSON_TYPE, type);
				}
			}
		};
	}

	private static void validatePassword(String password) {
		if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
			throw new AppException(ErrorMessage.INVALID_REQUEST,
				"A password deve ter pelo menos " + MIN_PASSWORD_LENGTH + " caracteres.");
		}
		if (password.length() > 72) { // limite do BCrypt
			throw new AppException(ErrorMessage.INVALID_REQUEST, "A password não pode exceder 72 caracteres.");
		}
	}

	private static String clean(String s) {
		return s == null || s.isBlank() ? null : s.trim();
	}

	private Course resolveCourse(PersonType type, Course curso) {
		if (type != PersonType.STUDENT || curso == null || curso.getId() == null) return null;
		return courseRepository.findById(curso.getId())
			.orElseThrow(() -> new AppException(ErrorMessage.NO_SUCH_COURSE, curso.getId()));
	}

	private void validateBasics(PersonDto dto) {
		if (clean(dto.name()) == null) throw new AppException(ErrorMessage.PERSON_NAME_NOT_VALID);
		if (clean(dto.username()) == null || !dto.username().trim().matches("[A-Za-z0-9._-]{2,32}")) {
			throw new AppException(ErrorMessage.INVALID_REQUEST,
				"Identificador inválido (2–32 caracteres: letras, números, '.', '_' ou '-').");
		}
		String email = clean(dto.email());
		if (email != null && !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
			throw new AppException(ErrorMessage.INVALID_REQUEST, "Email inválido.");
		}
	}

	// ---- Consulta -------------------------------------------------------------

	@Transactional(readOnly = true)
	public List<PersonDto> getPeople(PersonType type) {
		List<Person> people = type == null ? personRepository.findAll() : personRepository.findByType(type);
		return people.stream()
			.sorted(Comparator.comparing(Person::getName, String.CASE_INSENSITIVE_ORDER))
			.map(PersonDto::new).toList();
	}

	@Transactional(readOnly = true)
	public PersonDto getPerson(Long id) {
		return new PersonDto(fetchPersonOrThrow(id));
	}

	// ---- Escrita --------------------------------------------------------------

	public PersonDto createPerson(PersonDto dto) {
		validateBasics(dto);
		validatePassword(dto.password());
		String username = dto.username().trim();
		if (personRepository.existsByUsernameIgnoreCase(username)) throw new AppException(ErrorMessage.PERSON_ALREADY_EXISTS, username);
		PersonType type = parseType(dto.type());
		Person p = new Person(dto.name().trim(), username, type, clean(dto.email()), resolveCourse(type, dto.curso()),
			passwordEncoder.encode(dto.password()));
		return new PersonDto(personRepository.save(p));
	}

	/** Atualiza campos; a password só muda se for enviada. Relações são preservadas. */
	public PersonDto updatePerson(Long id, PersonDto dto) {
		Person p = fetchPersonOrThrow(id);
		validateBasics(dto);
		String username = dto.username().trim();
		if (!username.equalsIgnoreCase(p.getUsername()) && personRepository.existsByUsernameIgnoreCase(username)) {
			throw new AppException(ErrorMessage.PERSON_ALREADY_EXISTS, username);
		}
		PersonType type = parseType(dto.type());
		if (type != p.getType() && hasRoleLinks(p)) {
			throw new AppException(ErrorMessage.CONFLICT,
				"Não é possível mudar o cargo de alguém associado a UCs. Remova primeiro as associações.");
		}
		p.setName(dto.name().trim());
		p.setUsername(username);
		p.setType(type);
		p.setEmail(clean(dto.email()));
		p.setCurso(resolveCourse(type, dto.curso()));
		if (dto.password() != null && !dto.password().isEmpty()) {
			validatePassword(dto.password());
			p.setPassword(passwordEncoder.encode(dto.password()));
		}
		return new PersonDto(p);
	}

	public void changeOwnPassword(Long id, String current, String next) {
		Person p = fetchPersonOrThrow(id);
		if (current == null || !passwordEncoder.matches(current, p.getPassword())) {
			throw new AppException(ErrorMessage.INVALID_REQUEST, "A password atual está incorreta.");
		}
		validatePassword(next);
		p.setPassword(passwordEncoder.encode(next));
	}

	private boolean hasRoleLinks(Person p) {
		return !p.getUnidadesCurriculares().isEmpty() || !p.getUcsRegente().isEmpty() || !p.getUcsAssist().isEmpty();
	}

	/**
	 * Remove uma pessoa. Recusa se existir histórico académico (entregas,
	 * correções, revisões) ou se for regente; inscrições, assistências e
	 * grupos são limpos automaticamente.
	 */
	public void deletePerson(Long id, Long actorId) {
		Person p = fetchPersonOrThrow(id);
		if (id.equals(actorId)) throw new AppException(ErrorMessage.CONFLICT, "Não pode remover a sua própria conta.");
		if (!p.getUcsRegente().isEmpty()) {
			throw new AppException(ErrorMessage.CONFLICT, "Esta pessoa é regente de UCs. Atribua outro regente primeiro.");
		}
		if (!submissionRepository.findByStudentId(id).isEmpty() || testCorrectionRepository.existsByStudent_Id(id)
				|| revisionRepository.existsByStudent_Id(id)) {
			throw new AppException(ErrorMessage.CONFLICT,
				"Esta pessoa tem entregas, correções ou revisões registadas e não pode ser removida.");
		}
		for (UC uc : List.copyOf(p.getUcsAssist())) {
			uc.getProfAssist().remove(p);
		}
		p.getUcsAssist().clear();
		personUCRepository.deleteAll(personUCRepository.findByPerson_Id(id));
		p.getUnidadesCurriculares().clear();
		groupMemberRepository.findByStudentId(id).forEach(m -> {
			m.getGroup().getMembers().remove(m);
		});
		personRepository.delete(p);
	}

	// ---- Notas ----------------------------------------------------------------

	@Transactional(readOnly = true)
	public List<EvaluationWithGradeDto> getEvaluationsWithGrades(Long studentId) {
		fetchPersonOrThrow(studentId);
		List<Long> ucIds = ucRepository.findEnrolledByPersonId(studentId).stream().map(UC::getId).toList();
		if (ucIds.isEmpty()) return List.of();
		return evaluationRepository.findByUcIdInOrderByDateTimeAsc(ucIds).stream()
			.map((Evaluation e) -> new EvaluationWithGradeDto(e, gradeService.gradeFor(e, studentId)))
			.toList();
	}

	@Transactional(readOnly = true)
	public Double ucAverage(Long studentId, Long ucId) {
		return gradeService.ucAverage(studentId, ucId);
	}

	@Transactional(readOnly = true)
	public Double overallAverage(Long studentId) {
		return gradeService.overallAverage(studentId, ucRepository.findEnrolledByPersonId(studentId));
	}
}
