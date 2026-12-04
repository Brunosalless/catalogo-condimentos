// Funcoes compartilhadas entre o catalogo e o painel.
import { icone } from './icones.js';

const numero = new Intl.NumberFormat('pt-BR', { minimumFractionDigits: 2, maximumFractionDigits: 2 });

export class ErroApi extends Error {
  constructor(problema, status) {
    super(problema?.detail || `Erro ${status}`);
    this.status = status;
    this.erros = problema?.erros || {};
  }
}

/**
 * Token anti-CSRF que o servidor guarda no cookie XSRF-TOKEN. So paginas deste site conseguem le-lo,
 * entao um site malicioso nao consegue fazer alteracoes "em nome" de quem esta logado no painel.
 */
export function cabecalhoCsrf() {
  const cookie = document.cookie.split('; ').find((parte) => parte.startsWith('XSRF-TOKEN='));
  return cookie ? { 'X-XSRF-TOKEN': decodeURIComponent(cookie.slice('XSRF-TOKEN='.length)) } : {};
}

/**
 * Chama a API e devolve o JSON (ou um Blob, com resposta: 'blob'); lanca ErroApi com os detalhes em caso de falha.
 */
export async function api(url, { metodo = 'GET', json, corpo, resposta: formato = 'json' } = {}) {
  const headers = metodo === 'GET' ? {} : cabecalhoCsrf();
  if (json !== undefined) headers['Content-Type'] = 'application/json';

  const resposta = await fetch(url, {
    method: metodo,
    headers,
    credentials: 'same-origin',
    body: json !== undefined ? JSON.stringify(json) : corpo,
  });

  // Sessao do painel expirou: volta para a tela de login.
  const painel = document.body.dataset.painel;
  if (resposta.status === 401 && painel) {
    window.location.assign(`${painel}/entrar`);
    return new Promise(() => {}); // a pagina vai trocar; nao continua o fluxo
  }

  if (resposta.status === 204) return null;
  if (resposta.ok && formato === 'blob') return resposta.blob();
  const dados = await resposta.json().catch(() => null);
  if (!resposta.ok) throw new ErroApi(dados, resposta.status);
  return dados;
}

/** Busca todas as paginas de produtos. */
export async function listarTodosProdutos(parametros = {}) {
  const produtos = [];
  let pagina = 0;
  let total = 1;
  while (pagina < total) {
    const query = new URLSearchParams({ ...parametros, page: pagina, size: 100 });
    const resposta = await api(`/api/produtos?${query}`);
    produtos.push(...resposta.conteudo);
    total = resposta.totalPaginas;
    pagina++;
  }
  return produtos;
}

/** Cria um elemento de forma segura (texto sempre via textContent, sem innerHTML). */
export function el(tag, atributos = {}, ...filhos) {
  const elemento = document.createElement(tag);
  for (const [nome, valor] of Object.entries(atributos)) {
    if (valor === null || valor === undefined || valor === false) continue;
    if (nome.startsWith('on')) elemento.addEventListener(nome.slice(2), valor);
    else if (nome === 'class') elemento.className = valor;
    else elemento.setAttribute(nome, valor === true ? '' : valor);
  }
  for (const filho of filhos.flat()) {
    if (filho === null || filho === undefined || filho === false || filho === '') continue;
    elemento.append(filho instanceof Node ? filho : document.createTextNode(String(filho)));
  }
  return elemento;
}

export function formatarPreco(valor) {
  return `R$ ${numero.format(valor)}`;
}

export function precoEl(valor, classe = 'preco') {
  return el('p', { class: classe, 'aria-label': formatarPreco(valor) }, el('small', {}, 'R$'), numero.format(valor));
}

/** Foto com carregamento sob demanda, ou um placeholder ilustrado quando nao ha foto. */
export function fotoOuVazio(url, alt, iconeVazio = 'pimenta') {
  if (url) return el('img', { src: url, alt, loading: 'lazy', decoding: 'async' });
  return el('div', { class: 'sem-foto', role: 'img', 'aria-label': `${alt} (sem foto)` }, icone(iconeVazio));
}

export function debounce(fn, ms = 250) {
  let timer;
  return (...args) => { clearTimeout(timer); timer = setTimeout(() => fn(...args), ms); };
}

// ---------- Dialogos ----------

/** Abre um <dialog> modal, travando a rolagem da pagina e fechando ao clicar fora. */
export function abrirDialogo(dialogo) {
  if (!dialogo.dataset.configurado) {
    dialogo.dataset.configurado = 'sim';
    dialogo.addEventListener('close', () => document.documentElement.classList.remove('modal-aberto'));
    dialogo.addEventListener('click', (evento) => { if (evento.target === dialogo) dialogo.close(); });
  }
  document.documentElement.classList.add('modal-aberto');
  dialogo.showModal();
}

export function botaoFechar(dialogo) {
  return el('button', { class: 'sheet__fechar', type: 'button', 'aria-label': 'Fechar', onclick: () => dialogo.close() },
    icone('fechar'));
}

// ---------- Avisos ----------

let avisoAtual;

/** Mostra um aviso curto e acessivel (lido por leitores de tela). */
export function toast(texto, tipo = 'ok') {
  avisoAtual?.remove();
  avisoAtual = el('div', { class: `toast toast--${tipo}`, role: tipo === 'erro' ? 'alert' : 'status' }, texto);
  document.body.append(avisoAtual);
  const este = avisoAtual;
  setTimeout(() => este.remove(), 4000);
}

/** Esqueletos exibidos enquanto os dados carregam. */
export function esqueletos(quantidade, classe) {
  return Array.from({ length: quantidade }, () => el('div', { class: `skeleton ${classe}`, 'aria-hidden': 'true' }));
}

export function estadoVazio(titulo, texto, acao) {
  return el('div', { class: 'estado-vazio' }, icone('pimenta'), el('h3', {}, titulo), el('p', {}, texto), acao);
}
