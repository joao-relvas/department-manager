package io.github.joaorelvas.dms.evaluation.domain;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import io.github.joaorelvas.dms.uc.domain.UC;

@Getter
@Setter
@Entity
@Table(name = "evaluations")
public class Evaluation {

    public enum EvaluationType {
        PROJETO,
        TESTE
    }

    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "uc_id", nullable = false)
    private UC uc;

    @Column(name = "title", nullable = false)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false)
    private EvaluationType type;

    /** Data do teste / prazo de entrega do projeto (UTC). */
    @Column(name = "date_time")
    private LocalDateTime dateTime;

    /** Peso na nota final da UC, em percentagem. */
    @Column(name = "weight")
    private Double weight;

    @Column(name = "notes", length = 2000)
    private String notes;

    @OneToMany(mappedBy = "evaluation", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<EvaluationGrade> grades = new ArrayList<>();

    /** Igualdade por id; entidades ainda não persistidas só são iguais a si mesmas. */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Evaluation other)) return false;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Evaluation.class.hashCode();
    }
}
