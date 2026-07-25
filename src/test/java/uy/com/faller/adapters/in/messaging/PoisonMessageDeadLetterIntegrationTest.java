package uy.com.faller.adapters.in.messaging;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import uy.com.faller.config.AbstractIntegrationTest;
import uy.com.faller.config.messaging.RabbitMQConfig;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.concurrent.TimeUnit.MILLISECONDS;
import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * Verifica que un mensaje irrecuperable termine estacionado en la cola de mensajes muertos
 * en lugar de reencolarse indefinidamente.
 * <p>
 * El escenario no es teórico: el parseo del identificador ocurre en el propio listener, antes de que
 * intervenga el {@code @Retryable} del despacho, y la excepción resultante no es de las que Spring AMQP
 * considera fatales. Sin la topología de mensajes muertos y sin {@code default-requeue-rejected=false},
 * el broker devolvería el mensaje a la cola de inmediato y sin espera, en un bucle perpetuo. El mismo
 * mecanismo cubre el otro camino que esquiva los reintentos: un identificador válido cuya fila ya no
 * existe en la base.
 * </p>
 */
class PoisonMessageDeadLetterIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Test
    @DisplayName("Un payload que no es un UUID debe terminar en la DLQ y no volver a la cola original")
    void shouldRouteUnparseablePayloadToDeadLetterQueue() {
        String poisonPayload = "no-es-un-uuid-" + UUID.randomUUID();

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE_NAME,
                RabbitMQConfig.ROUTING_KEY,
                poisonPayload
        );

        AtomicReference<Message> deadLettered = new AtomicReference<>();
        await()
                .atMost(15, SECONDS)
                .pollInterval(200, MILLISECONDS)
                .untilAsserted(() -> {
                    Message received = rabbitTemplate.receive(RabbitMQConfig.DEAD_LETTER_QUEUE_NAME);
                    if (received != null && poisonPayload.equals(new String(received.getBody(), UTF_8))) {
                        deadLettered.set(received);
                    }
                    assertThat(deadLettered.get())
                            .as("El mensaje irrecuperable debería estar estacionado en la DLQ")
                            .isNotNull();
                });

        // El encabezado x-death lo escribe el broker al descartar: confirma que el mensaje llegó acá
        // por dead-lettering desde la cola principal, y no por una publicación directa.
        Object deathHeader = deadLettered.get().getMessageProperties().getHeaders().get("x-death");
        assertThat(String.valueOf(deathHeader)).contains(RabbitMQConfig.QUEUE_NAME);
    }
}
