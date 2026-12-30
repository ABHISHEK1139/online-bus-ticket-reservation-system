package com.klu.busreservation.notification.repository;

import com.klu.busreservation.notification.model.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    boolean existsByEventKey(String eventKey);

    List<Notification> findByUserIdOrderByCreatedAtDesc(Long userId);
}
