package uy.com.faller.domain.model;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Entidad principal de dominio que representa una Notificación.
 * Esta clase es pura de Java y no contiene dependencias de frameworks ni anotaciones de persistencia.
 * Protege sus invariantes garantizando que una notificación siempre se instancie en un estado válido.
 */
public final class Notification {
    private final UUID id;
    private final String recipient;
    private final Channel channel;
    private final String subject;
    private final String body;
    private final Priority priority;
    private final Map<String, String> metadata;

    /**
     * Constructor principal (rico) de la entidad. Valida estrictamente todos los campos obligatorios
     * para asegurar que la notificación siempre esté en un estado consistente.
     *
     * @param id        Identificador único de la notificación (no nulo)
     * @param recipient Destinatario de la notificación (no nulo ni vacío)
     * @param channel   Canal de comunicación (no nulo)
     * @param subject   Asunto de la notificación (puede ser nulo o vacío)
     * @param body      Cuerpo de la notificación (no nulo ni vacío)
     * @param priority  Prioridad de la notificación (no nulo, por defecto MEDIUM si no se especifica)
     * @param metadata  Metadatos adicionales (no nulo, se copia de forma inmutable)
     */
    public Notification(
            UUID id,
            String recipient,
            Channel channel,
            String subject,
            String body,
            Priority priority,
            Map<String, String> metadata
    ) {
        this.id = Objects.requireNonNull(id, "El identificador (id) no puede ser nulo");
        
        if (recipient == null || recipient.strip().isEmpty()) {
            throw new IllegalArgumentException("El destinatario (recipient) no puede ser nulo ni estar vacío");
        }
        this.recipient = recipient.strip();
        
        this.channel = Objects.requireNonNull(channel, "El canal (channel) no puede ser nulo");
        
        // El subject puede ser nulo o vacío según el canal, pero removemos espacios si existe
        this.subject = (subject != null) ? subject.strip() : "";
        
        if (body == null || body.strip().isEmpty()) {
            throw new IllegalArgumentException("El cuerpo (body) no puede ser nulo ni estar vacío");
        }
        this.body = body.strip();
        
        this.priority = (priority != null) ? priority : Priority.MEDIUM;
        this.metadata = (metadata != null) ? Map.copyOf(metadata) : Map.of();
    }

    /**
     * Método de fábrica estático para crear una nueva notificación con un ID generado automáticamente.
     */
    public static Notification create(
            String recipient,
            Channel channel,
            String subject,
            String body,
            Priority priority,
            Map<String, String> metadata
    ) {
        return new Notification(
                UUID.randomUUID(),
                recipient,
                channel,
                subject,
                body,
                priority,
                metadata
        );
    }

    // Getters limpios para acceder al estado inmutable
    public UUID getId() {
        return id;
    }

    public String getRecipient() {
        return recipient;
    }

    public Channel getChannel() {
        return channel;
    }

    public String getSubject() {
        return subject;
    }

    public String getBody() {
        return body;
    }

    public Priority getPriority() {
        return priority;
    }

    /**
     * Retorna una vista inmutable de los metadatos para evitar modificaciones de estado externas.
     */
    public Map<String, String> getMetadata() {
        return metadata;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Notification that = (Notification) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    /**
     * Representación segura para logs y mensajes de excepción: omite el destinatario y el cuerpo,
     * que son datos personales. El identificador basta para rastrear el registro completo.
     */
    @Override
    public String toString() {
        return "Notification{" +
                "id=" + id +
                ", channel=" + channel +
                ", priority=" + priority +
                '}';
    }
}
