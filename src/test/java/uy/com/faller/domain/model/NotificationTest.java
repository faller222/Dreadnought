package uy.com.faller.domain.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.entry;

class NotificationTest {

    @Test
    @DisplayName("Debe crear una notificación válida exitosamente con todos los campos requeridos")
    void shouldCreateValidNotificationSuccessfully() {
        // Arrange
        UUID id = UUID.randomUUID();
        String recipient = "user@example.com";
        Channel channel = Channel.EMAIL;
        String subject = "Test Subject";
        String body = "This is a test notification body.";
        Priority priority = Priority.HIGH;
        Map<String, String> metadata = Map.of("key1", "value1");

        // Act
        Notification notification = new Notification(id, recipient, channel, subject, body, priority, metadata);

        // Assert
        assertThat(notification).isNotNull();
        assertThat(notification.getId()).isEqualTo(id);
        assertThat(notification.getRecipient()).isEqualTo(recipient);
        assertThat(notification.getChannel()).isEqualTo(channel);
        assertThat(notification.getSubject()).isEqualTo(subject);
        assertThat(notification.getBody()).isEqualTo(body);
        assertThat(notification.getPriority()).isEqualTo(priority);
        assertThat(notification.getMetadata()).containsEntry("key1", "value1");
    }

    @Test
    @DisplayName("Debe crear una notificación usando el método de fábrica estático autogenerando el ID")
    void shouldCreateNotificationUsingFactoryMethod() {
        // Arrange
        String recipient = "user@example.com";
        Channel channel = Channel.LOG;
        String body = "System log message";

        // Act
        Notification notification = Notification.create(recipient, channel, null, body, null, null);

        // Assert
        assertThat(notification).isNotNull();
        assertThat(notification.getId()).isNotNull();
        assertThat(notification.getRecipient()).isEqualTo(recipient);
        assertThat(notification.getChannel()).isEqualTo(channel);
        assertThat(notification.getSubject()).isEmpty(); // Nulo debe convertirse en vacío
        assertThat(notification.getBody()).isEqualTo(body);
        assertThat(notification.getPriority()).isEqualTo(Priority.MEDIUM); // Por defecto MEDIUM si es nulo
        assertThat(notification.getMetadata()).isEmpty(); // Nulo debe convertirse en mapa vacío
    }

    @Test
    @DisplayName("Debe lanzar excepción si el ID proporcionado es nulo")
    void shouldThrowExceptionWhenIdIsNull() {
        assertThatThrownBy(() -> new Notification(
                null,
                "user@example.com",
                Channel.EMAIL,
                "Subject",
                "Body",
                Priority.MEDIUM,
                Map.of()
        ))
        .isInstanceOf(NullPointerException.class)
        .hasMessageContaining("El identificador (id) no puede ser nulo");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\n", "\t"})
    @DisplayName("Debe lanzar excepción si el destinatario es nulo, vacío o tiene solo espacios en blanco")
    void shouldThrowExceptionWhenRecipientIsInvalid(String invalidRecipient) {
        assertThatThrownBy(() -> new Notification(
                UUID.randomUUID(),
                invalidRecipient,
                Channel.EMAIL,
                "Subject",
                "Body",
                Priority.MEDIUM,
                Map.of()
        ))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("El destinatario (recipient) no puede ser nulo ni estar vacío");
    }

    @Test
    @DisplayName("Debe lanzar excepción si el canal proporcionado es nulo")
    void shouldThrowExceptionWhenChannelIsNull() {
        assertThatThrownBy(() -> new Notification(
                UUID.randomUUID(),
                "user@example.com",
                null,
                "Subject",
                "Body",
                Priority.MEDIUM,
                Map.of()
        ))
        .isInstanceOf(NullPointerException.class)
        .hasMessageContaining("El canal (channel) no puede ser nulo");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\n", "\t"})
    @DisplayName("Debe lanzar excepción si el cuerpo de la notificación es nulo, vacío o tiene solo espacios en blanco")
    void shouldThrowExceptionWhenBodyIsInvalid(String invalidBody) {
        assertThatThrownBy(() -> new Notification(
                UUID.randomUUID(),
                "user@example.com",
                Channel.EMAIL,
                "Subject",
                invalidBody,
                Priority.MEDIUM,
                Map.of()
        ))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("El cuerpo (body) no puede ser nulo ni estar vacío");
    }

    @Test
    @DisplayName("withStatus debe derivar una copia con el nuevo estado sin alterar el resto")
    void shouldDeriveCopyWithNewStatus() {
        Notification pending = Notification.create(
                "user@example.com", Channel.LOG, "Subject", "Body", Priority.HIGH, Map.of("key1", "value1")
        );

        Notification sent = pending.withStatus(NotificationStatus.SENT);

        assertThat(sent.getStatus()).isEqualTo(NotificationStatus.SENT);
        assertThat(pending.getStatus()).isEqualTo(NotificationStatus.PENDING);
        assertThat(sent.getId()).isEqualTo(pending.getId());
        assertThat(sent.getMetadata()).isEqualTo(pending.getMetadata());
    }

    @Test
    @DisplayName("withFailure debe registrar la causa en auditoría sin contaminar la metadata del cliente")
    void shouldRecordFailureInAuditMetadataOnly() {
        Instant failedAt = Instant.parse("2026-07-25T12:00:00Z");
        Notification pending = Notification.create(
                "user@example.com", Channel.EMAIL, "Subject", "Body", Priority.MEDIUM, Map.of("userId", "42")
        );

        Notification failed = pending.withFailure("SMTP no disponible", failedAt);

        assertThat(failed.getStatus()).isEqualTo(NotificationStatus.FAILED);
        assertThat(failed.getAuditMetadata())
                .containsEntry("error_reason", "SMTP no disponible")
                .containsEntry("failed_at", "2026-07-25T12:00:00Z");
        assertThat(failed.getMetadata()).containsOnly(entry("userId", "42"));
        assertThat(pending.getAuditMetadata()).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    @DisplayName("withFailure debe exigir una causa concreta del fallo")
    void shouldRejectBlankFailureReason(String invalidReason) {
        Notification pending = Notification.create(
                "user@example.com", Channel.LOG, "Subject", "Body", Priority.MEDIUM, Map.of()
        );

        assertThatThrownBy(() -> pending.withFailure(invalidReason, Instant.now()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("La causa del fallo (errorReason) no puede ser nula ni estar vacía");
    }

    @Test
    @DisplayName("toString no debe exponer datos personales, porque termina en logs y excepciones")
    void shouldNotExposePersonalDataInToString() {
        Notification notification = Notification.create(
                "user@example.com", Channel.EMAIL, "Asunto sensible", "Cuerpo sensible", Priority.MEDIUM, Map.of()
        );

        assertThat(notification.toString())
                .contains(notification.getId().toString())
                .doesNotContain("user@example.com")
                .doesNotContain("Cuerpo sensible");
    }

    @Test
    @DisplayName("Debe garantizar la inmutabilidad de los metadatos retornados")
    void shouldEnsureMetadataImmutability() {
        // Arrange
        Notification notification = Notification.create(
                "user@example.com",
                Channel.SERVICE,
                "Subject",
                "Body",
                Priority.MEDIUM,
                Map.of("key1", "value1")
        );

        // Act & Assert
        Map<String, String> metadata = notification.getMetadata();
        assertThatThrownBy(() -> metadata.put("newKey", "newValue"))
                .isInstanceOf(UnsupportedOperationException.class);
    }
}
