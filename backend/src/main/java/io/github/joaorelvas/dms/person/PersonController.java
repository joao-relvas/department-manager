package io.github.joaorelvas.dms.person;

import java.util.List;

import org.springframework.web.bind.annotation.*;

import io.github.joaorelvas.dms.evaluation.dto.EvaluationWithGradeDto;
import io.github.joaorelvas.dms.person.domain.Person.PersonType;
import io.github.joaorelvas.dms.person.dto.PersonDto;
import io.github.joaorelvas.dms.person.service.PersonService;
import io.github.joaorelvas.dms.security.AccessGuard;
import io.github.joaorelvas.dms.security.CurrentUser;
import io.github.joaorelvas.dms.uc.dto.UCDto;
import io.github.joaorelvas.dms.uc.service.UCService;

@RestController
public class PersonController {
	private final PersonService personService;
	private final UCService ucService;
	private final AccessGuard access;
	private final CurrentUser me;

	public PersonController(PersonService personService, UCService ucService, AccessGuard access, CurrentUser me) {
		this.personService = personService;
		this.ucService = ucService;
		this.access = access;
		this.me = me;
	}

	public record PasswordChange(String currentPassword, String newPassword) {}

	public record Average(Double average) {}

	/**
	 * Lista de pessoas: admins veem todos; regentes podem listar (para inscrever
	 * alunos e escolher assistentes). Filtro opcional ?type=STUDENT.
	 */
	@GetMapping("/people")
	public List<PersonDto> getPeople(@RequestParam(required = false) String type) {
		if (!me.isAdmin() && me.role() != PersonType.MAIN_TEACHER) access.requireAdmin();
		return personService.getPeople(type == null || type.isBlank() ? null : PersonService.parseType(type));
	}

	@PostMapping("/people")
	public PersonDto createPerson(@RequestBody PersonDto dto) {
		access.requireAdmin();
		return personService.createPerson(dto);
	}

	@GetMapping("/people/{id}")
	public PersonDto getPerson(@PathVariable Long id) {
		access.requireStudentAccess(id);
		return personService.getPerson(id);
	}

	@PutMapping("/people/{id}")
	public PersonDto updatePerson(@PathVariable Long id, @RequestBody PersonDto dto) {
		access.requireAdmin();
		return personService.updatePerson(id, dto);
	}

	@DeleteMapping("/people/{id}")
	public void deletePerson(@PathVariable Long id) {
		access.requireAdmin();
		personService.deletePerson(id, me.id());
	}

	@PutMapping("/me/password")
	public void changePassword(@RequestBody PasswordChange req) {
		personService.changeOwnPassword(me.id(), req.currentPassword(), req.newPassword());
	}

	@GetMapping("/people/{id}/ucs")
	public List<UCDto> getUCsOfPerson(@PathVariable Long id) {
		access.requireStudentAccess(id);
		return ucService.getUCsOf(id);
	}

	@GetMapping("/people/{id}/evaluations-with-grades")
	public List<EvaluationWithGradeDto> getEvaluationsWithGrades(@PathVariable Long id) {
		access.requireStudentAccess(id);
		return personService.getEvaluationsWithGrades(id);
	}

	@GetMapping("/people/{id}/average")
	public Average getStudentAverage(@PathVariable Long id) {
		access.requireStudentAccess(id);
		return new Average(personService.overallAverage(id));
	}

	@GetMapping("/people/{id}/uc/{ucId}/average")
	public Average getStudentUCAverage(@PathVariable Long id, @PathVariable Long ucId) {
		access.requireStudentAccess(id);
		return new Average(personService.ucAverage(id, ucId));
	}
}
