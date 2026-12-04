package io.github.joaorelvas.dms.person.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import io.github.joaorelvas.dms.person.domain.PersonUC;

public interface PersonUCRepository extends JpaRepository<PersonUC, Long> {

	List<PersonUC> findByPerson_Id(Long personId);

	List<PersonUC> findByUc_Id(Long ucId);

	Optional<PersonUC> findByUc_IdAndPerson_Id(Long ucId, Long personId);

	boolean existsByUc_IdAndPerson_Id(Long ucId, Long personId);

	@Query("SELECT COUNT(puc) FROM PersonUC puc WHERE puc.uc.id = :ucId")
	Integer countStudentsByUcId(@Param("ucId") Long ucId);

	@Query("SELECT puc.person.id FROM PersonUC puc WHERE puc.uc.id = :ucId")
	List<Long> findStudentIdsByUcId(@Param("ucId") Long ucId);

	/** O aluno está inscrito em alguma UC onde o docente é regente ou assistente? */
	@Query("""
			SELECT COUNT(puc) > 0 FROM PersonUC puc
			WHERE puc.person.id = :studentId
			  AND (puc.uc.profRegente.id = :teacherId
			       OR EXISTS (SELECT 1 FROM UC u JOIN u.profAssist a WHERE u = puc.uc AND a.id = :teacherId))
			""")
	boolean isTaughtBy(@Param("studentId") Long studentId, @Param("teacherId") Long teacherId);
}
