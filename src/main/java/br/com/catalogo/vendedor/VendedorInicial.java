package br.com.catalogo.vendedor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import br.com.catalogo.config.AppProperties;

/**
 * Se ainda nao ha nenhum vendedor cadastrado, cria o primeiro com o numero de WHATSAPP_VENDEDOR,
 * para o carrinho funcionar sem configuracao extra. O nome pode ser trocado no painel.
 */
@Component
class VendedorInicial implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(VendedorInicial.class);

    private final VendedorRepository repository;
    private final AppProperties.Loja loja;

    VendedorInicial(VendedorRepository repository, AppProperties properties) {
        this.repository = repository;
        this.loja = properties.loja();
    }

    @Override
    public void run(ApplicationArguments argumentos) {
        String numero = loja.whatsappDigitos();
        if (numero.isEmpty() || repository.count() > 0) {
            return;
        }
        try {
            repository.save(new Vendedor("Vendedor principal", numero, true));
            log.info("Vendedor principal criado a partir de WHATSAPP_VENDEDOR");
        } catch (RuntimeException e) {
            // Numero mal preenchido nao pode impedir o sistema de ligar.
            log.warn("WHATSAPP_VENDEDOR invalido: cadastre o vendedor pelo painel ({})", e.getMessage());
        }
    }
}
