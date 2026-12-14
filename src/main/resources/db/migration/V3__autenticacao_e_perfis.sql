ALTER TABLE usuario
    ADD COLUMN senha VARCHAR(100),
    ADD COLUMN ativo BOOLEAN NOT NULL DEFAULT TRUE;

ALTER TABLE usuario
    DROP CONSTRAINT ck_usuario_tipo;

ALTER TABLE usuario
    ADD CONSTRAINT ck_usuario_tipo
        CHECK (tipo IN ('ADMIN', 'SOLICITANTE', 'TECNICO'));

UPDATE usuario
SET senha = '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy';

ALTER TABLE usuario
    ALTER COLUMN senha SET NOT NULL;

INSERT INTO usuario (nome, email, senha, matricula, tipo, setor_id)
VALUES (
    'Administrador',
    'admin@chamados.local',
    '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy',
    'ADMIN001',
    'ADMIN',
    NULL
);