import {
  abrirDialogo, api, botaoFechar, debounce, el, esqueletos, estadoVazio, formatarPreco, fotoOuVazio,
  listarTodosProdutos, precoEl, toast,
} from './api.js';
import * as carrinho from './carrinho.js';
import { descricaoPacote, vendidoPorPacote } from './carrinho.js';
import { aplicarIcones, icone } from './icones.js';

const ABAS = ['produtos', 'clientes'];

const busca = document.getElementById('busca');
const categorias = document.getElementById('categorias');
const contador = document.getElementById('contador');
const gradeProdutos = document.getElementById('grade-produtos');
const gradeClientes = document.getElementById('grade-clientes');
const dialogoProduto = document.getElementById('dialogo-produto');
const dialogoCliente = document.getElementById('dialogo-cliente');
const dialogoCarrinho = document.getElementById('dialogo-carrinho');
const badgeCarrinho = document.getElementById('badge-carrinho');

/** Funcoes que redesenham o "Adicionar / quantidade" de cada produto quando o carrinho muda. */
const atualizadoresDeCompra = new Set();
let infoLoja = { nomeLoja: 'Produtos Salles' };
let vendedores = [];

let categoriaAtual = '';
let clientesCarregados = false;
let requisicaoProdutos = 0;

// ---------- Navegacao entre abas (via #hash, permite voltar e compartilhar o link) ----------

function abaAtual() {
  const aba = location.hash.slice(1);
  return ABAS.includes(aba) ? aba : 'produtos';
}

function mostrarAba() {
  const aba = abaAtual();
  for (const nome of ABAS) {
    document.getElementById(`aba-${nome}`).hidden = nome !== aba;
  }
  document.querySelectorAll('[data-aba]').forEach((link) => {
    if (link.dataset.aba === aba) link.setAttribute('aria-current', 'page');
    else link.removeAttribute('aria-current');
  });
  if (aba === 'clientes' && !clientesCarregados) carregarClientes();

  // Leva o usuario ao inicio da secao (abaixo do hero) ao trocar de aba.
  if (location.hash) {
    const secao = document.getElementById(`aba-${aba}`);
    const topo = secao.getBoundingClientRect().top + scrollY - document.querySelector('.site-header').offsetHeight;
    scrollTo({ top: Math.max(0, topo), behavior: 'smooth' });
  }
}

// ---------- Produtos ----------

async function carregarCategorias() {
  const lista = await api('/api/produtos/categorias?somenteAtivos=true');
  const chip = (rotulo, valor) => el('button', {
    class: 'chip', type: 'button', 'aria-pressed': String(valor === categoriaAtual),
    onclick: (evento) => {
      categoriaAtual = valor;
      categorias.querySelectorAll('.chip').forEach((c) => c.setAttribute('aria-pressed', String(c === evento.currentTarget)));
      carregarProdutos();
    },
  }, rotulo);
  categorias.replaceChildren(chip('Todos', ''), ...lista.map((c) => chip(c, c)));
  categorias.hidden = lista.length < 2;
}

async function carregarProdutos() {
  const esta = ++requisicaoProdutos; // ignora respostas antigas se o usuario digitar rapido
  gradeProdutos.setAttribute('aria-busy', 'true');
  if (!gradeProdutos.children.length) gradeProdutos.replaceChildren(...esqueletos(8, 'skeleton--produto'));

  const parametros = { somenteAtivos: true };
  if (busca.value.trim()) parametros.busca = busca.value.trim();
  if (categoriaAtual) parametros.categoria = categoriaAtual;

  try {
    const produtos = await listarTodosProdutos(parametros);
    if (esta !== requisicaoProdutos) return;

    const filtrando = Boolean(parametros.busca || parametros.categoria);
    contador.textContent = produtos.length
      ? `${produtos.length} ${produtos.length === 1 ? 'produto' : 'produtos'}`
      : '';
    gradeProdutos.replaceChildren(...(produtos.length
      ? produtos.map(cardProduto)
      : [filtrando
        ? estadoVazio('Nada encontrado', 'Tente outro nome ou categoria.',
          el('button', { class: 'btn btn--secundario', type: 'button', onclick: limparFiltros }, 'Limpar filtros'))
        : estadoVazio('Catálogo em preparação', 'Em breve nossos produtos estarão aqui.')]));
  } finally {
    if (esta === requisicaoProdutos) gradeProdutos.removeAttribute('aria-busy');
  }
}

