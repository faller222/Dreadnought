package uy.com.faller.ports.in;

import java.util.UUID;

/**
 * Caso de uso de despacho: consume el evento de cola y entrega la notificación por su canal.
 */
public interface DispatchNotificationUseCase {

    void dispatch(UUID notificationId);
}
