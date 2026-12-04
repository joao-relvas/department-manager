package io.github.joaorelvas.dms.person.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import io.github.joaorelvas.dms.person.domain.Person;
import io.github.joaorelvas.dms.person.domain.Person.PersonType;

@Repository
public interface PersonRepository extends JpaRepository<Person, Long> {
	Optional<Person> findByUsernameIgnoreCase(String username);

	boolean existsByUsernameIgnoreCase(String username);

	List<Person> findByType(PersonType type);

	List<Person> findByCurso_Id(Long courseId);
}
