package io.github.joaorelvas.dms.notification.domain;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/**
 * Notificação dirigida a um papel (destineType) numa UC, opcionalmente a uma
 * pessoa específica (recipientId). O estado "lida" é por utilizador — ver
 * {@link NotificationRead}.
 */
@Getter
@Setter
@Entity
@Table(name = "notifications", indexes = @Index(columnList = "uc_id, destine_type"))
public class Notification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "message", nullable = false, length = 500)
    private String message;

    @Column(name = "uc_id")
    private Long ucId;

    /** STUDENT, MAIN_TEACHER ou TEACHING_ASSISTANT. */
    @Column(name = "destine_type", nullable = false, length = 50)
    private String destineType;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    /** Coluna legada (estado global); mantida só por compatibilidade com dados antigos. */
    @Column(name = "is_read", nullable = false)
    private Boolean isRead = false;

    @Column(name = "recipient_id")
    private Long recipientId;

    @Column(name = "evaluation_id")
    private Long evaluationId;

    @Column(name = "notification_type", length = 50)
    private String notificationType;

    @PrePersist
    public void prePersist() {
        if (createdAt == null) createdAt = LocalDateTime.now();
        if (isRead == null) isRead = false;
    }

    /** Igualdade por id; entidades ainda não persistidas só são iguais a si mesmas. */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Notification other)) return false;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Notification.class.hashCode();
    }
}