function limparFiltros() {
  busca.value = '';
  categoriaAtual = '';
  categorias.querySelectorAll('.chip').forEach((c, i) => c.setAttribute('aria-pressed', String(i === 0)));
  carregarProdutos();
}

function cardProduto(produto) {
  return el('article', { class: 'produto-card' },
    el('button', {
      class: 'produto-card__abrir', type: 'button', 'aria-haspopup': 'dialog',
      'aria-label': `Ver detalhes de ${produto.nome} ${produto.unidade}`,
      onclick: () => abrirProduto(produto),
    },
    el('div', { class: 'produto-card__midia' },
      fotoOuVazio(produto.imagemUrl, produto.nome),
      el('span', { class: 'produto-card__tag' }, produto.categoria)),
    el('div', { class: 'produto-card__info' },
      el('h3', { class: 'produto-card__nome' }, produto.nome),
      el('p', { class: 'produto-card__unidade' }, produto.unidade),
      infoPacote(produto),
      precoEl(produto.precoPacote))),
    areaDeCompra(produto));
}

/** "Pacote c/ 12 un. · R$ 1,50/un." ou "Unidade". */
function infoPacote(produto) {
  return el('p', { class: 'pacote-info' },
    el('span', { class: 'pacote-info__selo' }, descricaoPacote(produto)),
    vendidoPorPacote(produto) && el('span', {}, `${formatarPreco(produto.preco)}/un.`));
}

/**
 * Botao "Adicionar" ou seletor de quantidade, sempre em sincronia com o carrinho.
 * Cada area se registra para ser redesenhada quando o carrinho muda.
 */
function areaDeCompra(produto) {
  const area = el('div', { class: 'produto-card__compra' });
  const desenhar = () => {
    if (!area.isConnected && area.dataset.desenhada) return false; // saiu da tela: descarta
    area.dataset.desenhada = 'sim';
    const quantidade = carrinho.quantidadeDe(produto.id);
    area.replaceChildren(quantidade
      ? seletorQuantidade(produto, quantidade)
      : el('button', {
        class: 'btn btn--primario btn--pequeno btn--bloco', type: 'button',
        'aria-label': `Adicionar ${produto.nome} ${produto.unidade} ao carrinho`,
        onclick: () => adicionar(produto),
      }, icone('carrinho'), 'Adicionar'));
    return true;
  };
  atualizadoresDeCompra.add(desenhar);
  desenhar();
  return area;
}

function seletorQuantidade(produto, quantidade) {
  const rotulo = `${produto.nome} ${produto.unidade}`;
  const tipo = vendidoPorPacote(produto) ? 'pacotes' : 'unidades';
  return el('div', { class: 'qtd', role: 'group', 'aria-label': `Quantidade de ${rotulo}` },
    el('button', {
      class: 'qtd__botao', type: 'button', 'aria-label': quantidade === 1 ? `Remover ${rotulo}` : 'Diminuir',
      onclick: () => carrinho.definirQuantidade(produto, quantidade - 1),
    }, icone(quantidade === 1 ? 'lixeira' : 'menos')),
    el('input', {
      class: 'qtd__valor', type: 'number', inputmode: 'numeric', min: '0', max: '999', value: String(quantidade),
      'aria-label': `Quantidade de ${tipo} de ${rotulo}`,
      onchange: (e) => carrinho.definirQuantidade(produto, e.target.value),
    }),
    el('button', {
      class: 'qtd__botao', type: 'button', 'aria-label': 'Aumentar',
      onclick: () => carrinho.definirQuantidade(produto, quantidade + 1),
    }, icone('mais')));
}

