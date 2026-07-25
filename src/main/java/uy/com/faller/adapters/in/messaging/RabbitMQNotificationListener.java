package uy.com.faller.adapters.in.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import uy.com.faller.config.messaging.RabbitMQConfig;
import uy.com.faller.ports.in.DispatchNotificationUseCase;

import java.util.UUID;

import static net.logstash.logback.argument.StructuredArguments.kv;

/**
 * Adaptador de entrada (Primary Adapter) AMQP para consumir eventos de notificación desde RabbitMQ.
 */
@Component
public class RabbitMQNotificationListener {

    private static final Logger log = LoggerFactory.getLogger(RabbitMQNotificationListener.class);

    private final DispatchNotificationUseCase dispatchNotificationUseCase;

    public RabbitMQNotificationListener(DispatchNotificationUseCase dispatchNotificationUseCase) {
        this.dispatchNotificationUseCase = dispatchNotificationUseCase;
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_NAME)
    public void onNotificationCreated(String notificationIdPayload) {
        UUID notificationId = UUID.fromString(notificationIdPayload);

        log.info("Iniciado procesamiento asíncrono de notificación desde RabbitMQ",
                kv("notificationId", notificationId));

        dispatchNotificationUseCase.dispatch(notificationId);
    }
}
