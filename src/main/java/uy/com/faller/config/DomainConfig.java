package uy.com.faller.config;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import uy.com.faller.application.DispatchNotificationApplicationService;
import uy.com.faller.application.NotificationApplicationService;
import uy.com.faller.domain.service.DispatchNotificationService;
import uy.com.faller.domain.service.NotificationService;
import uy.com.faller.ports.in.CreateNotificationUseCase;
import uy.com.faller.ports.in.GetNotificationUseCase;
import uy.com.faller.ports.out.ChannelProcessorResolverPort;
import uy.com.faller.ports.out.DomainEventPublisherPort;
import uy.com.faller.ports.out.NotificationRepositoryPort;

/**
 * Cableado hexagonal: dominio puro + capa de aplicación (TX/retry/logging).
 */
@Configuration
public class DomainConfig {

    @Bean
    public NotificationService notificationService(
            NotificationRepositoryPort repositoryPort,
            DomainEventPublisherPort eventPublisherPort
    ) {
        return new NotificationService(repositoryPort, eventPublisherPort);
    }

    @Bean
    public NotificationApplicationService notificationApplicationService(
            NotificationService notificationService
    ) {
        return new NotificationApplicationService(notificationService);
    }

    @Bean
    public CreateNotificationUseCase createNotificationUseCase(
            NotificationApplicationService notificationApplicationService
    ) {
        return notificationApplicationService;
    }

    @Bean
    public GetNotificationUseCase getNotificationUseCase(
            NotificationApplicationService notificationApplicationService
    ) {
        return notificationApplicationService;
    }

    @Bean
    public DispatchNotificationService dispatchNotificationService(
            NotificationRepositoryPort repositoryPort,
            ChannelProcessorResolverPort channelProcessorResolverPort
    ) {
        return new DispatchNotificationService(repositoryPort, channelProcessorResolverPort);
    }

    /**
     * Un solo bean concreto (sin alias de interfaz) para que {@code @MockBean DispatchNotificationUseCase}
     * resuelva sin ambigüedad en tests de publicación.
     */
    @Bean
    public DispatchNotificationApplicationService dispatchNotificationApplicationService(
            DispatchNotificationService dispatchNotificationService,
            ObjectProvider<DispatchNotificationApplicationService> self
    ) {
        return new DispatchNotificationApplicationService(dispatchNotificationService, self);
    }
}
