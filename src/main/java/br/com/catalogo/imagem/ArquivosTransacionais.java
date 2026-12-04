package br.com.catalogo.imagem;

import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Mantem as fotos em disco coerentes com o banco: arquivos so sao apagados depois que a
 * transacao confirma, e arquivos novos sao descartados se ela falhar.
 * Deve ser usado dentro de um metodo @Transactional.
 */
@Component
public class ArquivosTransacionais {

    private final ArmazenamentoImagem armazenamento;

    public ArquivosTransacionais(ArmazenamentoImagem armazenamento) {
        this.armazenamento = armazenamento;
    }

    /** Apaga o arquivo somente se a transacao atual for confirmada. */
    public void excluirAposCommit(String arquivo) {
        if (arquivo == null) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                armazenamento.excluir(arquivo);
            }
        });
    }

    /** Apaga o arquivo recem-gravado se a transacao atual falhar, evitando fotos orfas. */
    public void excluirSeFalhar(String arquivo) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    armazenamento.excluir(arquivo);
                }
            }
        });
    }
}
