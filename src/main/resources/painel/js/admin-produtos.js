import {
  abrirDialogo, api, debounce, el, esqueletos, estadoVazio, fotoOuVazio, formatarPreco, listarTodosProdutos, toast,
} from '/js/api.js';
import { comCarregamento, destacarAoArrastar, limparErros, mensagemDeErro, mostrarErros } from './admin-comum.js';
import { icone } from '/js/icones.js';

const lista = document.getElementById('lista-produtos');
const busca = document.getElementById('busca-produtos');
const dialogo = document.getElementById('dialogo-produto');
const form = document.getElementById('form-produto');
const caixaErro = document.getElementById('erro-produto');
const preview = document.getElementById('preview-produto');
const statusFoto = document.getElementById('status-foto');
const CHAVE_REMOVER_FUNDO = 'catalogo.removerFundo';

// Estado do formulario aberto.
let emEdicao = null;
let removerFoto = false;
let urlPreview = null;

// Foto nova escolhida: a original (ja girada/reduzida) e a versao com fundo branco.
let fotoOriginal = null;
let fotoSemFundo = null;
let remocaoEmAndamento = null; // Promise enquanto o servidor processa
let versaoFoto = 0;            // descarta respostas de uma foto que ja foi trocada
let servidorRemoveFundo = true; // falso em servidores sem o modelo de IA

export function iniciarProdutos() {
  document.getElementById('novo-produto').addEventListener('click', () => abrirForm());
  busca.addEventListener('input', debounce(carregarProdutos, 300));
  form.elements.foto.addEventListener('change', aoEscolherFoto);
  form.elements.removerFundo.addEventListener('change', () => {
    lembrarPreferencia(form.elements.removerFundo.checked);
    atualizarFotoEscolhida();
  });
  form.addEventListener('submit', salvar);
  dialogo.addEventListener('close', () => { versaoFoto++; liberarPreview(); });
  destacarAoArrastar(form.querySelector('.upload'));
  api('/api/info').then((info) => {
    servidorRemoveFundo = info.remocaoFundo;
    form.elements.removerFundo.closest('label').hidden = !servidorRemoveFundo;
  }).catch(() => {});
}

function preferenciaRemoverFundo() {
  try { return localStorage.getItem(CHAVE_REMOVER_FUNDO) !== 'nao'; } catch { return true; }
}

function lembrarPreferencia(ativo) {
  try { localStorage.setItem(CHAVE_REMOVER_FUNDO, ativo ? 'sim' : 'nao'); } catch { /* sem armazenamento */ }
}

export async function carregarProdutos() {
  if (!lista.children.length) lista.replaceChildren(...esqueletos(4, 'skeleton--linha'));
  const parametros = busca.value.trim() ? { busca: busca.value.trim() } : {};
  const produtos = await listarTodosProdutos(parametros);
  lista.replaceChildren(...(produtos.length
    ? produtos.map(item)
    : [estadoVazio(parametros.busca ? 'Nada encontrado' : 'Nenhum produto ainda',
      parametros.busca ? 'Tente outro termo de busca.' : 'Cadastre o primeiro produto do catálogo.',
      !parametros.busca && el('button', { class: 'btn btn--primario', type: 'button', onclick: () => abrirForm() },
        icone('mais'), 'Novo produto'))]));
}

function item(produto) {
  return el('article', { class: 'item' },
    el('div', { class: 'item__thumb' }, fotoOuVazio(produto.imagemUrl, produto.nome)),
    el('div', {},
      el('h3', { class: 'item__titulo' }, produto.nome),
      el('p', { class: 'item__meta' },
        el('span', { class: 'preco-lista' }, formatarPreco(produto.preco), ' /un.'),
        el('span', {}, produto.unidadesPorPacote > 1 ? `Pacote c/ ${produto.unidadesPorPacote}` : 'Vende por unidade'),
        el('span', {}, produto.categoria),
        produto.unidade && el('span', {}, produto.unidade),
        el('span', { class: `status status--${produto.ativo ? 'ativo' : 'inativo'}` },
          produto.ativo ? 'No catálogo' : 'Oculto'))),
    el('div', { class: 'item__acoes' },
      el('button', { class: 'btn btn--secundario btn--pequeno', type: 'button', onclick: () => abrirForm(produto) },
        icone('editar'), 'Editar'),
      el('button', {
        class: 'btn btn--perigo btn--pequeno', type: 'button', 'aria-label': `Excluir ${produto.nome}`,
        onclick: () => excluir(produto),
      }, icone('lixeira'))));
}

// ---------- Formulario ----------

