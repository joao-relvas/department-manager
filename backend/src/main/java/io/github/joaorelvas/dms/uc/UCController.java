package io.github.joaorelvas.dms.uc;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import io.github.joaorelvas.dms.person.dto.PersonDto;
import io.github.joaorelvas.dms.security.AccessGuard;
import io.github.joaorelvas.dms.uc.dto.UCDto;
import io.github.joaorelvas.dms.uc.service.UCService;

@RestController
public class UCController {
    private final UCService ucService;
    private final AccessGuard access;

    public UCController(UCService ucService, AccessGuard access) {
        this.ucService = ucService;
        this.access = access;
    }

    public record UCRequest(
        @NotBlank String code,
        @NotBlank String name,
        @NotNull @Min(1) Long semester,
        @NotNull @Min(1) Long ects) {}

    /** Catálogo de UCs (sem lista de alunos). */
    @GetMapping("/ucs")
    public List<UCDto> getUCs() {
        return ucService.getUCs();
    }

    /** UCs do utilizador autenticado (inscrito, regente ou assistente; admin vê todas). */
    @GetMapping("/me/ucs")
    public List<UCDto> getMyUCs() {
        return ucService.getMyUCs();
    }

    @GetMapping("/ucs/{id}")
    public UCDto getUC(@PathVariable Long id) {
        return ucService.getUC(id, access.isMember(id));
    }

    @PostMapping("/ucs")
    public UCDto createUC(@Valid @RequestBody UCRequest req) {
        access.requireAdmin();
        return ucService.createUC(req);
    }

    @PutMapping("/ucs/{id}")
    public UCDto updateUC(@PathVariable Long id, @Valid @RequestBody UCRequest req) {
        access.requireAdmin();
        return ucService.updateUC(id, req);
    }

    @DeleteMapping("/ucs/{id}")
    public void deleteUC(@PathVariable Long id) {
        access.requireAdmin();
        ucService.deleteUC(id);
    }

    @PutMapping("/ucs/{id}/regente")
    public UCDto associateRegente(@PathVariable Long id, @RequestBody Map<String, Long> body) {
        access.requireAdmin();
        return ucService.associateRegente(id, body.get("regenteId"));
    }

    @PutMapping("/ucs/{id}/assistant")
    public UCDto associateAssistant(@PathVariable Long id, @RequestBody Map<String, Long> body) {
        access.requireRegente(id);
        return ucService.associateAssistant(id, body.get("assistantId"));
    }

    @DeleteMapping("/ucs/{id}/assistant/{assistantId}")
    public UCDto removeAssistant(@PathVariable Long id, @PathVariable Long assistantId) {
        access.requireRegente(id);
        return ucService.removeAssistant(id, assistantId);
    }

    @PostMapping("/ucs/{id}/students")
    public UCDto enrollStudents(@PathVariable Long id, @RequestBody List<Long> studentIds) {
        access.requireRegente(id);
        return ucService.enrollStudents(id, studentIds);
    }

    @DeleteMapping("/ucs/{ucId}/students/{enrollmentId}")
    public UCDto removeStudent(@PathVariable Long ucId, @PathVariable Long enrollmentId) {
        access.requireRegente(ucId);
        return ucService.removeStudent(ucId, enrollmentId);
    }

    @GetMapping("/ucs/{ucId}/students")
    public List<PersonDto> getStudentsByUC(@PathVariable Long ucId) {
        access.requireStaffOrAdmin(ucId);
        return ucService.getStudentsByUC(ucId);
    }
}
