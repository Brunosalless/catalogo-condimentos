// Porteiro na Cloudflare: os arquivos do front sao entregues direto pela Cloudflare ("assets").
// So chega aqui o que nao e arquivo (API e painel), e repassamos ao back-end no Render.
// Para o navegador tudo e um endereco so, entao o cookie de login e a protecao CSRF funcionam.

export default {
  async fetch(pedido, env) {
    if (!env.BACKEND_URL || !env.PROXY_SECRET) {
      return new Response('Configure BACKEND_URL e PROXY_SECRET no painel da Cloudflare.', { status: 500 });
    }

    const publico = new URL(pedido.url);
    const destino = new URL(publico.pathname + publico.search, env.BACKEND_URL);

    const cabecalhos = new Headers(pedido.headers);
    cabecalhos.delete('host');
    // "set" substitui qualquer valor que o visitante tenha tentado forjar.
    cabecalhos.set('X-Proxy-Secret', env.PROXY_SECRET);
    cabecalhos.set('X-Cliente-IP', pedido.headers.get('CF-Connecting-IP') ?? '');

    let resposta;
    try {
      resposta = await fetch(destino, {
        method: pedido.method,
        headers: cabecalhos,
        body: ['GET', 'HEAD'].includes(pedido.method) ? undefined : pedido.body,
        redirect: 'manual',
      });
    } catch {
      return new Response('Servidor indisponivel. Tente novamente em um minuto.', { status: 502 });
    }

    // Redirecionamentos do back (ex.: painel -> tela de login) devem apontar para o endereco publico.
    const redirecionamento = resposta.headers.get('Location');
    if (!redirecionamento) {
      return resposta;
    }
    const alvo = new URL(redirecionamento, destino);
    if (alvo.host !== destino.host) {
      return resposta;
    }
    const ajustada = new Response(resposta.body, resposta);
    ajustada.headers.set('Location', publico.origin + alvo.pathname + alvo.search);
    return ajustada;
  },
};
