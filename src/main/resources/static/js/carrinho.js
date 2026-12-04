// Carrinho de pedido do cliente. Fica salvo neste aparelho (localStorage), para nao perder
// os itens se a pagina for recarregada; nada e enviado ao servidor.
import { formatarPreco } from './api.js';

const CHAVE = 'salles.carrinho';
const CHAVE_CLIENTE = 'salles.cliente';
const ouvintes = new Set();

/** Mapa id -> { quantidade, produto } ; quantidade = numero de pacotes (ou unidades). */
let itens = carregar();

function carregar() {
  try {
    const salvo = JSON.parse(localStorage.getItem(CHAVE) || '[]');
    return new Map(salvo.filter((i) => i?.produto?.id && i.quantidade > 0).map((i) => [i.produto.id, i]));
  } catch {
    return new Map();
  }
}

function salvar() {
  try { localStorage.setItem(CHAVE, JSON.stringify([...itens.values()])); } catch { /* sem armazenamento */ }
  ouvintes.forEach((ouvinte) => ouvinte());
}

/** Guarda so o necessario do produto (o preco e revalidado ao abrir o carrinho). */
function resumo(produto) {
  const { id, nome, unidade, preco, unidadesPorPacote, precoPacote, imagemUrl } = produto;
  return { id, nome, unidade, preco, unidadesPorPacote, precoPacote, imagemUrl };
}

export function aoMudar(ouvinte) {
  ouvintes.add(ouvinte);
}

export function quantidadeDe(id) {
  return itens.get(id)?.quantidade ?? 0;
}

export function definirQuantidade(produto, quantidade) {
  const valor = Math.max(0, Math.min(999, Math.floor(Number(quantidade) || 0)));
  if (valor === 0) itens.delete(produto.id);
  else itens.set(produto.id, { quantidade: valor, produto: resumo(produto) });
  salvar();
}

export function listar() {
  return [...itens.values()];
}

export function limpar() {
  itens.clear();
  salvar();
}

export function totalDeItens() {
  return listar().reduce((soma, item) => soma + item.quantidade, 0);
}

export function subtotal(item) {
  return item.quantidade * item.produto.precoPacote;
}

export function total() {
  return listar().reduce((soma, item) => soma + subtotal(item), 0);
}

/** Atualiza precos/nomes com os dados atuais do catalogo e remove o que saiu de linha. */
export function sincronizar(produtosAtuais) {
  const porId = new Map(produtosAtuais.map((p) => [p.id, p]));
  const removidos = [];
  for (const [id, item] of itens) {
    const atual = porId.get(id);
    if (atual) item.produto = resumo(atual);
    else { removidos.push(item.produto.nome); itens.delete(id); }
  }
  salvar();
  return removidos;
}

// ---------- Descricao do pacote ----------

export function vendidoPorPacote(produto) {
  return produto.unidadesPorPacote > 1;
}

/** Ex.: "Pacote c/ 12 un." ou "Unidade". */
export function descricaoPacote(produto) {
  return vendidoPorPacote(produto) ? `Pacote c/ ${produto.unidadesPorPacote} un.` : 'Unidade';
}

/** Ex.: "3 pacotes" / "1 pacote" / "2 unidades". */
export function descricaoQuantidade(produto, quantidade) {
  if (vendidoPorPacote(produto)) return `${quantidade} ${quantidade === 1 ? 'pacote' : 'pacotes'}`;
  return `${quantidade} ${quantidade === 1 ? 'unidade' : 'unidades'}`;
}

// ---------- Dados do cliente (lembrados neste aparelho) ----------

export function lerCliente() {
  try { return JSON.parse(localStorage.getItem(CHAVE_CLIENTE) || '{}'); } catch { return {}; }
}

export function salvarCliente(dados) {
  try { localStorage.setItem(CHAVE_CLIENTE, JSON.stringify(dados)); } catch { /* sem armazenamento */ }
}

// ---------- Mensagem para o WhatsApp ----------

export function montarMensagem({ loja, vendedor, nome, estabelecimento, observacoes }) {
  const linhas = [`*Pedido — ${loja}*`, ''];
  if (vendedor) linhas.push(`*Vendedor:* ${vendedor}`);
  linhas.push(`*Cliente:* ${nome}`);
  if (estabelecimento) linhas.push(`*Estabelecimento:* ${estabelecimento}`);
  linhas.push('', '*Itens:*');

  listar().forEach((item) => {
    const p = item.produto;
    const nomeCompleto = [p.nome, p.unidade].filter(Boolean).join(' ');
    const detalhe = vendidoPorPacote(p)
      ? `${descricaoQuantidade(p, item.quantidade)} de ${p.unidadesPorPacote} un. (${item.quantidade * p.unidadesPorPacote} un.)`
      : descricaoQuantidade(p, item.quantidade);
    linhas.push(`• ${nomeCompleto} — ${detalhe} — ${formatarPreco(subtotal(item))}`);
  });

  linhas.push('', `*Total: ${formatarPreco(total())}*`);
  if (observacoes) linhas.push('', `*Observações:* ${observacoes}`);
  return linhas.join('\n');
}

export function linkWhatsapp(numero, mensagem) {
  return `https://wa.me/${numero}?text=${encodeURIComponent(mensagem)}`;
}
