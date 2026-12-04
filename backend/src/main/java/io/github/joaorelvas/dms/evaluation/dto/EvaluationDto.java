package io.github.joaorelvas.dms.evaluation.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import io.github.joaorelvas.dms.evaluation.domain.Evaluation;

public record EvaluationDto(
    Long id,
    @NotBlank @Size(max = 200) String title,
    @NotNull Evaluation.EvaluationType type,
    @NotNull LocalDateTime dateTime,
    @NotNull @DecimalMin(value = "0", inclusive = false) @DecimalMax("100") Double weight,
    @Size(max = 2000) String notes,
    Long ucId,
    String ucCode,
    String ucName
) {
    public EvaluationDto(Evaluation e) {
        this(e.getId(), e.getTitle(), e.getType(), e.getDateTime(), e.getWeight(), e.getNotes(),
            e.getUc().getId(), e.getUc().getCode(), e.getUc().getName());
    }
}
