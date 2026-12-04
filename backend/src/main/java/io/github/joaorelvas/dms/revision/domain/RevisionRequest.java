package io.github.joaorelvas.dms.revision.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import io.github.joaorelvas.dms.evaluation.domain.Evaluation;
import io.github.joaorelvas.dms.person.domain.Person;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "revision_requests")
@NoArgsConstructor
public class RevisionRequest {
    
    @Id
    @GeneratedValue
    private Long id;
    
    @ManyToOne
    @JoinColumn(name = "evaluation_id", nullable = false)
    private Evaluation evaluation;
    
    @ManyToOne
    @JoinColumn(name = "student_id", nullable = false)
    private Person student;
    
    @Column(name = "reason", length = 1000, nullable = false)
    private String reason;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private RevisionStatus status = RevisionStatus.PENDING;
    
    @Column(name = "original_grade")
    private Double originalGrade;
    
    @Column(name = "revised_grade")
    private Double revisedGrade;
    
    @Column(name = "created_at")
    private LocalDateTime createdAt;
    
    @Column(name = "approved_at")
    private LocalDateTime approvedAt;
    
    @Column(name = "completed_at")
    private LocalDateTime completedAt;
    
    @ManyToOne
    @JoinColumn(name = "approved_by_assistant_id")
    private Person approvedByAssistant;
    
    @ManyToOne
    @JoinColumn(name = "revised_by_teacher_id")
    private Person revisedByTeacher;
    
    @Column(name = "assistant_comments", length = 2000)
    private String assistantComments;
    
    @Column(name = "teacher_comments", length = 2000)
    private String teacherComments;
    
    public enum RevisionStatus {
        PENDING,              // Aguardando aprovação do assistente
        APPROVED_BY_ASSISTANT,// Aprovado pelo assistente, aguardando regente
        REJECTED,             // Rejeitado pelo assistente
        COMPLETED             // Revisão completada pelo regente
    }
    
    @PrePersist
    private void prePersist() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
    
    // Construtor para criação de nova revisão
    public RevisionRequest(Evaluation evaluation, Person student, String reason, Double originalGrade) {
        this.evaluation = evaluation;
        this.student = student;
        this.reason = reason;
        this.originalGrade = originalGrade;
        this.status = RevisionStatus.PENDING;
        this.createdAt = LocalDateTime.now();
    }

    /** Igualdade por id; entidades ainda não persistidas só são iguais a si mesmas. */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof RevisionRequest other)) return false;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return RevisionRequest.class.hashCode();
    }
}
