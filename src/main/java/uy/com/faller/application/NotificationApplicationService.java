package uy.com.faller.application;

import org.springframework.transaction.annotation.Transactional;
import uy.com.faller.domain.model.Notification;
import uy.com.faller.domain.service.NotificationService;
import uy.com.faller.ports.in.CreateNotificationUseCase;
import uy.com.faller.ports.in.GetNotificationUseCase;

import java.util.Optional;
import java.util.UUID;

/**
 * Capa de aplicación: orquesta transacciones alrededor del dominio puro.
 */
public class NotificationApplicationService implements CreateNotificationUseCase, GetNotificationUseCase {

    private final NotificationService notificationService;

    public NotificationApplicationService(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Override
    @Transactional
    public Notification createNotification(Notification notification) {
        return notificationService.create(notification);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Notification> getById(UUID id) {
        return notificationService.findById(id);
    }
}
