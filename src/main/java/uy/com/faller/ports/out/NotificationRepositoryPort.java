package uy.com.faller.ports.out;

import uy.com.faller.domain.model.Notification;

import java.util.Optional;
import java.util.UUID;

/**
 * Puerto de salida para persistencia de notificaciones.
 */
public interface NotificationRepositoryPort {

    Notification save(Notification notification);

    Optional<Notification> findById(UUID id);
}
