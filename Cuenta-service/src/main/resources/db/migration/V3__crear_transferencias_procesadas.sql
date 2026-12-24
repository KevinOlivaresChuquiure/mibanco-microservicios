CREATE TABLE transferencias_procesadas (
    transferencia_id  BIGINT       PRIMARY KEY,
    exitosa           BOOLEAN      NOT NULL,
    motivo            VARCHAR(255) NULL,
    procesada_en      DATETIME(6)  NOT NULL
);
