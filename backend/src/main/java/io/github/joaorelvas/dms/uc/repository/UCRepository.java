package io.github.joaorelvas.dms.uc.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import io.github.joaorelvas.dms.uc.domain.UC;

@Repository
public interface UCRepository extends JpaRepository<UC, Long> {

	boolean existsByIdAndProfRegente_Id(Long ucId, Long personId);

	boolean existsByIdAndProfAssist_Id(Long ucId, Long personId);

	List<UC> findByProfRegente_Id(Long personId);

	List<UC> findByProfAssist_Id(Long personId);

	@Query("SELECT puc.uc FROM PersonUC puc WHERE puc.person.id = :personId")
	List<UC> findEnrolledByPersonId(@Param("personId") Long personId);
}
