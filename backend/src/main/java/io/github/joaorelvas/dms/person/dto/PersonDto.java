package io.github.joaorelvas.dms.person.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import io.github.joaorelvas.dms.course.domain.Course;
import io.github.joaorelvas.dms.person.domain.Person;

/**
 * DTO de pessoa. A password só é aceite na entrada (criação/edição) e nunca
 * é devolvida nas respostas.
 */
public record PersonDto(
		Long id,
		String name,
		String username,
		String type,
		String email,
		Course curso,
		@JsonProperty(access = JsonProperty.Access.WRITE_ONLY) String password) {

	public PersonDto(Person person) {
		this(person.getId(), person.getName(), person.getUsername(), person.getType().name(),
				person.getEmail(), person.getCurso(), null);
	}
}
