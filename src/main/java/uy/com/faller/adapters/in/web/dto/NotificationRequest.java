package uy.com.faller.adapters.in.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import uy.com.faller.adapters.in.web.validation.SupportedChannel;
import uy.com.faller.domain.model.Channel;
import uy.com.faller.domain.model.Notification;
import uy.com.faller.domain.model.Priority;

import java.util.Map;

/**
 * DTO de entrada para la creación de notificaciones.
 * Contiene anotaciones de Jakarta Validation para asegurar que los datos obligatorios estén presentes
 * antes de ingresar al flujo de dominio, desacoplando los esquemas de API de las invariantes de negocio.
 */
public record NotificationRequest(
        @NotBlank(message = "El destinatario (recipient) no puede estar vacío")
        @Size(max = 255, message = "El destinatario (recipient) no puede superar los 255 caracteres")
        String recipient,

        @NotNull(message = "El canal (channel) no puede ser nulo")
        @SupportedChannel
        Channel channel,

        @NotBlank(message = "El asunto (subject) no puede estar vacío")
        @Size(max = 255, message = "El asunto (subject) no puede superar los 255 caracteres")
        String subject,

        @NotBlank(message = "El cuerpo (body) no puede estar vacío")
        String body,

        Priority priority,

        Map<String, String> metadata
) {

    public Notification toDomain() {
        return Notification.create(
                recipient,
                channel,
                subject,
                body,
                priority,
                metadata
        );
    }
}
