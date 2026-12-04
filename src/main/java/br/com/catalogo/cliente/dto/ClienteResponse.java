package br.com.catalogo.cliente.dto;

import java.time.Instant;
import java.util.List;

import br.com.catalogo.cliente.Cliente;
import br.com.catalogo.cliente.ClienteFoto;

/**
 * Cliente devolvido pela API, com as fotos na ordem de exibicao.
 */
public record ClienteResponse(
        Long id,
        String nome,
        String cidade,
        String endereco,
        String descricao,
        boolean ativo,
        String capaUrl,
        List<FotoResponse> fotos,
        Instant criadoEm,
        Instant atualizadoEm) {

    public record FotoResponse(Long id, String url) {
    }

    public static ClienteResponse de(Cliente cliente) {
        List<FotoResponse> fotos = cliente.fotosOrdenadas().stream()
                .map(foto -> new FotoResponse(foto.getId(), url(cliente, foto)))
                .toList();
        return new ClienteResponse(
                cliente.getId(),
                cliente.getNome(),
                cliente.getCidade(),
                cliente.getEndereco(),
                cliente.getDescricao(),
                cliente.isAtivo(),
                fotos.isEmpty() ? null : fotos.get(0).url(),
                fotos,
                cliente.getCriadoEm(),
                cliente.getAtualizadoEm());
    }

    /** Cada foto tem id proprio e nunca muda de conteudo, entao a URL pode ficar em cache. */
    private static String url(Cliente cliente, ClienteFoto foto) {
        return "/api/clientes/%d/fotos/%d".formatted(cliente.getId(), foto.getId());
    }
}
