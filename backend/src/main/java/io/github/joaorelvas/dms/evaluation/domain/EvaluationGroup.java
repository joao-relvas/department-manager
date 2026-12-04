package io.github.joaorelvas.dms.evaluation.domain;

import java.util.HashSet;
import java.util.Set;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "evaluation_groups")
public class EvaluationGroup {
    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "evaluation_id")
    private Evaluation evaluation;

    @Column(name = "group_name", nullable = false)
    private String groupName;

    @Column(name = "grade")
    private Double grade;

    @OneToMany(mappedBy = "group", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<EvaluationGroupMember> members = new HashSet<>();

    public boolean hasMember(Long studentId) {
        return members.stream().anyMatch(m -> m.getStudentId().equals(studentId));
    }

    /** Igualdade por id; entidades ainda não persistidas só são iguais a si mesmas. */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof EvaluationGroup other)) return false;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return EvaluationGroup.class.hashCode();
    }
}
