package io.github.joaorelvas.dms.person.domain;

import com.fasterxml.jackson.annotation.JsonBackReference;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import io.github.joaorelvas.dms.uc.domain.UC;

/** Inscrição de um aluno numa UC. */
@Getter
@Setter
@Entity
@Table(name = "person_uc", uniqueConstraints = @UniqueConstraint(columnNames = { "person_id", "uc_id" }))
public class PersonUC {
	public enum Status {
		INSCRITO,
		APROVADO,
		REPROVADO
	}

	@Id
	@GeneratedValue
	private Long id;

	@ManyToOne(optional = false)
	@JoinColumn(name = "person_id")
	private Person person;

	@ManyToOne(optional = false)
	@JoinColumn(name = "uc_id")
	@JsonBackReference
	private UC uc;

	@Column(name = "grade")
	private Double grade;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false)
	private Status status = Status.INSCRITO;

	/** Igualdade por id; entidades ainda não persistidas só são iguais a si mesmas. */
	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (!(o instanceof PersonUC other)) return false;
		return id != null && id.equals(other.id);
	}

	@Override
	public int hashCode() {
		return PersonUC.class.hashCode();
	}
}
