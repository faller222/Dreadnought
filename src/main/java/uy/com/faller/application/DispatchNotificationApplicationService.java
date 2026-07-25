package uy.com.faller.application;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Recover;
import org.springframework.retry.annotation.Retryable;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import uy.com.faller.domain.model.Notification;
import uy.com.faller.domain.model.NotificationStatus;
import uy.com.faller.domain.service.DispatchNotificationService;
import uy.com.faller.ports.in.DispatchNotificationUseCase;

import java.util.UUID;

import static net.logstash.logback.argument.StructuredArguments.kv;

/**
 * Capa de aplicación para despacho: reintentos, transacciones {@code REQUIRES_NEW}
 * y logging estructurado. El dominio permanece libre de Spring.
 */
public class DispatchNotificationApplicationService implements DispatchNotificationUseCase {

    private static final Logger log = LoggerFactory.getLogger(DispatchNotificationApplicationService.class);

    private final DispatchNotificationService dispatchNotificationService;
    private final ObjectProvider<DispatchNotificationApplicationService> self;

    public DispatchNotificationApplicationService(
            DispatchNotificationService dispatchNotificationService,
            ObjectProvider<DispatchNotificationApplicationService> self
    ) {
        this.dispatchNotificationService = dispatchNotificationService;
        this.self = self;
    }

    @Override
    public void dispatch(UUID notificationId) {
        Notification notification = dispatchNotificationService.findById(notificationId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Notificación no encontrada para despacho: " + notificationId));

        if (notification.getStatus() != NotificationStatus.PENDING) {
            log.info("Despacho omitido: estado no procesable",
                    kv("notificationId", notificationId),
                    kv("status", notification.getStatus()));
            return;
        }

        log.info("Iniciando despacho por canal",
                kv("notificationId", notificationId),
                kv("channel", notification.getChannel()));

        self.getObject().dispatchWithRetry(notification);
    }

    @Retryable(
            retryFor = Exception.class,
            maxAttemptsExpression = "${app.dispatch.retry.max-attempts}",
            backoff = @Backoff(delayExpression = "${app.dispatch.retry.backoff-ms}")
    )
    public void dispatchWithRetry(Notification notification) {
        dispatchNotificationService.deliver(notification);
        self.getObject().markAsSent(notification.getId());
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markAsSent(UUID notificationId) {
        dispatchNotificationService.markAsSent(notificationId);
        log.info("Notificación marcada como SENT",
                kv("notificationId", notificationId));
    }

    @Recover
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recoverFromDispatchFailure(Exception ex, Notification notification) {
        log.error("Reintentos agotados al despachar notificación. Marcando como FAILED",
                kv("notificationId", notification.getId()), ex);
        dispatchNotificationService.markAsFailed(notification.getId(), ex);
    }
}
