package uy.com.faller.adapters.out.messaging;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import uy.com.faller.config.messaging.RabbitMQConfig;
import uy.com.faller.domain.model.Priority;

import static org.assertj.core.api.Assertions.assertThat;

class RabbitAmqpNotificationSenderTest {

    @Test
    @DisplayName("El mapeo AMQP deja HIGH por encima de MEDIUM y LOW, dentro del tope de la cola")
    void shouldMapEnumToAscendingAmqpPrioritiesWithinQueueMax() {
        assertThat(RabbitAmqpNotificationSender.toAmqpPriority(Priority.LOW)).isEqualTo(1);
        assertThat(RabbitAmqpNotificationSender.toAmqpPriority(Priority.MEDIUM)).isEqualTo(5);
        assertThat(RabbitAmqpNotificationSender.toAmqpPriority(Priority.HIGH)).isEqualTo(9);

        assertThat(RabbitAmqpNotificationSender.toAmqpPriority(Priority.LOW))
                .isLessThan(RabbitAmqpNotificationSender.toAmqpPriority(Priority.MEDIUM))
                .isLessThan(RabbitAmqpNotificationSender.toAmqpPriority(Priority.HIGH));

        assertThat(RabbitAmqpNotificationSender.toAmqpPriority(Priority.HIGH))
                .isLessThanOrEqualTo(RabbitMQConfig.QUEUE_MAX_PRIORITY);
    }
}
