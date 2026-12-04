package io.github.joaorelvas.dms.notification.dto;

import java.time.LocalDateTime;

public record NotificationDto(
    Long id,
    String message,
    Long ucId,
    String ucName,
    LocalDateTime createdAt,
    Boolean isRead,
    Long evaluationId,
    String notificationType
) {}
