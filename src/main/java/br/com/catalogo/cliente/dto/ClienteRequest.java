package br.com.catalogo.cliente.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Dados recebidos para cadastrar ou atualizar um cliente (mercado).
 */
public record ClienteRequest(

        @NotBlank(message = "Informe o nome do mercado")
        @Size(max = 120, message = "O nome deve ter no maximo 120 caracteres")
        String nome,

        @NotBlank(message = "Informe a cidade")
        @Size(max = 80, message = "A cidade deve ter no maximo 80 caracteres")
        String cidade,

        @Size(max = 200, message = "O endereco deve ter no maximo 200 caracteres")
        String endereco,

        @Size(max = 1000, message = "A descricao deve ter no maximo 1000 caracteres")
        String descricao,

        /** Se nulo, o cliente e cadastrado como visivel. */
        Boolean ativo) {

    public boolean ativoOuPadrao() {
        return ativo == null || ativo;
    }
}
