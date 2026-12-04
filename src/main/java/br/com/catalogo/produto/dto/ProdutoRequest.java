package br.com.catalogo.produto.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Dados recebidos para cadastrar ou atualizar um produto.
 */
public record ProdutoRequest(

        @NotBlank(message = "Informe o nome")
        @Size(min = 2, max = 120, message = "O nome deve ter entre 2 e 120 caracteres")
        String nome,

        @Size(max = 1000, message = "A descricao deve ter no maximo 1000 caracteres")
        String descricao,

        @NotBlank(message = "Informe a categoria")
        @Size(min = 2, max = 60, message = "A categoria deve ter entre 2 e 60 caracteres")
        String categoria,

        @NotNull(message = "Informe o preco")
        @DecimalMin(value = "0.01", message = "O preco deve ser maior que zero")
        @Digits(integer = 8, fraction = 2, message = "Preco invalido (maximo 2 casas decimais)")
        BigDecimal preco,

        @Size(max = 30, message = "A unidade deve ter no maximo 30 caracteres")
        String unidade,

        /** Se nulo, o produto e cadastrado como ativo. */
        Boolean ativo,

        /** Se nulo, e calculado pela {@code RegraDePacote} a partir da embalagem. */
        @Min(value = 1, message = "O pacote deve ter pelo menos 1 unidade")
        @Max(value = 1000, message = "O pacote pode ter no maximo 1000 unidades")
        Integer unidadesPorPacote) {

    public boolean ativoOuPadrao() {
        return ativo == null || ativo;
    }
}
