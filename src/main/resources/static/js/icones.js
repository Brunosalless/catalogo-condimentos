// Icones SVG (traco 2px, 24x24). O markup e fixo — nunca contem dados do usuario.

const DESENHOS = {
  busca: '<circle cx="11" cy="11" r="7"/><path d="m20 20-3.5-3.5"/>',
  sacola: '<path d="M5 8h14l-1.2 12H6.2L5 8Z"/><path d="M9 8a3 3 0 0 1 6 0"/>',
  loja: '<path d="M3 9l1.6-5h14.8L21 9"/><path d="M4.5 9.5V20h15V9.5"/><path d="M3 9a3 3 0 0 0 6 0 3 3 0 0 0 6 0 3 3 0 0 0 6 0"/><path d="M10 20v-5h4v5"/>',
  pin: '<path d="M12 21s-7-6.2-7-11a7 7 0 0 1 14 0c0 4.8-7 11-7 11Z"/><circle cx="12" cy="10" r="2.5"/>',
  camera: '<path d="M4 8h3l2-3h6l2 3h3v11H4z"/><circle cx="12" cy="13" r="3.5"/>',
  fechar: '<path d="M6 6l12 12M18 6 6 18"/>',
  anterior: '<path d="m15 5-7 7 7 7"/>',
  proxima: '<path d="m9 5 7 7-7 7"/>',
  estrela: '<path d="m12 3 2.8 5.8 6.2.9-4.5 4.4 1 6.3L12 17.5l-5.5 2.9 1-6.3L3 9.7l6.2-.9z"/>',
  lixeira: '<path d="M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13"/>',
  mais: '<path d="M12 5v14M5 12h14"/>',
  menos: '<path d="M5 12h14"/>',
  carrinho: '<circle cx="9" cy="20" r="1.4"/><circle cx="17" cy="20" r="1.4"/><path d="M3 4h2.2l2.3 11h10.8l2-8H6.3"/>',
  whatsapp: '<path d="M4 20l1.2-3.8A8.2 8.2 0 1 1 8 18.9L4 20z"/><path d="M9.2 8.8c-.3 2.9 3.1 6.3 6 6l.9-1.4-2-1.1-.9.8a4.4 4.4 0 0 1-2.2-2.2l.8-.9-1.1-2-1.5.8z" fill="currentColor" stroke="none"/>',
  upload: '<path d="M12 16V4m0 0L7 9m5-5 5 5"/><path d="M4 16v4h16v-4"/>',
  editar: '<path d="M4 20h4L19 9l-4-4L4 16v4z"/><path d="m13.5 6.5 4 4"/>',
  externo: '<path d="M14 4h6v6M20 4l-9 9"/><path d="M18 14v6H4V6h6"/>',
  sair: '<path d="M14 4h5v16h-5"/><path d="M10 8l-4 4 4 4M6 12h10"/>',
  pessoa: '<circle cx="12" cy="8" r="4"/><path d="M4 21c0-4.4 3.6-7 8-7s8 2.6 8 7"/>',
  cadeado: '<rect x="5" y="11" width="14" height="9" rx="2"/><path d="M8 11V8a4 4 0 0 1 8 0v3"/>',
  olho: '<path d="M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7S2 12 2 12z"/><circle cx="12" cy="12" r="3"/>',
  pimenta: '<path d="M15.6 7c-3.1.2-5.4 2.6-6.8 6.3-1.1 3-2.7 5-5.6 6.3 5 1.6 10.6.1 13.4-3.9 2-2.8 2.3-6 1.2-8.3z" fill="currentColor" stroke="none"/><path d="M15.8 7.2c0-2 1.1-3.3 3.2-3.7"/>',
};

export function icone(nome) {
  const modelo = document.createElement('template');
  modelo.innerHTML = `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"
    stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" focusable="false">${DESENHOS[nome]}</svg>`;
  return modelo.content.firstElementChild;
}

/** Substitui os elementos <i data-icone="nome"> do HTML pelo SVG correspondente. */
export function aplicarIcones(raiz = document) {
  raiz.querySelectorAll('i[data-icone]').forEach((marcador) => marcador.replaceWith(icone(marcador.dataset.icone)));
}
