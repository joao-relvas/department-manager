package io.github.joaorelvas.dms.evaluation.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "evaluation_group_members")
public class EvaluationGroupMember {
    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "group_id")
    private EvaluationGroup group;

    /** ID da pessoa (aluno). */
    @Column(name = "student_id", nullable = false)
    private Long studentId;

    /** Igualdade por id; entidades ainda não persistidas só são iguais a si mesmas. */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof EvaluationGroupMember other)) return false;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return EvaluationGroupMember.class.hashCode();
    }
}
