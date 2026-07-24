package uy.com.faller.ports.in;

import uy.com.faller.domain.model.Notification;

import java.util.Optional;
import java.util.UUID;

/**
 * Puerto de entrada para consultar una notificación por su identificador.
 */
public interface GetNotificationUseCase {

    /**
     * Obtiene una notificación persistida para consultar su estado de procesamiento.
     *
     * @param id identificador de la notificación
     * @return la notificación si existe
     */
    Optional<Notification> getById(UUID id);
}
