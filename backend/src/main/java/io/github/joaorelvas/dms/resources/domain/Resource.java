package io.github.joaorelvas.dms.resources.domain;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/** Material de apoio de uma UC (slides, enunciados, ...). */
@Getter
@Setter
@Entity
@Table(name = "resources")
public class Resource {
    @Id
    @GeneratedValue
    private Long id;

    /** Chave interna do ficheiro no armazenamento. */
    @Column(name = "resource", nullable = false)
    private String resource;

    @Column(name = "file_name")
    private String fileName;

    @Column(name = "file_size")
    private Long fileSize;

    @Column(name = "uc_id", nullable = false)
    private Long ucId;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "uploaded_by")
    private Long uploadedBy;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    void prePersist() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }

    /** Igualdade por id; entidades ainda não persistidas só são iguais a si mesmas. */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Resource other)) return false;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Resource.class.hashCode();
    }
}
