package io.github.joaorelvas.dms.resources.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import io.github.joaorelvas.dms.exceptions.AppException;
import io.github.joaorelvas.dms.exceptions.ErrorMessage;
import io.github.joaorelvas.dms.resources.domain.Resource;
import io.github.joaorelvas.dms.resources.dto.ResourceDto;
import io.github.joaorelvas.dms.resources.repository.ResourceRepository;
import io.github.joaorelvas.dms.storage.StorageService;
import io.github.joaorelvas.dms.storage.StorageService.Category;
import io.github.joaorelvas.dms.storage.StorageService.StoredFile;

@Service
@Transactional
public class ResourceService {
    private final ResourceRepository resourceRepository;
    private final StorageService storage;

    public ResourceService(ResourceRepository resourceRepository, StorageService storage) {
        this.resourceRepository = resourceRepository;
        this.storage = storage;
    }

    public Resource fetchOrThrow(Long id) {
        return resourceRepository.findById(id).orElseThrow(() -> new AppException(ErrorMessage.NO_SUCH_RESOURCE, id));
    }

    @Transactional(readOnly = true)
    public List<ResourceDto> byUc(Long ucId) {
        return resourceRepository.findByUcIdOrderByCreatedAtDesc(ucId).stream().map(ResourceDto::new).toList();
    }

    public ResourceDto create(Long ucId, String title, MultipartFile file, Long uploaderId) {
        if (title == null || title.isBlank()) throw new AppException(ErrorMessage.INVALID_REQUEST, "Indique um título.");
        if (title.length() > 200) throw new AppException(ErrorMessage.INVALID_REQUEST, "Título demasiado longo.");
        StoredFile stored = storage.store(file, Category.RESOURCE);
        Resource r = new Resource();
        r.setTitle(title.trim());
        r.setUcId(ucId);
        r.setResource(stored.storageKey());
        r.setFileName(stored.originalName());
        r.setFileSize(stored.size());
        r.setUploadedBy(uploaderId);
        return new ResourceDto(resourceRepository.save(r));
    }

    public ResourceDto rename(Resource r, String title) {
        if (title == null || title.isBlank()) throw new AppException(ErrorMessage.INVALID_REQUEST, "Indique um título.");
        r.setTitle(title.trim());
        return new ResourceDto(r);
    }

    public void delete(Resource r) {
        storage.delete(r.getResource());
        resourceRepository.delete(r);
    }
}
