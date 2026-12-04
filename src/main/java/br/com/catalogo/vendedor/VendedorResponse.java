package br.com.catalogo.vendedor;

/**
 * Vendedor devolvido pela API.
 */
public record VendedorResponse(Long id, String nome, String whatsapp, boolean ativo) {

    static VendedorResponse de(Vendedor vendedor) {
        return new VendedorResponse(vendedor.getId(), vendedor.getNome(), vendedor.getWhatsapp(), vendedor.isAtivo());
    }
}
