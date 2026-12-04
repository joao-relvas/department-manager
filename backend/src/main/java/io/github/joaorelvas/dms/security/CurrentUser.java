package io.github.joaorelvas.dms.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import io.github.joaorelvas.dms.exceptions.AppException;
import io.github.joaorelvas.dms.exceptions.ErrorMessage;
import io.github.joaorelvas.dms.person.domain.Person.PersonType;

/** Acesso à identidade do utilizador autenticado (extraída do JWT). */
@Component
public class CurrentUser {

	private Jwt jwt() {
		Authentication auth = SecurityContextHolder.getContext().getAuthentication();
		if (auth == null || !(auth.getPrincipal() instanceof Jwt jwt)) {
			throw new AppException(ErrorMessage.ACCESS_DENIED);
		}
		return jwt;
	}

	public Long id() {
		return Long.valueOf(jwt().getSubject());
	}

	public PersonType role() {
		return PersonType.valueOf(jwt().getClaimAsString(SecurityConfig.ROLE_CLAIM));
	}

	public boolean isAdmin() {
		return role() == PersonType.ADMINISTRATOR;
	}

	public boolean isStudent() {
		return role() == PersonType.STUDENT;
	}

	public boolean isTeacher() {
		PersonType r = role();
		return r == PersonType.MAIN_TEACHER || r == PersonType.TEACHING_ASSISTANT;
	}
}
