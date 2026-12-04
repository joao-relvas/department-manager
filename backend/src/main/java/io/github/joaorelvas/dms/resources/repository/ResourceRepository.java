package io.github.joaorelvas.dms.resources.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import io.github.joaorelvas.dms.resources.domain.Resource;

@Repository
public interface ResourceRepository extends JpaRepository<Resource, Long> {
    List<Resource> findByUcIdOrderByCreatedAtDesc(Long ucId);

    List<Resource> findByUcId(Long ucId);
}
