package uy.com.faller.application;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;
import uy.com.faller.domain.model.Notification;
import uy.com.faller.domain.service.NotificationService;
import uy.com.faller.ports.in.CreateNotificationUseCase;
import uy.com.faller.ports.in.GetNotificationUseCase;

import java.util.Optional;
import java.util.UUID;

import static net.logstash.logback.argument.StructuredArguments.kv;

/**
 * Capa de aplicación: transacciones y logging estructurado alrededor del dominio puro.
 */
public class NotificationApplicationService implements CreateNotificationUseCase, GetNotificationUseCase {

    private static final Logger log = LoggerFactory.getLogger(NotificationApplicationService.class);

    private final NotificationService notificationService;

    public NotificationApplicationService(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Override
    @Transactional
    public Notification createNotification(Notification notification) {
        Notification saved = notificationService.create(notification);
        log.info("Notificación persistida en estado PENDING",
                kv("notificationId", saved.getId()));
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Notification> getById(UUID id) {
        return notificationService.findById(id);
    }
}
