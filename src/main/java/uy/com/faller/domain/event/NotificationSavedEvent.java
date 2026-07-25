package uy.com.faller.domain.event;

import uy.com.faller.domain.model.Priority;

import java.util.UUID;

/**
 * Evento interno emitido tras guardar una notificación.
 * Lleva la prioridad para que la publicación AMQP pueda etiquetar el mensaje sin releer la fila.
 */
public record NotificationSavedEvent(UUID notificationId, Priority priority) {
}
