-- Fotos guardadas no proprio banco (usado em hospedagens sem disco permanente, como o Render).
CREATE TABLE arquivo_imagem (
    nome         VARCHAR(80) PRIMARY KEY,
    content_type VARCHAR(50) NOT NULL,
    conteudo     BYTEA       NOT NULL
);
