package br.com.catalogo.vendedor;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.catalogo.comum.excecao.RecursoNaoEncontradoException;
import br.com.catalogo.comum.excecao.RegraNegocioException;

/**
 * Regras de negocio do cadastro de vendedores.
 */
@Service
@Transactional(readOnly = true)
public class VendedorService {

    private final VendedorRepository repository;

    public VendedorService(VendedorRepository repository) {
        this.repository = repository;
    }

    public List<VendedorResponse> listar(boolean somenteAtivos) {
        List<Vendedor> vendedores = somenteAtivos
                ? repository.findByAtivoTrueOrderByNomeAsc()
                : repository.findAllByOrderByNomeAsc();
        return vendedores.stream().map(VendedorResponse::de).toList();
    }

    @Transactional
    public VendedorResponse criar(VendedorRequest request) {
        exigirNumeroLivre(request.whatsapp(), null);
        Vendedor vendedor = new Vendedor(request.nome(), request.whatsapp(), request.ativoOuPadrao());
        return VendedorResponse.de(repository.save(vendedor));
    }

    @Transactional
    public VendedorResponse atualizar(Long id, VendedorRequest request) {
        Vendedor vendedor = buscar(id);
        exigirNumeroLivre(request.whatsapp(), id);
        vendedor.atualizarDados(request.nome(), request.whatsapp(), request.ativoOuPadrao());
        return VendedorResponse.de(repository.saveAndFlush(vendedor));
    }

    @Transactional
    public void excluir(Long id) {
        repository.delete(buscar(id));
    }

    private Vendedor buscar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Vendedor %d nao encontrado".formatted(id)));
    }

    private void exigirNumeroLivre(String whatsapp, Long idAtual) {
        repository.findByWhatsapp(Vendedor.normalizarWhatsapp(whatsapp))
                .filter(outro -> !outro.getId().equals(idAtual))
                .ifPresent(outro -> {
                    throw new RegraNegocioException("Este WhatsApp ja esta cadastrado para " + outro.getNome());
                });
    }
}
