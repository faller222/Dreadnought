package uy.com.faller.domain.service;

import uy.com.faller.domain.model.Notification;
import uy.com.faller.domain.model.NotificationStatus;
import uy.com.faller.ports.out.ChannelProcessorResolverPort;
import uy.com.faller.ports.out.NotificationRepositoryPort;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Servicio de dominio puro para el despacho por canal y transiciones de estado terminal.
 * Sin transacciones, reintentos ni dependencias de frameworks.
 */
public class DispatchNotificationService {

    private final NotificationRepositoryPort repositoryPort;
    private final ChannelProcessorResolverPort channelProcessorResolverPort;

    public DispatchNotificationService(
            NotificationRepositoryPort repositoryPort,
            ChannelProcessorResolverPort channelProcessorResolverPort
    ) {
        this.repositoryPort = repositoryPort;
        this.channelProcessorResolverPort = channelProcessorResolverPort;
    }

    public Optional<Notification> findById(UUID notificationId) {
        return repositoryPort.findById(notificationId);
    }

    public void deliver(Notification notification) {
        channelProcessorResolverPort.resolve(notification.getChannel()).dispatch(notification);
    }

    public void markAsSent(UUID notificationId) {
        Notification notification = repositoryPort.findById(notificationId)
                .orElseThrow(() -> new IllegalStateException(
                        "Notificación no encontrada al marcar SENT: " + notificationId));

        if (notification.getStatus() == NotificationStatus.SENT) {
            return;
        }

        if (notification.getStatus() != NotificationStatus.PENDING) {
            throw new IllegalStateException(
                    "No se puede marcar SENT desde estado " + notification.getStatus()
                            + " para notificationId=" + notificationId);
        }

        repositoryPort.save(notification.withStatus(NotificationStatus.SENT));
    }

    public void markAsFailed(UUID notificationId, Exception ex) {
        Notification current = repositoryPort.findById(notificationId)
                .orElseThrow(() -> new IllegalStateException(
                        "Notificación no encontrada tras fallo de despacho: " + notificationId));

        if (current.getStatus() == NotificationStatus.SENT) {
            return;
        }

        repositoryPort.save(current.withFailure(describe(ex), Instant.now()));
    }

    private static String describe(Exception ex) {
        return ex.getMessage() != null && !ex.getMessage().isBlank()
                ? ex.getMessage()
                : ex.getClass().getSimpleName();
    }
}
