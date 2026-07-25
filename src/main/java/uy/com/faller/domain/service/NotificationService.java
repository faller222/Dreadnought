package uy.com.faller.domain.service;

import uy.com.faller.domain.event.NotificationSavedEvent;
import uy.com.faller.domain.model.Notification;
import uy.com.faller.ports.out.DomainEventPublisherPort;
import uy.com.faller.ports.out.NotificationRepositoryPort;

import java.util.Optional;
import java.util.UUID;

/**
 * Servicio de dominio puro para creación y consulta de notificaciones.
 * Sin dependencias de frameworks: solo puertos de salida.
 */
public class NotificationService {

    private final NotificationRepositoryPort repositoryPort;
    private final DomainEventPublisherPort eventPublisherPort;

    public NotificationService(
            NotificationRepositoryPort repositoryPort,
            DomainEventPublisherPort eventPublisherPort
    ) {
        this.repositoryPort = repositoryPort;
        this.eventPublisherPort = eventPublisherPort;
    }

    public Notification create(Notification notification) {
        Notification savedNotification = repositoryPort.save(notification);
        eventPublisherPort.publish(new NotificationSavedEvent(
                savedNotification.getId(),
                savedNotification.getPriority()
        ));
        return savedNotification;
    }

    public Optional<Notification> findById(UUID id) {
        return repositoryPort.findById(id);
    }
}
