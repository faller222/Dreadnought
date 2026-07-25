package uy.com.faller.adapters.out.messaging;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import uy.com.faller.config.messaging.RabbitMQConfig;
import uy.com.faller.domain.model.Priority;
import uy.com.faller.ports.out.NotificationMessageSenderPort;

import java.util.UUID;

/**
 * Publica el identificador de la notificación en RabbitMQ y etiqueta la prioridad AMQP
 * para que la cola con {@code x-max-priority} entregue {@link Priority#HIGH} antes que el resto.
 */
@Component
public class RabbitAmqpNotificationSender implements NotificationMessageSenderPort {

    private final RabbitTemplate rabbitTemplate;

    public RabbitAmqpNotificationSender(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @Override
    public void sendNotificationCreated(UUID notificationId, Priority priority) {
        int amqpPriority = toAmqpPriority(priority);
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE_NAME,
                RabbitMQConfig.ROUTING_KEY,
                notificationId.toString(),
                message -> {
                    message.getMessageProperties().setPriority(amqpPriority);
                    return message;
                }
        );
    }

    /**
     * Mapeo explícito enum → prioridad AMQP (0..{@link RabbitMQConfig#QUEUE_MAX_PRIORITY}).
     * No se usa {@link Enum#ordinal()}: reordenar las constantes del enum no debe cambiar el contrato con el broker.
     */
    static int toAmqpPriority(Priority priority) {
        return switch (priority) {
            case LOW -> 1;
            case MEDIUM -> 5;
            case HIGH -> 9;
        };
    }
}
