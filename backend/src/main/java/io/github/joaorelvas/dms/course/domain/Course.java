package io.github.joaorelvas.dms.course.domain;

import java.util.HashSet;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import io.github.joaorelvas.dms.uc.domain.UC;

@Getter
@Setter
@ToString(onlyExplicitlyIncluded = true)
@Entity
@Table(name = "courses")
public class Course {

    @Id
    @GeneratedValue
    @ToString.Include
    private Long id;

    @Column(name = "code", nullable = false, unique = true)
    @ToString.Include
    private String code;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "duration", nullable = false)
    private int duration;

    @JsonIgnore
    @ManyToMany(mappedBy = "cursos")
    private Set<UC> UCs = new HashSet<>();

    protected Course() {
    }

    public Course(String code, String name, int duration) {
        this.code = code;
        this.name = name;
        this.duration = duration;
    }

    /** Igualdade por id; entidades ainda não persistidas só são iguais a si mesmas. */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Course other)) return false;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Course.class.hashCode();
    }
}
