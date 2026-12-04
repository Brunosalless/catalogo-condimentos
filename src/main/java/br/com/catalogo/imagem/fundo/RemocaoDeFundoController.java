package br.com.catalogo.imagem.fundo;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Recebe uma foto e devolve a mesma foto com o fundo trocado por branco (JPG).
 * Nao grava nada: o painel mostra o resultado e so envia ao produto se o usuario salvar.
 * Exige login no painel (ver SegurancaConfig), pois e um processamento pesado.
 */
@RestController
@RequestMapping("/api/imagens")
public class RemocaoDeFundoController {

    private final RemocaoDeFundoService service;

    public RemocaoDeFundoController(RemocaoDeFundoService service) {
        this.service = service;
    }

    @PostMapping(path = "/remover-fundo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = MediaType.IMAGE_JPEG_VALUE)
    public ResponseEntity<byte[]> removerFundo(@RequestPart("arquivo") MultipartFile arquivo) {
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .cacheControl(CacheControl.noStore())
                .body(service.removerFundo(arquivo));
    }
}