async function abrirForm(produto = null) {
  emEdicao = produto;
  removerFoto = false;
  fotoOriginal = null;
  fotoSemFundo = null;
  remocaoEmAndamento = null;
  versaoFoto++;
  form.reset();
  form.elements.removerFundo.checked = servidorRemoveFundo && preferenciaRemoverFundo();
  mostrarStatus('');
  limparErros(form, caixaErro);
  document.getElementById('titulo-form-produto').textContent = produto ? 'Editar produto' : 'Novo produto';

  if (produto) {
    for (const campo of ['nome', 'categoria', 'preco', 'unidade', 'descricao']) {
      form.elements[campo].value = produto[campo] ?? '';
    }
    form.elements.ativo.checked = produto.ativo;
    form.elements.unidadesPorPacote.value = produto.unidadesPorPacote;
  }
  mostrarPreview(produto?.imagemUrl);

  const categorias = await api('/api/produtos/categorias').catch(() => []);
  document.getElementById('lista-categorias').replaceChildren(...categorias.map((c) => el('option', { value: c })));
  abrirDialogo(dialogo);
  form.elements.nome.focus();
}

function mostrarPreview(url, { carregando = false } = {}) {
  if (!url) {
    preview.replaceChildren();
    return;
  }
  // Foto ja salva e ainda nao trocada: oferece remover o fundo dela tambem.
  const fotoSalvaSemTroca = servidorRemoveFundo && !fotoOriginal && emEdicao?.imagemUrl === url;
  const foto = el('div', { class: `foto-item foto-item--capa${carregando ? ' foto-item--carregando' : ''}` },
    el('img', { src: url, alt: 'Foto do produto' }),
    carregando && el('span', { class: 'foto-item__girando', 'aria-hidden': 'true' }),
    el('div', { class: 'foto-item__acoes' },
      el('button', { class: 'remover', type: 'button', 'aria-label': 'Remover foto', onclick: aoRemoverFoto },
        icone('lixeira'))));
  const botaoRemoverFundo = fotoSalvaSemTroca && el('button', {
    class: 'btn btn--secundario btn--pequeno', type: 'button', onclick: removerFundoDaFotoAtual,
  }, 'Remover fundo desta foto');
  preview.replaceChildren(...[foto, botaoRemoverFundo].filter(Boolean));
}

async function aoEscolherFoto() {
  const arquivo = form.elements.foto.files[0];
  if (!arquivo) return;
  form.elements.foto.value = ''; // permite escolher o mesmo arquivo de novo
  removerFoto = false;
  try {
    fotoOriginal = await normalizarFoto(arquivo);
  } catch {
    fotoOriginal = arquivo; // navegador nao conseguiu abrir: envia como esta e o servidor valida
  }
  fotoSemFundo = null;
  await atualizarFotoEscolhida();
}

async function removerFundoDaFotoAtual() {
  try {
    const resposta = await fetch(emEdicao.imagemUrl);
    fotoOriginal = await resposta.blob();
  } catch {
    mostrarStatus('Não foi possível abrir a foto atual.', 'erro');
    return;
  }
  fotoSemFundo = null;
  form.elements.removerFundo.checked = true;
  await atualizarFotoEscolhida();
}

/**
 * Corrige a rotacao das fotos de celular (EXIF), reduz para no maximo 2000 px e converte em JPG.
 * Assim o envio fica leve e o servidor recebe a foto "em pe" como aparece na tela.
 */
async function normalizarFoto(arquivo, ladoMaximo = 2000) {
  const bitmap = await createImageBitmap(arquivo, { imageOrientation: 'from-image' });
  const escala = Math.min(1, ladoMaximo / Math.max(bitmap.width, bitmap.height));
  const canvas = document.createElement('canvas');
  canvas.width = Math.round(bitmap.width * escala);
  canvas.height = Math.round(bitmap.height * escala);
  const contexto = canvas.getContext('2d');
  contexto.fillStyle = '#fff'; // PNG transparente vira fundo branco
  contexto.fillRect(0, 0, canvas.width, canvas.height);
  contexto.drawImage(bitmap, 0, 0, canvas.width, canvas.height);
  bitmap.close();
  return new Promise((resolver, rejeitar) => canvas.toBlob(
    (blob) => (blob ? resolver(blob) : rejeitar(new Error('Falha ao preparar a foto'))), 'image/jpeg', 0.92));
}