function adicionar(produto) {
  carrinho.definirQuantidade(produto, carrinho.quantidadeDe(produto.id) + 1);
  toast(`${produto.nome} ${produto.unidade} adicionado ao carrinho`);
}

function abrirProduto(produto) {
  dialogoProduto.setAttribute('aria-label', produto.nome);
  const compra = areaDeCompra(produto);
  compra.classList.add('detalhe__compra');
  dialogoProduto.replaceChildren(
    botaoFechar(dialogoProduto),
    el('div', { class: 'detalhe' },
      el('div', { class: 'detalhe__midia' }, fotoOuVazio(produto.imagemUrl, produto.nome)),
      el('div', { class: 'detalhe__corpo' },
        el('span', { class: 'detalhe__categoria' }, produto.categoria),
        el('h2', { class: 'detalhe__titulo' }, produto.nome),
        el('p', { class: 'detalhe__unidade' }, produto.unidade),
        el('p', { class: 'detalhe__descricao' }, produto.descricao),
        infoPacote(produto),
        precoEl(produto.precoPacote),
        compra)));
  abrirDialogo(dialogoProduto);
}

// ---------- Clientes ----------

async function carregarClientes() {
  gradeClientes.replaceChildren(...esqueletos(3, 'skeleton--cliente'));
  try {
    const clientes = await api('/api/clientes?somenteAtivos=true');
    clientesCarregados = true;
    gradeClientes.replaceChildren(...(clientes.length
      ? clientes.map(cardCliente)
      : [estadoVazio('Em breve', 'Logo mostraremos aqui os mercados parceiros.')]));
  } catch (erro) {
    gradeClientes.replaceChildren(estadoVazio('Não foi possível carregar', erro.message,
      el('button', { class: 'btn btn--secundario', type: 'button', onclick: carregarClientes }, 'Tentar novamente')));
  }
}

function cardCliente(cliente) {
  const quantidade = cliente.fotos.length;
  return el('button', {
    class: 'cliente-card', type: 'button', 'aria-haspopup': 'dialog',
    onclick: () => abrirCliente(cliente),
  },
  fotoOuVazio(cliente.capaUrl, cliente.nome, 'loja'),
  quantidade > 1 && el('span', { class: 'cliente-card__fotos' }, icone('camera'), `${quantidade} fotos`),
  el('div', { class: 'cliente-card__info' },
    el('h3', { class: 'cliente-card__nome' }, cliente.nome),
    el('p', { class: 'cliente-card__cidade' }, icone('pin'), cliente.cidade)));
}

