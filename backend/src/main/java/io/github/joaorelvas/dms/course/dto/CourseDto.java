package io.github.joaorelvas.dms.course.dto;

import java.util.Comparator;
import java.util.List;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import io.github.joaorelvas.dms.course.domain.Course;
import io.github.joaorelvas.dms.uc.domain.UC;

/** "ucs" é devolvido nas respostas; "ucIds" é usado na entrada. */
public record CourseDto(
    Long id,
    @NotBlank String code,
    @NotBlank String name,
    @NotNull @Min(1) @Max(10) Integer duration,
    List<UCSummary> ucs,
    List<Long> ucIds
) {
    public record UCSummary(Long id, String code, String name) {
        UCSummary(UC uc) {
            this(uc.getId(), uc.getCode(), uc.getName());
        }
    }

    public CourseDto(Course course) {
        this(
            course.getId(),
            course.getCode(),
            course.getName(),
            course.getDuration(),
            course.getUCs().stream().map(UCSummary::new)
                .sorted(Comparator.comparing(UCSummary::code, String.CASE_INSENSITIVE_ORDER)).toList(),
            null
        );
    }
}
