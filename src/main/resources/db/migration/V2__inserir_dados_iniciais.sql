INSERT INTO setor (nome, sigla)
VALUES
    ('Tecnologia da Informação e Comunicação', 'COTIC'),
    ('Manutencao', 'MANUT');

INSERT INTO categoria (nome, descricao, setor_id)
VALUES (
    'Rede/Wi-Fi',
    'Problemas de conectividade, rede cabeada ou acesso Wi-Fi.',
    (SELECT id FROM setor WHERE sigla = 'COTIC')
);

INSERT INTO categoria (nome, descricao, setor_id)
VALUES (
    'Equipamentos de TI',
    'Suporte a computadores, impressoras e demais equipamentos de TI.',
    (SELECT id FROM setor WHERE sigla = 'COTIC')
);

INSERT INTO categoria (nome, descricao, setor_id)
VALUES (
    'Eletrica',
    'Problemas em instalacoes e equipamentos eletricos.',
    (SELECT id FROM setor WHERE sigla = 'MANUT')
);

INSERT INTO categoria (nome, descricao, setor_id)
VALUES (
    'Hidraulica',
    'Problemas em torneiras, tubulacoes e instalacoes hidraulicas.',
    (SELECT id FROM setor WHERE sigla = 'MANUT')
);

INSERT INTO usuario (nome, email, matricula, tipo, setor_id)
VALUES
    ('Ana Silva', 'ana.silva@example.edu.br', '20260001', 'SOLICITANTE', NULL),
    ('Bruno Costa', 'bruno.costa@example.edu.br', '20260002', 'SOLICITANTE', NULL),
    (
        'Carla Souza',
        'carla.souza@example.edu.br',
        'TECNICO001',
        'TECNICO',
        (SELECT id FROM setor WHERE sigla = 'COTIC')
    ),
    (
        'Diego Lima',
        'diego.lima@example.edu.br',
        'TECNICO002',
        'TECNICO',
        (SELECT id FROM setor WHERE sigla = 'MANUT')
    );
