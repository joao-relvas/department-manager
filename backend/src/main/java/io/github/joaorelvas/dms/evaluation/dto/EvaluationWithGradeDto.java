package io.github.joaorelvas.dms.evaluation.dto;

import java.time.LocalDateTime;

import io.github.joaorelvas.dms.evaluation.domain.Evaluation;
import io.github.joaorelvas.dms.evaluation.service.GradeService.StudentGrade;

/** Avaliação vista por um aluno, com as suas notas. */
public record EvaluationWithGradeDto(
    Long id,
    String title,
    Evaluation.EvaluationType type,
    LocalDateTime dateTime,
    Double weight,
    String notes,
    Long ucId,
    String ucName,
    Double grade,
    Double originalGrade,
    Double revisionGrade
) {
    public EvaluationWithGradeDto(Evaluation e, StudentGrade g) {
        this(e.getId(), e.getTitle(), e.getType(), e.getDateTime(), e.getWeight(), e.getNotes(),
            e.getUc().getId(), e.getUc().getName(), g.finalGrade(), g.original(), g.revision());
    }
}
