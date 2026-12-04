package io.github.joaorelvas.dms.testcorrection.domain;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import io.github.joaorelvas.dms.evaluation.domain.Evaluation;
import io.github.joaorelvas.dms.person.domain.Person;
import io.github.joaorelvas.dms.uc.domain.UC;

/** Correção de um teste: nota, comentários e (opcional) o PDF corrigido. */
@Getter
@Setter
@Entity
@Table(name = "test_corrections",
    uniqueConstraints = @UniqueConstraint(columnNames = { "student_id", "evaluation_id" }))
public class TestCorrection {
    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Person student;

    @ManyToOne(optional = false)
    @JoinColumn(name = "uc_id", nullable = false)
    private UC uc;

    @ManyToOne(optional = false)
    @JoinColumn(name = "evaluation_id", nullable = false)
    private Evaluation evaluation;

    @Column(name = "grade", nullable = false)
    private Double grade;

    @Column(name = "comments", columnDefinition = "TEXT")
    private String comments;

    /** Chave interna do PDF no armazenamento. */
    @Column(name = "corrected_pdf_path")
    private String correctedPdfPath;

    @Column(name = "corrected_pdf_name")
    private String correctedPdfName;

    @ManyToOne
    @JoinColumn(name = "corrected_by")
    private Person correctedBy;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    public void prePersist() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = LocalDateTime.now();
    }

    /** Igualdade por id; entidades ainda não persistidas só são iguais a si mesmas. */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TestCorrection other)) return false;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return TestCorrection.class.hashCode();
    }
}
