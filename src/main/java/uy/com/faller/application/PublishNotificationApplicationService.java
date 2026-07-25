package uy.com.faller.application;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Recover;
import org.springframework.retry.annotation.Retryable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import uy.com.faller.domain.event.NotificationSavedEvent;
import uy.com.faller.domain.model.Notification;
import uy.com.faller.ports.out.NotificationMessageSenderPort;
import uy.com.faller.ports.out.NotificationRepositoryPort;

import java.time.Instant;

import static net.logstash.logback.argument.StructuredArguments.kv;

/**
 * Capa de aplicación para la publicación del evento: reintentos, asincronía y transacción propia.
 * Se ejecuta solo tras el commit exitoso de la transacción de persistencia.
 * <p>
 * Vive en {@code application} y no en {@code adapters} porque no conoce el broker: depende de
 * {@link NotificationMessageSenderPort}, y es ese adaptador el que sabe que del otro lado hay RabbitMQ.
 * </p>
 */
@Component
public class PublishNotificationApplicationService {

    private static final Logger log = LoggerFactory.getLogger(PublishNotificationApplicationService.class);

    private final NotificationMessageSenderPort notificationSender;
    private final NotificationRepositoryPort repositoryPort;
    private final PublishNotificationApplicationService self;

    public PublishNotificationApplicationService(
            NotificationMessageSenderPort notificationSender,
            NotificationRepositoryPort repositoryPort,
            @Lazy @Autowired PublishNotificationApplicationService self
    ) {
        this.notificationSender = notificationSender;
        this.repositoryPort = repositoryPort;
        this.self = self;
    }

    @Async("notificationEventExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onNotificationSaved(NotificationSavedEvent event) {
        self.publishWithRetry(event);
    }

    @Retryable(
            retryFor = Exception.class,
            maxAttemptsExpression = "${app.messaging.retry.max-attempts}",
            backoff = @Backoff(delayExpression = "${app.messaging.retry.backoff-ms}")
    )
    public void publishWithRetry(NotificationSavedEvent event) {
        log.info("Publicando evento de notificación",
                kv("notificationId", event.notificationId()));
        notificationSender.sendNotificationCreated(event.notificationId());
    }

    @Recover
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recoverFromPublicationFailure(Exception ex, NotificationSavedEvent event) {
        log.error("Reintentos agotados al publicar el evento. Marcando como FAILED",
                kv("notificationId", event.notificationId()), ex);

        Notification notification = repositoryPort.findById(event.notificationId())
                .orElseThrow(() -> new IllegalStateException(
                        "Notificación no encontrada tras fallo de publicación: " + event.notificationId()));

        String reason = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
        repositoryPort.save(notification.withFailure(reason, Instant.now()));
    }
}
