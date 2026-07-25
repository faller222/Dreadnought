package uy.com.faller.ports.out;

import uy.com.faller.domain.model.Priority;

import java.util.UUID;

/**
 * Puerto de salida para publicar el evento de notificación creada en el broker de mensajería.
 */
public interface NotificationMessageSenderPort {

    void sendNotificationCreated(UUID notificationId, Priority priority);
}
