package io.github.joaorelvas.dms.resources;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import io.github.joaorelvas.dms.resources.domain.Resource;
import io.github.joaorelvas.dms.resources.dto.ResourceDto;
import io.github.joaorelvas.dms.resources.service.ResourceService;
import io.github.joaorelvas.dms.security.AccessGuard;
import io.github.joaorelvas.dms.security.CurrentUser;
import io.github.joaorelvas.dms.storage.StorageService;

@RestController
public class ResourceController {
    private final ResourceService resourceService;
    private final StorageService storage;
    private final AccessGuard access;
    private final CurrentUser me;

    public ResourceController(ResourceService resourceService, StorageService storage, AccessGuard access,
            CurrentUser me) {
        this.resourceService = resourceService;
        this.storage = storage;
        this.access = access;
        this.me = me;
    }

    public record RenameRequest(String title) {}

    @GetMapping("/ucs/{ucId}/resources")
    public List<ResourceDto> byUc(@PathVariable Long ucId) {
        access.requireMember(ucId);
        return resourceService.byUc(ucId);
    }

    @PostMapping("/ucs/{ucId}/resources")
    public ResourceDto create(@PathVariable Long ucId, @RequestParam("title") String title,
            @RequestParam("file") MultipartFile file) {
        access.requireStaff(ucId);
        return resourceService.create(ucId, title, file, me.id());
    }

    @GetMapping("/resources/{id}/download")
    public ResponseEntity<org.springframework.core.io.Resource> download(@PathVariable Long id) {
        Resource r = resourceService.fetchOrThrow(id);
        access.requireMember(r.getUcId());
        return storage.download(r.getResource(), r.getFileName() != null ? r.getFileName() : r.getTitle());
    }

    @PutMapping("/resources/{id}")
    public ResourceDto rename(@PathVariable Long id, @RequestBody RenameRequest req) {
        Resource r = resourceService.fetchOrThrow(id);
        access.requireStaff(r.getUcId());
        return resourceService.rename(r, req.title());
    }

    @DeleteMapping("/resources/{id}")
    public void delete(@PathVariable Long id) {
        Resource r = resourceService.fetchOrThrow(id);
        access.requireStaff(r.getUcId());
        resourceService.delete(r);
    }
}