function abrirCliente(cliente) {
  const fotos = cliente.fotos;
  const trilho = el('div', { class: 'galeria__trilho', tabindex: '0', 'aria-label': `Fotos de ${cliente.nome}` },
    ...(fotos.length
      ? fotos.map((foto, i) => el('img', { src: foto.url, alt: `${cliente.nome} — foto ${i + 1} de ${fotos.length}`, loading: i ? 'lazy' : 'eager' }))
      : [fotoOuVazio(null, cliente.nome, 'loja')]));

  const contadorFotos = el('span', { class: 'galeria__contador', 'aria-live': 'polite' });
  const miniaturas = fotos.map((foto, i) => el('button', {
    type: 'button', 'aria-label': `Ver foto ${i + 1}`, onclick: () => irPara(i),
  }, el('img', { src: foto.url, alt: '', loading: 'lazy' })));

  const indiceAtual = () => Math.round(trilho.scrollLeft / trilho.clientWidth);
  const irPara = (i) => trilho.scrollTo({ left: i * trilho.clientWidth, behavior: 'smooth' });
  const atualizar = () => {
    const i = indiceAtual();
    contadorFotos.textContent = `${i + 1} / ${fotos.length}`;
    miniaturas.forEach((m, j) => m.setAttribute('aria-current', String(i === j)));
  };
  trilho.addEventListener('scroll', debounce(atualizar, 60));
  trilho.addEventListener('keydown', (e) => {
    if (e.key === 'ArrowRight') irPara(Math.min(fotos.length - 1, indiceAtual() + 1));
    if (e.key === 'ArrowLeft') irPara(Math.max(0, indiceAtual() - 1));
  });

  const temVarias = fotos.length > 1;
  const enderecoCompleto = [cliente.endereco, cliente.cidade].filter(Boolean).join(' — ');
  const mapa = `https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(`${cliente.nome} ${cliente.endereco} ${cliente.cidade}`)}`;

  dialogoCliente.setAttribute('aria-label', cliente.nome);
  dialogoCliente.replaceChildren(
    botaoFechar(dialogoCliente),
    el('div', { class: 'galeria' },
      trilho,
      temVarias && el('button', { class: 'galeria__seta galeria__seta--anterior', type: 'button', 'aria-label': 'Foto anterior', onclick: () => irPara(Math.max(0, indiceAtual() - 1)) }, icone('anterior')),
      temVarias && el('button', { class: 'galeria__seta galeria__seta--proxima', type: 'button', 'aria-label': 'Próxima foto', onclick: () => irPara(Math.min(fotos.length - 1, indiceAtual() + 1)) }, icone('proxima')),
      temVarias && contadorFotos),
    temVarias && el('div', { class: 'galeria__miniaturas' }, ...miniaturas),
    el('div', { class: 'cliente-detalhe__corpo' },
      el('h2', { class: 'detalhe__titulo' }, cliente.nome),
      el('p', { class: 'cliente-detalhe__endereco' }, icone('pin'), enderecoCompleto),
      el('p', { class: 'detalhe__descricao' }, cliente.descricao),
      el('div', { class: 'acoes' },
        el('a', { class: 'btn btn--primario', href: mapa, target: '_blank', rel: 'noopener' }, icone('externo'), 'Como chegar'))));
  abrirDialogo(dialogoCliente);
  if (temVarias) atualizar();
}

// ---------- Carrinho ----------

function atualizarIndicadores() {
  const quantidade = carrinho.totalDeItens();
  badgeCarrinho.hidden = quantidade === 0;
  badgeCarrinho.textContent = quantidade > 99 ? '99+' : String(quantidade);
  document.getElementById('abrir-carrinho')
    .setAttribute('aria-label', quantidade ? `Carrinho: ${quantidade} itens` : 'Carrinho vazio');

  // Redesenha as areas de compra visiveis e esquece as que sairam da tela.
  atualizadoresDeCompra.forEach((desenhar) => { if (!desenhar()) atualizadoresDeCompra.delete(desenhar); });
  if (dialogoCarrinho.open) desenharCarrinho();
}

async function abrirCarrinho() {
  desenharCarrinho();
  abrirDialogo(dialogoCarrinho);
  carregarVendedores().then(() => { if (dialogoCarrinho.open) desenharCarrinho(); });
  // Revalida precos e disponibilidade com o catalogo atual.
  try {
    const removidos = carrinho.sincronizar(await listarTodosProdutos({ somenteAtivos: true }));
    if (removidos.length) toast(`Saíram do catálogo e foram removidos: ${removidos.join(', ')}`, 'erro');
  } catch {
    /* sem conexao: mantem os dados salvos */
  }
}

