package uy.com.faller.ports.out;

import uy.com.faller.domain.event.NotificationSavedEvent;

/**
 * Puerto de salida para publicar eventos de dominio hacia la capa de aplicación/infraestructura.
 */
public interface DomainEventPublisherPort {

    void publish(NotificationSavedEvent event);
}
