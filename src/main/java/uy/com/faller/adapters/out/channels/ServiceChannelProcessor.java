package uy.com.faller.adapters.out.channels;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import uy.com.faller.adapters.logging.PiiMasker;
import uy.com.faller.domain.model.Channel;
import uy.com.faller.domain.model.Notification;
import uy.com.faller.ports.out.NotificationChannelProcessorPort;

import java.nio.charset.StandardCharsets;

import static net.logstash.logback.argument.StructuredArguments.kv;

/**
 * Adaptador de salida (Strategy) que despacha notificaciones a otros servicios vía HTTP POST (webhook).
 * <p>
 * La URL de destino vive en {@code recipient}: el destinatario del mensaje <em>es</em> el endpoint.
 * Así no se ensucia {@code metadata} del cliente con parámetros de ruteo. Cualquier respuesta no exitosa
 * o fallo de red/timeout se propaga para que la resiliencia de TX3 ({@code @Retryable} / {@code @Recover}
 * → {@code withFailure} en {@code audit_metadata}) la gestione.
 * </p>
 */
@Component
public class ServiceChannelProcessor implements NotificationChannelProcessorPort {

    private static final Logger log = LoggerFactory.getLogger(ServiceChannelProcessor.class);

    private final RestClient restClient;

    public ServiceChannelProcessor(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    @Override
    public Channel supportedChannel() {
        return Channel.SERVICE;
    }

    @Override
    public void dispatch(Notification notification) {
        String webhookUrl = notification.getRecipient();
        byte[] payload = notification.getBody().getBytes(StandardCharsets.UTF_8);

        restClient.post()
                .uri(webhookUrl)
                .contentType(MediaType.TEXT_PLAIN)
                .body(payload)
                .retrieve()
                .toBodilessEntity();

        log.info("Notificación entregada vía canal SERVICE",
                kv("notificationId", notification.getId()),
                kv("recipient", PiiMasker.mask(webhookUrl)),
                kv("subject", notification.getSubject()));
    }
}