function desenharCarrinho() {
  const itens = carrinho.listar();
  const totalItens = carrinho.totalDeItens();
  const cabecalho = el('div', { class: 'carrinho__topo' },
    el('h2', { class: 'carrinho__titulo', id: 'titulo-carrinho' }, 'Seu pedido'),
    itens.length > 0 && el('p', { class: 'carrinho__resumo' }, `${totalItens} ${totalItens === 1 ? 'item' : 'itens'}`));

  if (!itens.length) {
    dialogoCarrinho.replaceChildren(botaoFechar(dialogoCarrinho), el('div', { class: 'carrinho' }, cabecalho,
      estadoVazio('Carrinho vazio', 'Adicione produtos do catálogo para montar seu pedido.',
        el('button', {
          class: 'btn btn--primario', type: 'button',
          onclick: () => { dialogoCarrinho.close(); location.hash = 'produtos'; },
        }, icone('sacola'), 'Ver produtos'))));
    return;
  }

  // Preserva o que o cliente ja digitou quando a lista e redesenhada.
  const formAnterior = dialogoCarrinho.querySelector('.carrinho__form');
  const salvo = carrinho.lerCliente();
  const valor = (campo) => formAnterior?.elements[campo]?.value ?? salvo[campo] ?? '';

  const lista = el('ul', { class: 'carrinho__lista' }, ...itens.map((item) => {
    const p = item.produto;
    return el('li', { class: 'carrinho-item' },
      el('div', { class: 'carrinho-item__foto' }, fotoOuVazio(p.imagemUrl, p.nome)),
      el('div', { class: 'carrinho-item__info' },
        el('p', { class: 'carrinho-item__nome' }, [p.nome, p.unidade].filter(Boolean).join(' ')),
        el('p', { class: 'carrinho-item__pacote' },
          vendidoPorPacote(p)
            ? `${descricaoPacote(p)} · ${formatarPreco(p.precoPacote)} o pacote`
            : `${formatarPreco(p.preco)} a unidade`),
        seletorQuantidade(p, item.quantidade)),
      el('p', { class: 'carrinho-item__subtotal' }, formatarPreco(carrinho.subtotal(item))));
  }));

  const escolhido = Number(formAnterior?.elements.vendedor?.value || salvo.vendedorId) || null;
  const escolhaVendedor = seletorDeVendedor(escolhido);

  const observacoes = el('textarea', { name: 'observacoes', rows: '2', maxlength: '500', placeholder: 'Ex.: entregar na sexta-feira' });
  observacoes.value = valor('observacoes');

  const form = el('form', { class: 'carrinho__form', novalidate: true, onsubmit: enviarPedido },
    el('label', { class: 'campo' }, el('span', {}, 'Seu nome *'),
      el('input', { name: 'nome', required: true, maxlength: '80', autocomplete: 'name', value: valor('nome') }),
      el('span', { class: 'campo__erro', 'data-erro': 'nome' })),
    el('label', { class: 'campo' }, el('span', {}, 'Mercado / estabelecimento'),
      el('input', { name: 'estabelecimento', maxlength: '120', autocomplete: 'organization', value: valor('estabelecimento') })),
    el('label', { class: 'campo' }, el('span', {}, 'Observações'), observacoes),
    el('button', {
      class: 'btn btn--perigo btn--pequeno', type: 'button',
      onclick: () => { if (confirm('Esvaziar o carrinho?')) carrinho.limpar(); },
    }, icone('lixeira'), 'Esvaziar carrinho'),
    // Rodape fixo: total e botao de envio sempre visiveis enquanto a lista rola.
    el('div', { class: 'carrinho__rodape' },
      !vendedores.length && el('p', { class: 'form__erro' }, 'Nenhum vendedor disponível no momento.'),
      el('div', { class: 'carrinho__total' }, el('span', {}, 'Total'), el('strong', {}, formatarPreco(carrinho.total()))),
      el('button', { class: 'btn btn--whatsapp btn--bloco', type: 'submit', disabled: !vendedores.length },
        icone('whatsapp'), 'Enviar pedido pelo WhatsApp'),
      el('p', { class: 'carrinho__aviso' }, 'Os valores serão confirmados pelo vendedor no WhatsApp.')));

  // Tira o aviso de erro assim que o cliente comeca a digitar o nome.
  form.elements.nome.addEventListener('input', () => {
    form.querySelector('[data-erro="nome"]').textContent = '';
    form.elements.nome.closest('.campo').classList.remove('campo--erro');
  });

  if (escolhaVendedor) form.prepend(escolhaVendedor);
  // A lista fica dentro do form para o rodape fixo (sticky) acompanhar toda a rolagem.
  form.prepend(lista);
  dialogoCarrinho.replaceChildren(botaoFechar(dialogoCarrinho),
    el('div', { class: 'carrinho' }, cabecalho, form));
}

