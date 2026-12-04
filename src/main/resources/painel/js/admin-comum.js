// Utilidades de formulario compartilhadas pelas telas do painel.

export function mensagemDeErro(erro) {
  if (erro.status === 401) return 'Senha do painel inválida. Informe a senha no topo da página.';
  return erro.message || 'Não foi possível concluir a operação.';
}

export function limparErros(form, caixa) {
  form.querySelectorAll('.campo--erro').forEach((campo) => campo.classList.remove('campo--erro'));
  form.querySelectorAll('[data-erro]').forEach((span) => { span.textContent = ''; });
  caixa.hidden = true;
}

/** Mostra o erro de cada campo ao lado dele e leva o foco ao primeiro campo invalido. */
export function mostrarErros(form, caixa, erro) {
  let primeiro = null;
  for (const [nome, texto] of Object.entries(erro.erros || {})) {
    const span = form.querySelector(`[data-erro="${nome}"]`);
    if (!span) continue;
    span.textContent = texto;
    span.closest('.campo')?.classList.add('campo--erro');
    primeiro ??= form.elements[nome];
  }
  caixa.textContent = mensagemDeErro(erro);
  caixa.hidden = false;
  (primeiro ?? caixa).focus?.();
}

/** Desabilita o botao de envio enquanto a operacao roda, mostrando o progresso. */
export async function comCarregamento(botao, texto, operacao) {
  const original = botao.textContent;
  botao.disabled = true;
  botao.textContent = texto;
  try {
    return await operacao();
  } finally {
    botao.disabled = false;
    botao.textContent = original;
  }
}

/** Da retorno visual ao arrastar arquivos sobre a area de upload. */
export function destacarAoArrastar(area) {
  ['dragenter', 'dragover'].forEach((evento) => area.addEventListener(evento, () => area.classList.add('arrastando')));
  ['dragleave', 'drop'].forEach((evento) => area.addEventListener(evento, () => area.classList.remove('arrastando')));
}
