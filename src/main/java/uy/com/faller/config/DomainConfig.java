package uy.com.faller.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import uy.com.faller.application.NotificationApplicationService;
import uy.com.faller.domain.service.NotificationService;
import uy.com.faller.ports.in.CreateNotificationUseCase;
import uy.com.faller.ports.in.GetNotificationUseCase;
import uy.com.faller.ports.out.DomainEventPublisherPort;
import uy.com.faller.ports.out.NotificationRepositoryPort;

/**
 * Cableado hexagonal: dominio puro + capa de aplicación (transacciones).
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
}
