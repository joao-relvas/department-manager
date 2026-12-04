package io.github.joaorelvas.dms.evaluation.domain;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import io.github.joaorelvas.dms.revision.domain.RevisionRequest;

/**
 * Nota de um aluno numa avaliação. ORIGINAL é a nota da correção; REVISION é a
 * nota atribuída pelo regente após um pedido de revisão.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "evaluation_grades")
public class EvaluationGrade {
    public enum GradeType {
        ORIGINAL,
        REVISION
    }

    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne
    @JoinColumn(name = "evaluation_id")
    private Evaluation evaluation;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "grade")
    private Double grade;

    @Enumerated(EnumType.STRING)
    @Column(name = "grade_type")
    private GradeType gradeType = GradeType.ORIGINAL;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "comments", length = 2000)
    private String comments;

    @ManyToOne
    @JoinColumn(name = "revision_request_id")
    private RevisionRequest revisionRequest;

    @PrePersist
    private void prePersist() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }

    public static EvaluationGrade original(Evaluation evaluation, Long studentId, Double grade) {
        EvaluationGrade g = new EvaluationGrade();
        g.evaluation = evaluation;
        g.studentId = studentId;
        g.grade = grade;
        g.gradeType = GradeType.ORIGINAL;
        return g;
    }

    public static EvaluationGrade revision(Evaluation evaluation, Long studentId, Double grade, String comments,
            RevisionRequest request) {
        EvaluationGrade g = original(evaluation, studentId, grade);
        g.gradeType = GradeType.REVISION;
        g.comments = comments;
        g.revisionRequest = request;
        return g;
    }

    /** Igualdade por id; entidades ainda não persistidas só são iguais a si mesmas. */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof EvaluationGrade other)) return false;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return EvaluationGrade.class.hashCode();
    }
}
