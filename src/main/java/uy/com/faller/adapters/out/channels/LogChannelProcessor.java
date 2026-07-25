package uy.com.faller.adapters.out.channels;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import uy.com.faller.adapters.logging.PiiMasker;
import uy.com.faller.domain.model.Channel;
import uy.com.faller.domain.model.Notification;
import uy.com.faller.ports.out.NotificationChannelProcessorPort;

import static net.logstash.logback.argument.StructuredArguments.kv;

/**
 * Adaptador de salida que entrega la notificación emitiendo un log estructurado JSON de negocio.
 */
@Component
public class LogChannelProcessor implements NotificationChannelProcessorPort {

    private static final Logger log = LoggerFactory.getLogger(LogChannelProcessor.class);

    @Override
    public Channel supportedChannel() {
        return Channel.LOG;
    }

    @Override
    public void dispatch(Notification notification) {
        log.info("Notificación entregada vía canal LOG",
                kv("notificationId", notification.getId()),
                kv("recipient", PiiMasker.mask(notification.getRecipient())),
                kv("subject", notification.getSubject()),
                kv("body", notification.getBody()),
                kv("priority", notification.getPriority()),
                kv("metadata", notification.getMetadata()));
    }
}
