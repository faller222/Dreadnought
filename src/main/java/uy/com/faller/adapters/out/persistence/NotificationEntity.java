package uy.com.faller.adapters.out.persistence;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;
import uy.com.faller.domain.model.Channel;
import uy.com.faller.domain.model.Notification;
import uy.com.faller.domain.model.NotificationStatus;
import uy.com.faller.domain.model.Priority;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "notifications")
public class NotificationEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "recipient", nullable = false)
    private String recipient;

    @Enumerated(EnumType.STRING)
    @Column(name = "channel", nullable = false)
    private Channel channel;

    @Column(name = "subject")
    private String subject;

    @Column(name = "body", nullable = false, columnDefinition = "TEXT")
    private String body;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false)
    private Priority priority;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private NotificationStatus status;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "metadata", columnDefinition = "jsonb")
    private Map<String, String> metadata = new HashMap<>();

    /**
     * Rastro de auditoría del sistema, en una columna propia para que no se mezcle ni colisione
     * con los metadatos que envía el cliente.
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "audit_metadata", columnDefinition = "jsonb")
    private Map<String, String> auditMetadata = new HashMap<>();

    /**
     * Marca de alta. Es {@code updatable = false} por una razón concreta y no por decoración:
     * {@link #fromDomain(Notification)} construye siempre una instancia nueva y desacoplada con el id
     * ya asignado, así que cada escritura termina siendo un {@code merge}. Si la columna fuese
     * actualizable, ese merge propagaría el {@code null} en memoria sobre el valor real de la base.
     */
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public NotificationEntity() {
    }

    public static NotificationEntity fromDomain(Notification notification) {
        NotificationEntity entity = new NotificationEntity();
        entity.setId(notification.getId());
        entity.setRecipient(notification.getRecipient());
        entity.setChannel(notification.getChannel());
        entity.setSubject(notification.getSubject());
        entity.setBody(notification.getBody());
        entity.setPriority(notification.getPriority());
        entity.setStatus(notification.getStatus());
        entity.setMetadata(notification.getMetadata() != null ? new HashMap<>(notification.getMetadata()) : new HashMap<>());
        entity.setAuditMetadata(notification.getAuditMetadata() != null ? new HashMap<>(notification.getAuditMetadata()) : new HashMap<>());
        return entity;
    }

    public Notification toDomain() {
        return new Notification(
                this.id,
                this.recipient,
                this.channel,
                this.subject,
                this.body,
                this.priority,
                this.metadata != null ? Map.copyOf(this.metadata) : Map.of(),
                this.auditMetadata != null ? Map.copyOf(this.auditMetadata) : Map.of(),
                this.status
        );
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getRecipient() {
        return recipient;
    }

    public void setRecipient(String recipient) {
        this.recipient = recipient;
    }

    public Channel getChannel() {
        return channel;
    }

    public void setChannel(Channel channel) {
        this.channel = channel;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public Priority getPriority() {
        return priority;
    }

    public void setPriority(Priority priority) {
        this.priority = priority;
    }

    public NotificationStatus getStatus() {
        return status;
    }

    public void setStatus(NotificationStatus status) {
        this.status = status;
    }

    public Map<String, String> getMetadata() {
        return metadata;
    }

    public void setMetadata(Map<String, String> metadata) {
        this.metadata = metadata;
    }

    public Map<String, String> getAuditMetadata() {
        return auditMetadata;
    }

    public void setAuditMetadata(Map<String, String> auditMetadata) {
        this.auditMetadata = auditMetadata;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
