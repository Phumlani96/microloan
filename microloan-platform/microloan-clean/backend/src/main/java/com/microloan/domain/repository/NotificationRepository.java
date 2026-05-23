package com.microloan.domain.repository;
import com.microloan.domain.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.*;
@Repository
public interface NotificationRepository extends JpaRepository<Notification, UUID> {
    List<Notification> findByUserIdOrderBySentAtDesc(UUID userId);
    List<Notification> findByUserIdAndReadFalse(UUID userId);
    long countByUserIdAndReadFalse(UUID userId);
}
