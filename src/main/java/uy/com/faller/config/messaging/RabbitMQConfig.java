package uy.com.faller.config.messaging;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.config.ContainerCustomizer;
import org.springframework.amqp.rabbit.listener.SimpleMessageListenerContainer;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuración de infraestructura para el broker de mensajería RabbitMQ.
 * Declara de forma declarativa las colas, exchanges y bindings requeridos en el broker,
 * incluida la topología de mensajes muertos que contiene los mensajes irrecuperables.
 */
@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE_NAME = "notification.exchange";
    public static final String QUEUE_NAME = "notification.queue";
    public static final String ROUTING_KEY = "notification.created";

    /**
     * Tope de prioridad AMQP de la cola de trabajo ({@code x-max-priority}).
     * Debe ser ≥ al máximo que escribe {@link uy.com.faller.adapters.out.messaging.RabbitAmqpNotificationSender}.
     */
    public static final int QUEUE_MAX_PRIORITY = 10;

    public static final String DEAD_LETTER_EXCHANGE_NAME = "notification.dlx";
    public static final String DEAD_LETTER_QUEUE_NAME = "notification.queue.dlq";
    public static final String DEAD_LETTER_ROUTING_KEY = "notification.dead";

    /**
     * Declara un Topic Exchange. Este tipo de exchange permite flexibilidad de enrutamiento basada en patrones,
     * ideal para escalar el sistema a múltiples consumidores por canal (por ejemplo: email, SMS, push).
     */
    @Bean
    public TopicExchange notificationExchange() {
        return new TopicExchange(EXCHANGE_NAME, true, false);
    }

    /**
     * Declara la cola durable de eventos de notificación, encadenada al exchange de mensajes muertos.
     * <p>
     * Sin este encadenamiento, un mensaje que el consumidor no puede procesar nunca (un payload que no
     * es un UUID, o un identificador que ya no existe en la base) volvería a la cola indefinidamente y
     * sin espera entre intentos, porque esas excepciones ocurren antes del {@code @Retryable} y Spring AMQP
     * no las considera fatales. El resultado sería un bucle caliente consumiendo CPU para siempre.
     * </p>
     */
    @Bean
    public Queue notificationQueue() {
        return QueueBuilder.durable(QUEUE_NAME)
                .maxPriority(QUEUE_MAX_PRIORITY)
                .deadLetterExchange(DEAD_LETTER_EXCHANGE_NAME)
                .deadLetterRoutingKey(DEAD_LETTER_ROUTING_KEY)
                .build();
    }

    /**
     * Define el binding o enlace entre la cola y el exchange utilizando la clave de enrutamiento específica.
     */
    @Bean
    public Binding notificationBinding(
            @Qualifier("notificationQueue") Queue notificationQueue,
            TopicExchange notificationExchange
    ) {
        return BindingBuilder
                .bind(notificationQueue)
                .to(notificationExchange)
                .with(ROUTING_KEY);
    }

    /**
     * Exchange de mensajes muertos. Directo en lugar de topic: acá no hay enrutamiento por patrones
     * que valga la pena, el destino es único.
     */
    @Bean
    public DirectExchange notificationDeadLetterExchange() {
        return new DirectExchange(DEAD_LETTER_EXCHANGE_NAME, true, false);
    }

    /**
     * Cola de mensajes muertos. Es deliberadamente un estacionamiento sin consumidor: nadie la drena
     * de forma automática, para que un mensaje irrecuperable quede disponible para inspección en lugar
     * de reingresar a un ciclo de reintentos que ya se sabe que va a fallar.
     */
    @Bean
    public Queue notificationDeadLetterQueue() {
        return QueueBuilder.durable(DEAD_LETTER_QUEUE_NAME).build();
    }

    @Bean
    public Binding notificationDeadLetterBinding(
            @Qualifier("notificationDeadLetterQueue") Queue notificationDeadLetterQueue,
            DirectExchange notificationDeadLetterExchange
    ) {
        return BindingBuilder
                .bind(notificationDeadLetterQueue)
                .to(notificationDeadLetterExchange)
                .with(DEAD_LETTER_ROUTING_KEY);
    }

    @Bean
    ContainerCustomizer<SimpleMessageListenerContainer> rabbitListenerObservationCustomizer() {
        return container -> container.setObservationEnabled(true);
    }
}
