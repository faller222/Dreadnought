package uy.com.faller.domain.model;

/**
 * Representa la prioridad de envío de una notificación.
 * El valor numérico AMQP lo resuelve el adaptador de mensajería al publicar.
 */
public enum Priority {
    LOW,
    MEDIUM,
    HIGH
}