async function carregarVendedores() {
  try {
    vendedores = (await api('/api/vendedores')).filter((v) => v.ativo);
  } catch {
    /* sem conexao: mantem a lista anterior */
  }
}

/** Opcoes "para quem enviar". Com um unico vendedor ele ja vem marcado. */
function seletorDeVendedor(escolhido) {
  if (!vendedores.length) return null;
  return el('fieldset', { class: 'vendedores' },
    el('legend', {}, 'Enviar pedido para *'),
    ...vendedores.map((v) => el('label', { class: 'vendedor-opcao' },
      el('input', {
        type: 'radio', name: 'vendedor', value: String(v.id),
        checked: vendedores.length === 1 || v.id === escolhido,
        onchange: (e) => { e.target.closest('fieldset').querySelector('[data-erro]').textContent = ''; },
      }),
      el('span', {}, v.nome))),
    el('span', { class: 'campo__erro', 'data-erro': 'vendedor', role: 'alert' }));
}

function enviarPedido(evento) {
  evento.preventDefault();
  const form = evento.currentTarget;
  const nome = form.elements.nome.value.trim();
  const erroNome = form.querySelector('[data-erro="nome"]');
  if (!nome) {
    erroNome.textContent = 'Informe seu nome para o vendedor saber quem fez o pedido.';
    erroNome.closest('.campo').classList.add('campo--erro');
    form.elements.nome.focus();
    return;
  }
  const vendedor = vendedores.find((v) => v.id === Number(form.elements.vendedor?.value));
  if (!vendedor) {
    const erro = form.querySelector('[data-erro="vendedor"]');
    if (erro) {
      erro.textContent = 'Escolha para qual vendedor enviar o pedido.';
      erro.closest('fieldset').scrollIntoView({ block: 'center' });
    }
    return;
  }
  const dados = {
    nome,
    estabelecimento: form.elements.estabelecimento.value.trim(),
    observacoes: form.elements.observacoes.value.trim(),
  };
  carrinho.salvarCliente({ nome: dados.nome, estabelecimento: dados.estabelecimento, vendedorId: vendedor.id });

  const mensagem = carrinho.montarMensagem({ loja: infoLoja.nomeLoja, vendedor: vendedor.nome, ...dados });
  window.open(carrinho.linkWhatsapp(vendedor.whatsapp, mensagem), '_blank', 'noopener');
  toast('Pedido pronto! Confira e toque em enviar no WhatsApp.');
}

// ---------- Inicio ----------

async function iniciar() {
  aplicarIcones();
  window.addEventListener('hashchange', mostrarAba);
  busca.addEventListener('input', debounce(carregarProdutos, 300));

  document.getElementById('abrir-carrinho').addEventListener('click', abrirCarrinho);
  carrinho.aoMudar(atualizarIndicadores);
  atualizarIndicadores();

  const info = await api('/api/info').catch(() => null);
  if (info) {
    infoLoja = info;
    document.getElementById('rodape-nome').textContent = info.nomeLoja;
  }

  mostrarAba();
  await Promise.all([carregarCategorias(), carregarProdutos()]);
}

iniciar().catch((erro) => {
  gradeProdutos.replaceChildren(estadoVazio('Não foi possível carregar', erro.message));
  toast('Falha ao carregar o catálogo', 'erro');
});
