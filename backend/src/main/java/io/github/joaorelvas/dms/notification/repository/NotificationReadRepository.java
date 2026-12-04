package io.github.joaorelvas.dms.notification.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import io.github.joaorelvas.dms.notification.domain.NotificationRead;

@Repository
public interface NotificationReadRepository extends JpaRepository<NotificationRead, Long> {

    @Query("SELECT r.notificationId FROM NotificationRead r WHERE r.personId = :personId AND r.notificationId IN :ids")
    List<Long> findReadIds(@Param("personId") Long personId, @Param("ids") Collection<Long> ids);

    boolean existsByNotificationIdAndPersonId(Long notificationId, Long personId);

    void deleteByNotificationIdIn(Collection<Long> ids);
}
