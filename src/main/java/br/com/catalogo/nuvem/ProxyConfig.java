package br.com.catalogo.nuvem;

import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.env.Environment;

/** Liga o {@link FiltroDoProxy} somente quando app.proxy.segredo (PROXY_SECRET) estiver definido. */
@Configuration
@ConditionalOnExpression("'${app.proxy.segredo:}' != ''")
class ProxyConfig {

    @Bean
    FilterRegistrationBean<FiltroDoProxy> filtroDoProxy(Environment ambiente) {
        FilterRegistrationBean<FiltroDoProxy> registro = new FilterRegistrationBean<>(
                new FiltroDoProxy(ambiente.getRequiredProperty("app.proxy.segredo")));
        // Logo depois do tratamento dos cabecalhos do Render e antes do Spring Security.
        registro.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);
        return registro;
    }
}
