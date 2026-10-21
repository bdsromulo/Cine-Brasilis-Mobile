-- =========================================================================
-- CineBrasilis Mobile - Script DDL de Referencia (MySQL 8.0.12 Externo)
-- Espelho da estrutura persistida localmente em SQLite (BancoHelper)
-- =========================================================================

CREATE TABLE IF NOT EXISTS usuarios (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(180) NOT NULL UNIQUE,
    senha VARCHAR(128) NOT NULL,
    nome VARCHAR(150) NOT NULL,
    perfil ENUM('USUARIO', 'CURADOR', 'ADMINISTRADOR') NOT NULL DEFAULT 'USUARIO',
    biografia TEXT,
    foto VARCHAR(500),
    generos_preferidos VARCHAR(500),
    situacao ENUM('ativo', 'inativo') NOT NULL DEFAULT 'ativo'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS filmes (
    id BIGINT PRIMARY KEY,
    titulo VARCHAR(255) NOT NULL,
    ano INT NOT NULL,
    decada VARCHAR(20),
    duracao INT DEFAULT 0,
    diretor VARCHAR(255),
    elenco TEXT,
    genero VARCHAR(255),
    regiao VARCHAR(60),
    metragem VARCHAR(40),
    sinopse TEXT,
    poster_url VARCHAR(500),
    trailer VARCHAR(500),
    nota_media DECIMAL(3,1) DEFAULT 0.0,
    votos_base INT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS estante (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_email VARCHAR(180) NOT NULL,
    filme_id BIGINT NOT NULL,
    tipo ENUM('QUERO_VER', 'JA_VI') NOT NULL,
    nota_pessoal INT DEFAULT 0,
    data_marcacao BIGINT NOT NULL,
    UNIQUE KEY uk_estante_usuario_filme (usuario_email, filme_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS listas_curadoria (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    curador_email VARCHAR(180) NOT NULL,
    curador_nome VARCHAR(150) NOT NULL,
    titulo VARCHAR(200) NOT NULL,
    descricao TEXT,
    situacao ENUM('rascunho', 'publicada') NOT NULL DEFAULT 'rascunho'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS itens_lista (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    lista_id BIGINT NOT NULL,
    filme_id BIGINT NOT NULL,
    ordem INT NOT NULL,
    comentario TEXT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS reviews (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    filme_id BIGINT NOT NULL,
    curador_email VARCHAR(180) NOT NULL,
    curador_nome VARCHAR(150) NOT NULL,
    nota INT NOT NULL,
    texto TEXT NOT NULL,
    situacao ENUM('ativa', 'denunciada', 'oculta') NOT NULL DEFAULT 'ativa',
    motivo_denuncia VARCHAR(255),
    quantidade_denuncias INT DEFAULT 0,
    data_publicacao VARCHAR(40),
    UNIQUE KEY uk_review_filme_curador (filme_id, curador_email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS solicitacoes_curador (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_email VARCHAR(180) NOT NULL,
    usuario_nome VARCHAR(150) NOT NULL,
    biografia TEXT NOT NULL,
    justificativa TEXT NOT NULL,
    situacao ENUM('pendente', 'aprovada', 'recusada') NOT NULL DEFAULT 'pendente',
    data_solicitacao VARCHAR(40)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS indicacoes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_email VARCHAR(180) NOT NULL,
    filme_id BIGINT NOT NULL,
    fonte VARCHAR(150),
    resposta VARCHAR(40),
    timestamp BIGINT NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