/** Mostra a foto escolhida conforme a opcao "remover fundo", processando no servidor se preciso. */
async function atualizarFotoEscolhida() {
  if (!fotoOriginal) return;
  if (!form.elements.removerFundo.checked) {
    exibirBlob(fotoOriginal);
    mostrarStatus(servidorRemoveFundo ? 'Será usada a foto original.' : '');
    return;
  }
  if (fotoSemFundo) {
    exibirBlob(fotoSemFundo);
    mostrarStatus('Fundo removido. Se o recorte não ficou bom, desmarque a opção acima para usar a original.', 'ok');
    return;
  }

  const versao = ++versaoFoto;
  exibirBlob(fotoOriginal, { carregando: true });
  mostrarStatus('Removendo o fundo... isso leva alguns segundos.');
  const corpo = new FormData();
  corpo.append('arquivo', fotoOriginal, 'foto.jpg');
  remocaoEmAndamento = api('/api/imagens/remover-fundo', { metodo: 'POST', corpo, resposta: 'blob' });
  try {
    const resultado = await remocaoEmAndamento;
    if (versao !== versaoFoto) return;
    fotoSemFundo = resultado;
    exibirBlob(fotoSemFundo);
    mostrarStatus('Fundo removido. Se o recorte não ficou bom, desmarque a opção acima para usar a original.', 'ok');
  } catch (erro) {
    if (versao !== versaoFoto) return;
    exibirBlob(fotoOriginal);
    mostrarStatus(`Não foi possível remover o fundo: ${mensagemDeErro(erro)} A foto original será usada.`, 'erro');
  } finally {
    if (versao === versaoFoto) remocaoEmAndamento = null;
  }
}

function exibirBlob(blob, opcoes) {
  liberarPreview();
  urlPreview = URL.createObjectURL(blob);
  mostrarPreview(urlPreview, opcoes);
}

function mostrarStatus(texto, tipo = '') {
  statusFoto.textContent = texto;
  statusFoto.className = `foto-status${tipo ? ` foto-status--${tipo}` : ''}`;
  statusFoto.hidden = !texto;
}

/** Foto que sera enviada ao salvar: a sem fundo (se marcada e pronta) ou a original. */
function fotoParaEnviar() {
  if (!fotoOriginal) return null;
  return form.elements.removerFundo.checked && fotoSemFundo ? fotoSemFundo : fotoOriginal;
}

function aoRemoverFoto() {
  versaoFoto++;
  fotoOriginal = null;
  fotoSemFundo = null;
  removerFoto = Boolean(emEdicao?.imagemUrl);
  liberarPreview();
  mostrarPreview(null);
  mostrarStatus('');
}

function liberarPreview() {
  if (urlPreview) URL.revokeObjectURL(urlPreview);
  urlPreview = null;
}

async function salvar(evento) {
  evento.preventDefault();
  limparErros(form, caixaErro);
  const dados = {
    nome: form.elements.nome.value,
    categoria: form.elements.categoria.value,
    preco: form.elements.preco.value === '' ? null : Number(form.elements.preco.value),
    unidade: form.elements.unidade.value,
    descricao: form.elements.descricao.value,
    ativo: form.elements.ativo.checked,
    // Vazio = o servidor calcula pela regra de pacotes.
    unidadesPorPacote: form.elements.unidadesPorPacote.value === '' ? null : Number(form.elements.unidadesPorPacote.value),
  };

  await comCarregamento(form.querySelector('[type="submit"]'), 'Salvando...', async () => {
    try {
      // Se o fundo ainda esta sendo removido, espera terminar para enviar a versao certa.
      if (remocaoEmAndamento) await remocaoEmAndamento.catch(() => null);
      const eraNovo = !emEdicao;
      const salvo = emEdicao
        ? await api(`/api/produtos/${emEdicao.id}`, { metodo: 'PUT', json: dados })
        : await api('/api/produtos', { metodo: 'POST', json: dados });
      // Se o envio da foto falhar, um novo "Salvar" atualiza este produto em vez de duplicar.
      emEdicao = salvo;

      const arquivo = fotoParaEnviar();
      if (arquivo) {
        const corpo = new FormData();
        corpo.append('arquivo', arquivo, 'foto.jpg');
        await api(`/api/produtos/${salvo.id}/imagem`, { metodo: 'PUT', corpo });
      } else if (removerFoto) {
        await api(`/api/produtos/${salvo.id}/imagem`, { metodo: 'DELETE' });
      }

      dialogo.close();
      toast(eraNovo ? 'Produto cadastrado!' : 'Produto atualizado!');
      await carregarProdutos();
    } catch (erro) {
      mostrarErros(form, caixaErro, erro);
    }
  });
}

async function excluir(produto) {
  if (!confirm(`Excluir "${produto.nome}"? Esta ação não pode ser desfeita.`)) return;
  try {
    await api(`/api/produtos/${produto.id}`, { metodo: 'DELETE' });
    toast('Produto excluído.');
    await carregarProdutos();
  } catch (erro) {
    toast(mensagemDeErro(erro), 'erro');
  }
}
