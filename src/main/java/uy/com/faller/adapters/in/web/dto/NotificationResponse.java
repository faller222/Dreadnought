package uy.com.faller.adapters.in.web.dto;

import uy.com.faller.domain.model.Channel;
import uy.com.faller.domain.model.Notification;
import uy.com.faller.domain.model.NotificationStatus;
import uy.com.faller.domain.model.Priority;

import java.util.Map;
import java.util.UUID;

/**
 * DTO de salida para exponer el estado de una notificación al cliente HTTP.
 */
public record NotificationResponse(
        UUID id,
        String recipient,
        Channel channel,
        String subject,
        String body,
        Priority priority,
        Map<String, String> metadata,
        NotificationStatus status
) {

    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getRecipient(),
                notification.getChannel(),
                notification.getSubject(),
                notification.getBody(),
                notification.getPriority(),
                notification.getMetadata(),
                notification.getStatus()
        );
    }
}
