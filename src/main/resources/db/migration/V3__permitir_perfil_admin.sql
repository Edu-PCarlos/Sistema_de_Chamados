ALTER TABLE usuario
    DROP CONSTRAINT ck_usuario_tipo;

ALTER TABLE usuario
    ADD CONSTRAINT ck_usuario_tipo
        CHECK (tipo IN ('SOLICITANTE', 'TECNICO', 'ADMIN'));