package io.github.joaorelvas.dms.submission.domain;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/**
 * Entrega de um projeto. Entregas de grupo têm groupId preenchido e contam
 * para todos os membros; studentId é sempre quem fez o upload.
 */
@Getter
@Setter
@Entity
@Table(name = "submissions")
public class Submission {
    public static final String SUBMITTED = "SUBMITTED";
    public static final String LATE = "LATE";
    public static final String GRADED = "GRADED";

    @Id
    @GeneratedValue
    private Long id;

    /** Nome original do ficheiro (só para exibição). */
    @Column(nullable = false)
    private String fileName;

    /** Chave interna do ficheiro no armazenamento. */
    @Column(nullable = false)
    private String filePath;

    @Column
    private Long fileSize;

    @Column(nullable = false)
    private LocalDateTime submissionDateTime;

    @Column(nullable = false)
    private Long evaluationId;

    @Column(nullable = false)
    private Long studentId;

    @Column
    private Long groupId;

    @Column
    private String status;

    @Column
    private Double grade;

    @Column(length = 2000)
    private String comments;

    @Column
    private Long gradedBy;

    @Column
    private LocalDateTime gradedAt;

    /** Igualdade por id; entidades ainda não persistidas só são iguais a si mesmas. */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Submission other)) return false;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Submission.class.hashCode();
    }
}
