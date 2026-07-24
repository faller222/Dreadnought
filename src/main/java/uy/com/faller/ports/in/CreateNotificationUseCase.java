package uy.com.faller.ports.in;

import uy.com.faller.domain.model.Notification;

/**
 * Puerto de entrada (Inbound Port) que define el caso de uso para la creación de una notificación.
 */
public interface CreateNotificationUseCase {
    
    /**
     * Ejecuta el proceso de creación y registro de una notificación en el sistema.
     *
     * @param notification Entidad de dominio con los datos de la notificación a crear
     * @return La notificación registrada con su estado inicializado
     */
    Notification createNotification(Notification notification);
}
