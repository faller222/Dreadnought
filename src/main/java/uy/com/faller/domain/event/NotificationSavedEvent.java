package uy.com.faller.domain.event;

import java.util.UUID;

/**
 * Evento interno de la aplicación emitido tras guardar exitosamente una notificación en persistencia.
 * Utilizado para coordinar de forma desacoplada la publicación del evento en sistemas externos.
 */
public record NotificationSavedEvent(UUID notificationId) {
}
