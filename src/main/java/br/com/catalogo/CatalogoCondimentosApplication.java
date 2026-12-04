package br.com.catalogo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

import br.com.catalogo.nuvem.EnderecoDoBanco;

@SpringBootApplication
@ConfigurationPropertiesScan
public class CatalogoCondimentosApplication {

	public static void main(String[] args) {
		// Na nuvem o banco costuma vir como "postgresql://..."; convertemos para o formato do Java.
		EnderecoDoBanco.converter(System.getenv("DATABASE_URL")).forEach(System::setProperty);
		SpringApplication.run(CatalogoCondimentosApplication.class, args);
	}

}
