package br.com.catalogo.vendedor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Dados recebidos para cadastrar ou atualizar um vendedor.
 */
public record VendedorRequest(

        @NotBlank(message = "Informe o nome do vendedor")
        @Size(min = 2, max = 60, message = "O nome deve ter entre 2 e 60 caracteres")
        String nome,

        @NotBlank(message = "Informe o WhatsApp com DDD")
        @Size(max = 25, message = "WhatsApp longo demais")
        String whatsapp,

        /** Se nulo, o vendedor e cadastrado como ativo. */
        Boolean ativo) {

    public boolean ativoOuPadrao() {
        return ativo == null || ativo;
    }
}
