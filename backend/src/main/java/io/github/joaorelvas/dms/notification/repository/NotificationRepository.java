package io.github.joaorelvas.dms.notification.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import io.github.joaorelvas.dms.notification.domain.Notification;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    @Query("""
            SELECT n FROM Notification n
            WHERE n.ucId IN :ucIds AND n.destineType = :type
              AND (n.recipientId IS NULL OR n.recipientId = :personId)
            ORDER BY n.createdAt DESC, n.id DESC
            """)
    List<Notification> findForPerson(@Param("ucIds") Collection<Long> ucIds, @Param("type") String type,
            @Param("personId") Long personId, Pageable page);

    List<Notification> findByEvaluationId(Long evaluationId);
}
