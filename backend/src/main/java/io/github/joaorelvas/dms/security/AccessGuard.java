package io.github.joaorelvas.dms.security;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import io.github.joaorelvas.dms.exceptions.AppException;
import io.github.joaorelvas.dms.exceptions.ErrorMessage;
import io.github.joaorelvas.dms.person.repository.PersonUCRepository;
import io.github.joaorelvas.dms.uc.repository.UCRepository;

/**
 * Regras de autorização centralizadas. Cada endpoint chama o método adequado
 * antes de ler ou alterar dados; o backend nunca confia em IDs de "ator"
 * enviados pelo cliente.
 */
@Component
@Transactional(readOnly = true)
public class AccessGuard {
	private final CurrentUser me;
	private final UCRepository ucRepository;
	private final PersonUCRepository personUCRepository;

	public AccessGuard(CurrentUser me, UCRepository ucRepository, PersonUCRepository personUCRepository) {
		this.me = me;
		this.ucRepository = ucRepository;
		this.personUCRepository = personUCRepository;
	}

	// ---- consultas -------------------------------------------------------

	public boolean isRegente(Long ucId) {
		return ucId != null && ucRepository.existsByIdAndProfRegente_Id(ucId, me.id());
	}

	public boolean isAssistant(Long ucId) {
		return ucId != null && ucRepository.existsByIdAndProfAssist_Id(ucId, me.id());
	}

	public boolean isStaff(Long ucId) {
		return isRegente(ucId) || isAssistant(ucId);
	}

	public boolean isEnrolled(Long ucId) {
		return ucId != null && personUCRepository.existsByUc_IdAndPerson_Id(ucId, me.id());
	}

	public boolean isMember(Long ucId) {
		return me.isAdmin() || isStaff(ucId) || isEnrolled(ucId);
	}

	public boolean isSelf(Long personId) {
		return personId != null && personId.equals(me.id());
	}

	/** O utilizador atual leciona (regente/assistente) alguma UC onde o aluno está inscrito. */
	public boolean teachesStudent(Long studentId) {
		return me.isTeacher() && personUCRepository.isTaughtBy(studentId, me.id());
	}

	// ---- verificações que lançam 403 --------------------------------------

	private static void check(boolean allowed) {
		if (!allowed) throw new AppException(ErrorMessage.ACCESS_DENIED);
	}

	public void requireAdmin() {
		check(me.isAdmin());
	}

	public void requireRegente(Long ucId) {
		check(isRegente(ucId));
	}

	public void requireStaff(Long ucId) {
		check(isStaff(ucId));
	}

	public void requireStaffOrAdmin(Long ucId) {
		check(me.isAdmin() || isStaff(ucId));
	}

	public void requireMember(Long ucId) {
		check(isMember(ucId));
	}

	public void requireSelf(Long personId) {
		check(isSelf(personId));
	}

	public void requireSelfOrAdmin(Long personId) {
		check(isSelf(personId) || me.isAdmin());
	}

	/** Dados académicos de um aluno: o próprio, um admin, ou um docente do aluno. */
	public void requireStudentAccess(Long studentId) {
		check(isSelf(studentId) || me.isAdmin() || teachesStudent(studentId));
	}
}
