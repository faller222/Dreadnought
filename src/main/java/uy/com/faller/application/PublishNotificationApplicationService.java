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
import uy.com.faller.domain.service.DispatchNotificationService;
import uy.com.faller.ports.out.NotificationMessageSenderPort;

import static net.logstash.logback.argument.StructuredArguments.kv;

/**
 * Capa de aplicación para la publicación del evento: reintentos, asincronía y transacción propia.
 * Se ejecuta solo tras el commit exitoso de la transacción de persistencia.
 * La transición a estado terminal la decide el dominio: aquí solo se orquesta el reintento.
 * <p>
 * Vive en {@code application} y no en {@code adapters} porque no conoce el broker: depende de
 * {@link NotificationMessageSenderPort}, y es ese adaptador el que sabe que del otro lado hay RabbitMQ.
 * Es la contraparte simétrica de {@link DispatchNotificationApplicationService} del lado consumidor.
 * </p>
 */
@Component
public class PublishNotificationApplicationService {

    private static final Logger log = LoggerFactory.getLogger(PublishNotificationApplicationService.class);

    private final NotificationMessageSenderPort notificationSender;
    private final DispatchNotificationService dispatchNotificationService;
    private final PublishNotificationApplicationService self;

    public PublishNotificationApplicationService(
            NotificationMessageSenderPort notificationSender,
            DispatchNotificationService dispatchNotificationService,
            @Lazy @Autowired PublishNotificationApplicationService self
    ) {
        this.notificationSender = notificationSender;
        this.dispatchNotificationService = dispatchNotificationService;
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
        notificationSender.sendNotificationCreated(event.notificationId(), event.priority());
    }

    @Recover
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recoverFromPublicationFailure(Exception ex, NotificationSavedEvent event) {
        log.error("Reintentos agotados al publicar el evento. Marcando como FAILED",
                kv("notificationId", event.notificationId()), ex);

        dispatchNotificationService.markAsFailed(event.notificationId(), ex);
    }
}
