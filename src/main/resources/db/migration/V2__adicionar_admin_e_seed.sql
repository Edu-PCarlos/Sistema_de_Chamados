-- V2: Adiciona suporte ao perfil ADMIN no CHECK constraint
-- Nenhuma migration V1/V2 já aplicada é editada; correcoes futuras vao em V3, V4...
-- Os inserts de dados iniciais (setores, categorias, usuarios) ficam em V2__inserir_dados_iniciais.sql.
-- As colunas senha e ativo sao adicionadas na V3; por isso NINGUEM eh inserido aqui.

-- 1. Altera o CHECK constraint da tabela usuario para aceitar ADMIN
ALTER TABLE usuario DROP CONSTRAINT ck_usuario_tipo;

ALTER TABLE usuario
    ADD CONSTRAINT ck_usuario_tipo CHECK (tipo IN ('SOLICITANTE', 'TECNICO', 'ADMIN'));
