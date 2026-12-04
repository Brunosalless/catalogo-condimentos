package br.com.catalogo.comum;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.catalogo.config.AppProperties;
import br.com.catalogo.imagem.fundo.SegmentadorDeImagem;

/**
 * Informacoes basicas usadas pelas telas (nome da loja e recursos disponiveis).
 */
@RestController
@RequestMapping("/api/info")
public class InfoController {

    private final AppProperties properties;

    private final SegmentadorDeImagem segmentador;

    public InfoController(AppProperties properties, SegmentadorDeImagem segmentador) {
        this.properties = properties;
        this.segmentador = segmentador;
    }

    @GetMapping
    public InfoResponse info() {
        return new InfoResponse(properties.loja().nome(), segmentador.disponivel());
    }

    /**
     * @param remocaoFundo se este servidor consegue remover o fundo das fotos
     */
    public record InfoResponse(String nomeLoja, boolean remocaoFundo) {
    }
}
