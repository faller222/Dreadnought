package uy.com.faller.adapters.out.messaging;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import uy.com.faller.domain.event.NotificationSavedEvent;
import uy.com.faller.ports.out.DomainEventPublisherPort;

/**
 * Adaptador que traduce eventos de dominio a eventos internos de Spring.
 */
@Component
public class SpringDomainEventPublisherAdapter implements DomainEventPublisherPort {

    private final ApplicationEventPublisher applicationEventPublisher;

    public SpringDomainEventPublisherAdapter(ApplicationEventPublisher applicationEventPublisher) {
        this.applicationEventPublisher = applicationEventPublisher;
    }

    @Override
    public void publish(NotificationSavedEvent event) {
        applicationEventPublisher.publishEvent(event);
    }
}
