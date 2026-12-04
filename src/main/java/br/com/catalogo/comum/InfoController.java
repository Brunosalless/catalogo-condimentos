package br.com.catalogo.comum;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.catalogo.config.AppProperties;

/**
 * Informacoes basicas usadas pelas telas (nome da loja e se o painel exige senha).
 */
@RestController
@RequestMapping("/api/info")
public class InfoController {

    private final AppProperties properties;

    public InfoController(AppProperties properties) {
        this.properties = properties;
    }

    @GetMapping
    public InfoResponse info() {
        String whatsapp = properties.loja().whatsappDigitos();
        return new InfoResponse(properties.loja().nome(), whatsapp.isEmpty() ? null : whatsapp);
    }

    /** @param whatsapp numero do vendedor para os pedidos (null se nao configurado) */
    public record InfoResponse(String nomeLoja, String whatsapp) {
    }
}
