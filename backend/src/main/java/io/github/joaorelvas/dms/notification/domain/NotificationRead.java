package io.github.joaorelvas.dms.notification.domain;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Marca que uma pessoa leu uma notificação. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "notification_reads",
    uniqueConstraints = @UniqueConstraint(columnNames = { "notification_id", "person_id" }))
public class NotificationRead {
    @Id
    @GeneratedValue
    private Long id;

    @Column(name = "notification_id", nullable = false)
    private Long notificationId;

    @Column(name = "person_id", nullable = false)
    private Long personId;

    @Column(name = "read_at", nullable = false)
    private LocalDateTime readAt = LocalDateTime.now();

    public NotificationRead(Long notificationId, Long personId) {
        this.notificationId = notificationId;
        this.personId = personId;
    }
}
