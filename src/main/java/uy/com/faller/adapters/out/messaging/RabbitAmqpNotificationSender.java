package uy.com.faller.adapters.out.messaging;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import uy.com.faller.config.messaging.RabbitMQConfig;
import uy.com.faller.ports.out.NotificationMessageSenderPort;

import java.util.UUID;

@Component
public class RabbitAmqpNotificationSender implements NotificationMessageSenderPort {

    private final RabbitTemplate rabbitTemplate;

    public RabbitAmqpNotificationSender(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @Override
    public void sendNotificationCreated(UUID notificationId) {
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE_NAME,
                RabbitMQConfig.ROUTING_KEY,
                notificationId.toString()
        );
    }
}
