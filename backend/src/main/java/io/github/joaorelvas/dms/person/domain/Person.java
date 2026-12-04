package io.github.joaorelvas.dms.person.domain;

import java.util.HashSet;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import io.github.joaorelvas.dms.course.domain.Course;
import io.github.joaorelvas.dms.uc.domain.UC;

@Getter
@Setter
@ToString(onlyExplicitlyIncluded = true)
@Entity
@Table(name = "people")
public class Person {

	public enum PersonType {
		ADMINISTRATOR,
		MAIN_TEACHER,
		TEACHING_ASSISTANT,
		STUDENT
	}

	@Id
	@GeneratedValue
	@ToString.Include
	private Long id;

	@Column(name = "name", nullable = false)
	@ToString.Include
	private String name;

	@Column(name = "username", unique = true, nullable = false)
	@ToString.Include
	private String username;

	@Column(name = "type", nullable = false)
	@Enumerated(EnumType.STRING)
	private PersonType type;

	@Column(name = "email")
	private String email;

	@ManyToOne
	@JoinColumn(name = "curso")
	private Course curso;

	/** Hash BCrypt — nunca é serializado. */
	@JsonIgnore
	@Column(name = "password", nullable = false)
	private String password;

	@JsonIgnore
	@OneToMany(mappedBy = "person")
	private Set<PersonUC> unidadesCurriculares = new HashSet<>();

	@JsonIgnore
	@OneToMany(mappedBy = "profRegente")
	private Set<UC> ucsRegente = new HashSet<>();

	@JsonIgnore
	@ManyToMany(mappedBy = "profAssist")
	private Set<UC> ucsAssist = new HashSet<>();

	protected Person() {
	}

	public Person(String name, String username, PersonType type, String email, Course curso, String passwordHash) {
		this.name = name;
		this.username = username;
		this.type = type;
		this.email = email;
		this.curso = curso;
		this.password = passwordHash;
	}

	/** Igualdade por id; entidades ainda não persistidas só são iguais a si mesmas. */
	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (!(o instanceof Person other)) return false;
		return id != null && id.equals(other.id);
	}

	@Override
	public int hashCode() {
		return Person.class.hashCode();
	}
}
