package uy.com.faller.adapters.out.channels;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import uy.com.faller.adapters.logging.PiiMasker;
import uy.com.faller.domain.model.Channel;
import uy.com.faller.domain.model.Notification;
import uy.com.faller.ports.out.NotificationChannelProcessorPort;

import static net.logstash.logback.argument.StructuredArguments.kv;

/**
 * Adaptador de salida (Strategy) que despacha notificaciones por SMTP usando {@link JavaMailSender}.
 * Cualquier excepción de envío se propaga para que la resiliencia de TX3 (retry / recover) la gestione.
 */
@Component
public class EmailChannelProcessor implements NotificationChannelProcessorPort {

    private static final Logger log = LoggerFactory.getLogger(EmailChannelProcessor.class);
    private static final String DEFAULT_FROM = "noreply@dreadnought.local";

    private final JavaMailSender mailSender;

    public EmailChannelProcessor(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Override
    public Channel supportedChannel() {
        return Channel.EMAIL;
    }

    @Override
    public void dispatch(Notification notification) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(DEFAULT_FROM);
        message.setTo(notification.getRecipient());
        message.setSubject(notification.getSubject());
        message.setText(notification.getBody());

        mailSender.send(message);

        log.info("Notificación entregada vía canal EMAIL",
                kv("notificationId", notification.getId()),
                kv("recipient", PiiMasker.mask(notification.getRecipient())),
                kv("subject", notification.getSubject()));
    }
}
