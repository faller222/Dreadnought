package uy.com.faller.domain.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import uy.com.faller.domain.model.Channel;
import uy.com.faller.domain.model.Notification;
import uy.com.faller.domain.model.NotificationStatus;
import uy.com.faller.domain.model.Priority;
import uy.com.faller.ports.out.ChannelProcessorResolverPort;
import uy.com.faller.ports.out.NotificationChannelProcessorPort;
import uy.com.faller.ports.out.NotificationRepositoryPort;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.entry;

/**
 * Pruebas unitarias de la máquina de estados del despacho.
 * No cargan el contexto de Spring ni requieren Docker: los puertos se sustituyen por dobles
 * en memoria, que es exactamente lo que habilita el aislamiento del dominio.
 */
class DispatchNotificationServiceTest {

    private final InMemoryNotificationRepository repository = new InMemoryNotificationRepository();
    private final RecordingChannelProcessor processor = new RecordingChannelProcessor();
    private final DispatchNotificationService service =
            new DispatchNotificationService(repository, channel -> processor);

    @Test
    @DisplayName("Debe entregar la notificación al procesador del canal correspondiente")
    void shouldDeliverThroughResolvedChannelProcessor() {
        Notification notification = repository.givenPending();

        service.deliver(notification);

        assertThat(processor.dispatchCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("Debe marcar como SENT una notificación PENDING")
    void shouldMarkPendingNotificationAsSent() {
        Notification notification = repository.givenPending();

        service.markAsSent(notification.getId());

        assertThat(repository.statusOf(notification.getId())).isEqualTo(NotificationStatus.SENT);
    }

    @Test
    @DisplayName("markAsSent debe ser idempotente: reprocesar un SENT no vuelve a escribir")
    void shouldBeIdempotentWhenAlreadySent() {
        Notification notification = repository.given(NotificationStatus.SENT);
        int writesBefore = repository.writeCount();

        service.markAsSent(notification.getId());

        assertThat(repository.writeCount()).isEqualTo(writesBefore);
        assertThat(repository.statusOf(notification.getId())).isEqualTo(NotificationStatus.SENT);
    }

    @Test
    @DisplayName("markAsSent debe rechazar la transición desde un estado terminal FAILED")
    void shouldRejectTransitionToSentFromFailed() {
        Notification notification = repository.given(NotificationStatus.FAILED);

        assertThatThrownBy(() -> service.markAsSent(notification.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No se puede marcar SENT desde estado FAILED");

        assertThat(repository.statusOf(notification.getId())).isEqualTo(NotificationStatus.FAILED);
    }

    @Test
    @DisplayName("markAsFailed no debe degradar una notificación ya entregada")
    void shouldNotOverwriteSentNotificationWithFailed() {
        Notification notification = repository.given(NotificationStatus.SENT);
        int writesBefore = repository.writeCount();

        service.markAsFailed(notification.getId(), new IllegalStateException("SMTP caído"));

        assertThat(repository.writeCount()).isEqualTo(writesBefore);
        assertThat(repository.statusOf(notification.getId())).isEqualTo(NotificationStatus.SENT);
    }

    @Test
    @DisplayName("markAsFailed debe registrar causa y timestamp sin tocar la metadata del usuario")
    void shouldRecordFailureReasonPreservingUserMetadata() {
        Notification notification = repository.givenPending();

        service.markAsFailed(notification.getId(), new IllegalStateException("Broker no disponible"));

        Notification stored = repository.findById(notification.getId()).orElseThrow();
        assertThat(stored.getStatus()).isEqualTo(NotificationStatus.FAILED);
        assertThat(stored.getAuditMetadata())
                .containsEntry("error_reason", "Broker no disponible")
                .containsKey("failed_at");
        assertThat(stored.getMetadata()).containsOnly(entry("userId", "42"));
    }

    @Test
    @DisplayName("markAsFailed debe usar el tipo de excepción cuando el mensaje es nulo o vacío")
    void shouldFallBackToExceptionTypeWhenMessageIsNull() {
        Notification withoutMessage = repository.givenPending();
        Notification withBlankMessage = repository.givenPending();

        service.markAsFailed(withoutMessage.getId(), new IllegalStateException());
        service.markAsFailed(withBlankMessage.getId(), new IllegalStateException("   "));

        assertThat(repository.findById(withoutMessage.getId()).orElseThrow().getAuditMetadata())
                .containsEntry("error_reason", "IllegalStateException");
        assertThat(repository.findById(withBlankMessage.getId()).orElseThrow().getAuditMetadata())
                .containsEntry("error_reason", "IllegalStateException");
    }

    @Test
    @DisplayName("Debe fallar de forma explícita si la notificación no existe")
    void shouldFailFastWhenNotificationDoesNotExist() {
        UUID unknownId = UUID.randomUUID();

        assertThatThrownBy(() -> service.markAsSent(unknownId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Notificación no encontrada");
    }

    /**
     * Doble en memoria del puerto de persistencia que además cuenta escrituras,
     * para poder afirmar sobre idempotencia y no solo sobre el estado final.
     */
    private static final class InMemoryNotificationRepository implements NotificationRepositoryPort {

        private final Map<UUID, Notification> storage = new HashMap<>();
        private final AtomicInteger writes = new AtomicInteger();

        @Override
        public Notification save(Notification notification) {
            writes.incrementAndGet();
            storage.put(notification.getId(), notification);
            return notification;
        }

        @Override
        public Optional<Notification> findById(UUID id) {
            return Optional.ofNullable(storage.get(id));
        }

        Notification givenPending() {
            return given(NotificationStatus.PENDING);
        }

        Notification given(NotificationStatus status) {
            Notification notification = new Notification(
                    UUID.randomUUID(),
                    "destinatario@example.com",
                    Channel.LOG,
                    "Asunto",
                    "Cuerpo",
                    Priority.MEDIUM,
                    Map.of("userId", "42"),
                    status
            );
            storage.put(notification.getId(), notification);
            return notification;
        }

        NotificationStatus statusOf(UUID id) {
            return findById(id).orElseThrow().getStatus();
        }

        int writeCount() {
            return writes.get();
        }
    }

    private static final class RecordingChannelProcessor implements NotificationChannelProcessorPort {

        private final AtomicInteger dispatches = new AtomicInteger();

        @Override
        public Channel supportedChannel() {
            return Channel.LOG;
        }

        @Override
        public void dispatch(Notification notification) {
            dispatches.incrementAndGet();
        }

        int dispatchCount() {
            return dispatches.get();
        }
    }
}
