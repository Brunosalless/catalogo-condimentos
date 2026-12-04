package br.com.catalogo.imagem;

/**
 * Resultado de uma foto gravada: nome do arquivo no armazenamento e seu tipo.
 */
public record ImagemArmazenada(String arquivo, String contentType) {
}
