package io.github.joaorelvas.dms.resources.dto;

import java.time.LocalDateTime;

import io.github.joaorelvas.dms.resources.domain.Resource;

public record ResourceDto(Long id, String title, Long ucId, String fileName, Long fileSize, LocalDateTime createdAt) {
    public ResourceDto(Resource r) {
        this(r.getId(), r.getTitle(), r.getUcId(), r.getFileName(), r.getFileSize(), r.getCreatedAt());
    }
}
