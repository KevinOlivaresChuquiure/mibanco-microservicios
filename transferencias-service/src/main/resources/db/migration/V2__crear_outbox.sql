CREATE TABLE outbox_eventos (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    topic         VARCHAR(100) NOT NULL,
    clave         VARCHAR(100) NOT NULL,
    payload       TEXT         NOT NULL,
    creado_en     DATETIME(6)  NOT NULL,
    publicado_en  DATETIME(6)  NULL
);
