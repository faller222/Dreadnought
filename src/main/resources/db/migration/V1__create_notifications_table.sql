CREATE TABLE notifications (
    id             UUID         NOT NULL,
    recipient      VARCHAR(255) NOT NULL,
    channel        VARCHAR(255) NOT NULL,
    subject        VARCHAR(255),
    body           TEXT         NOT NULL,
    priority       VARCHAR(255) NOT NULL,
    status         VARCHAR(255) NOT NULL,
    metadata       JSONB,
    audit_metadata JSONB,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT pk_notifications PRIMARY KEY (id)
);

-- Índice parcial para el triaje operativo de lo que no se entregó: acota a PENDING y FAILED,
-- que son una fracción mínima de la tabla, y ordena por antigüedad. Un índice total sobre status
-- sería inservible porque la enorme mayoría de las filas terminan en SENT.
CREATE INDEX idx_notifications_undelivered
    ON notifications (status, created_at)
    WHERE status <> 'SENT';
