package io.github.joaorelvas.dms.uc.domain;

import java.util.HashSet;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import io.github.joaorelvas.dms.course.domain.Course;
import io.github.joaorelvas.dms.person.domain.Person;
import io.github.joaorelvas.dms.person.domain.PersonUC;

@Getter
@Setter
@ToString(onlyExplicitlyIncluded = true)
@Entity
@Table(name = "course units")
public class UC {
    @Id
    @GeneratedValue
    @ToString.Include
    private Long id;

    @Column(name = "code", nullable = false)
    @ToString.Include
    private String code;

    @Column(name = "name", nullable = false)
    @ToString.Include
    private String name;

    @Column(name = "semester", nullable = false)
    private Long semester;

    @Column(name = "ects", nullable = false)
    private Long ects;

    @JsonIgnore
    @OneToMany(mappedBy = "uc")
    private Set<PersonUC> students = new HashSet<>();

    @ManyToOne
    @JoinColumn(name = "idRegente")
    private Person profRegente;

    @ManyToMany
    @JoinTable(
        name = "uc assistants",
        joinColumns = @JoinColumn(name = "uc id"),
        inverseJoinColumns = @JoinColumn(name = "person id")
    )
    private Set<Person> profAssist = new HashSet<>();

    @JsonIgnore
    @ManyToMany(cascade = { CascadeType.PERSIST, CascadeType.MERGE })
    @JoinTable(
        name = "course_uc",
        joinColumns = @JoinColumn(name = "uc_id"),
        inverseJoinColumns = @JoinColumn(name = "course_id")
    )
    private Set<Course> cursos = new HashSet<>();

    protected UC() {
    }

    public UC(String code, String name, Long semester, Long ects) {
        this.code = code;
        this.name = name;
        this.semester = semester;
        this.ects = ects;
    }

    /** Igualdade por id; entidades ainda não persistidas só são iguais a si mesmas. */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof UC other)) return false;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return UC.class.hashCode();
    }
}
