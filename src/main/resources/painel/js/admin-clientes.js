import { abrirDialogo, api, el, esqueletos, estadoVazio, fotoOuVazio, toast } from '/js/api.js';
import { comCarregamento, destacarAoArrastar, limparErros, mensagemDeErro, mostrarErros } from './admin-comum.js';
import { icone } from '/js/icones.js';

const MAX_FOTOS = 12;

const lista = document.getElementById('lista-clientes');
const dialogo = document.getElementById('dialogo-cliente');
const form = document.getElementById('form-cliente');
const caixaErro = document.getElementById('erro-cliente');
const grade = document.getElementById('fotos-cliente');
const contador = document.getElementById('contador-fotos');
const upload = document.getElementById('upload-cliente');

/*
 * Estado do formulario. As mudancas nas fotos so sao enviadas ao clicar em "Salvar",
 * assim "Cancelar" realmente descarta tudo.
 */
let emEdicao = null;
let fotosSalvas = [];        // [{ id, url }] vindas do servidor
let paraRemover = new Set(); // ids de fotos salvas marcadas para remocao
let capaEscolhida = null;    // id de uma foto salva escolhida como capa
let novasFotos = [];         // [{ arquivo, url }] ainda nao enviadas

export function iniciarClientes() {
  document.getElementById('novo-cliente').addEventListener('click', () => abrirForm());
  form.elements.fotos.addEventListener('change', aoEscolherFotos);
  form.addEventListener('submit', salvar);
  dialogo.addEventListener('close', liberarPreviews);
  destacarAoArrastar(upload);
}

export async function carregarClientes() {
  if (!lista.children.length) lista.replaceChildren(...esqueletos(3, 'skeleton--linha'));
  const clientes = await api('/api/clientes');
  lista.replaceChildren(...(clientes.length
    ? clientes.map(item)
    : [estadoVazio('Nenhum cliente ainda', 'Cadastre os mercados parceiros com fotos para mostrar aos clientes.',
      el('button', { class: 'btn btn--primario', type: 'button', onclick: () => abrirForm() }, icone('mais'), 'Novo cliente'))]));
}

function item(cliente) {
  const quantidade = cliente.fotos.length;
  return el('article', { class: 'item' },
    el('div', { class: 'item__thumb' }, fotoOuVazio(cliente.capaUrl, cliente.nome, 'loja')),
    el('div', {},
      el('h3', { class: 'item__titulo' }, cliente.nome),
      el('p', { class: 'item__meta' },
        el('span', {}, cliente.cidade),
        el('span', {}, quantidade === 1 ? '1 foto' : `${quantidade} fotos`),
        el('span', { class: `status status--${cliente.ativo ? 'ativo' : 'inativo'}` },
          cliente.ativo ? 'Visível' : 'Oculto'))),
    el('div', { class: 'item__acoes' },
      el('button', { class: 'btn btn--secundario btn--pequeno', type: 'button', onclick: () => abrirForm(cliente) },
        icone('editar'), 'Editar'),
      el('button', {
        class: 'btn btn--perigo btn--pequeno', type: 'button', 'aria-label': `Excluir ${cliente.nome}`,
        onclick: () => excluir(cliente),
      }, icone('lixeira'))));
}

// ---------- Formulario ----------

function abrirForm(cliente = null) {
  emEdicao = cliente;
  fotosSalvas = cliente ? [...cliente.fotos] : [];
  paraRemover = new Set();
  capaEscolhida = null;
  liberarPreviews();
  novasFotos = [];

  form.reset();
  limparErros(form, caixaErro);
  document.getElementById('titulo-form-cliente').textContent = cliente ? 'Editar cliente' : 'Novo cliente';
  if (cliente) {
    for (const campo of ['nome', 'cidade', 'endereco', 'descricao']) form.elements[campo].value = cliente[campo] ?? '';
    form.elements.ativo.checked = cliente.ativo;
  }
  renderizarFotos();
  abrirDialogo(dialogo);
  form.elements.nome.focus();
}

function fotosMantidas() {
  return fotosSalvas.filter((foto) => !paraRemover.has(foto.id));
}

/** A capa e a escolhida pelo usuario, ou a primeira foto (salva ou nova). */
function idDaCapa() {
  const mantidas = fotosMantidas();
  if (capaEscolhida && mantidas.some((f) => f.id === capaEscolhida)) return capaEscolhida;
  return mantidas[0]?.id ?? null;
}

function renderizarFotos() {
  const mantidas = fotosMantidas();
  const total = mantidas.length + novasFotos.length;
  const capa = idDaCapa();

  contador.textContent = `(${total}/${MAX_FOTOS})`;
  upload.hidden = total >= MAX_FOTOS;

  const itensSalvos = mantidas.map((foto) => {
    const ehCapa = foto.id === capa;
    return el('div', { class: `foto-item${ehCapa ? ' foto-item--capa' : ''}` },
      el('img', { src: foto.url, alt: ehCapa ? 'Foto de capa' : 'Foto do mercado' }),
      ehCapa && el('span', { class: 'foto-item__selo' }, 'Capa'),
      el('div', { class: 'foto-item__acoes' },
        !ehCapa && el('button', {
          type: 'button', 'aria-label': 'Usar como capa', title: 'Usar como capa',
          onclick: () => { capaEscolhida = foto.id; renderizarFotos(); },
        }, icone('estrela')),
        el('button', {
          class: 'remover', type: 'button', 'aria-label': 'Remover foto', title: 'Remover foto',
          onclick: () => { paraRemover.add(foto.id); renderizarFotos(); },
        }, icone('lixeira'))));
  });

  const itensNovos = novasFotos.map((nova, indice) => {
    const ehCapa = capa === null && indice === 0;
    return el('div', { class: `foto-item${ehCapa ? ' foto-item--capa' : ''}` },
      el('img', { src: nova.url, alt: 'Nova foto (ainda não salva)' }),
      el('span', { class: `foto-item__selo${ehCapa ? '' : ' foto-item__selo--nova'}` }, ehCapa ? 'Capa' : 'Nova'),
      el('div', { class: 'foto-item__acoes' },
        el('button', {
          class: 'remover', type: 'button', 'aria-label': 'Descartar foto', title: 'Descartar foto',
          onclick: () => { URL.revokeObjectURL(nova.url); novasFotos.splice(indice, 1); renderizarFotos(); },
        }, icone('lixeira'))));
  });

  grade.replaceChildren(...itensSalvos, ...itensNovos);
}

function aoEscolherFotos() {
  const vagas = MAX_FOTOS - fotosMantidas().length - novasFotos.length;
  const escolhidas = [...form.elements.fotos.files];
  form.elements.fotos.value = ''; // permite escolher o mesmo arquivo de novo

  const grandes = escolhidas.filter((arquivo) => arquivo.size > 5 * 1024 * 1024);
  const validas = escolhidas.filter((arquivo) => arquivo.size <= 5 * 1024 * 1024);
  if (grandes.length) toast(`${grandes.length} foto(s) acima de 5 MB foram ignoradas.`, 'erro');
  if (validas.length > vagas) toast(`Limite de ${MAX_FOTOS} fotos: apenas ${vagas} foram adicionadas.`, 'erro');

  validas.slice(0, vagas).forEach((arquivo) => novasFotos.push({ arquivo, url: URL.createObjectURL(arquivo) }));
  renderizarFotos();
}

function liberarPreviews() {
  novasFotos.forEach((nova) => URL.revokeObjectURL(nova.url));
}

async function salvar(evento) {
  evento.preventDefault();
  limparErros(form, caixaErro);
  const dados = {
    nome: form.elements.nome.value,
    cidade: form.elements.cidade.value,
    endereco: form.elements.endereco.value,
    descricao: form.elements.descricao.value,
    ativo: form.elements.ativo.checked,
  };

  await comCarregamento(form.querySelector('[type="submit"]'), 'Salvando...', async () => {
    try {
      const eraNovo = !emEdicao;
      let salvo = emEdicao
        ? await api(`/api/clientes/${emEdicao.id}`, { metodo: 'PUT', json: dados })
        : await api('/api/clientes', { metodo: 'POST', json: dados });
      // Se algo falhar depois daqui, um novo "Salvar" atualiza este cliente em vez de duplicar.
      emEdicao = salvo;

      // 1) remove primeiro (libera vagas), 2) envia as novas, 3) aplica a capa escolhida.
      for (const id of paraRemover) {
        await api(`/api/clientes/${salvo.id}/fotos/${id}`, { metodo: 'DELETE' });
      }
      fotosSalvas = fotosMantidas();
      paraRemover.clear();

      if (novasFotos.length) {
        const corpo = new FormData();
        novasFotos.forEach((nova) => corpo.append('arquivos', nova.arquivo));
        salvo = await api(`/api/clientes/${salvo.id}/fotos`, { metodo: 'POST', corpo });
        liberarPreviews();
        novasFotos = [];
        fotosSalvas = [...salvo.fotos];
      }

      if (capaEscolhida && fotosSalvas[0]?.id !== capaEscolhida) {
        await api(`/api/clientes/${salvo.id}/fotos/${capaEscolhida}/capa`, { metodo: 'PUT' });
      }

      dialogo.close();
      toast(eraNovo ? 'Cliente cadastrado!' : 'Cliente atualizado!');
      await carregarClientes();
    } catch (erro) {
      renderizarFotos();
      mostrarErros(form, caixaErro, erro);
    }
  });
}

async function excluir(cliente) {
  if (!confirm(`Excluir "${cliente.nome}" e todas as suas fotos? Esta ação não pode ser desfeita.`)) return;
  try {
    await api(`/api/clientes/${cliente.id}`, { metodo: 'DELETE' });
    toast('Cliente excluído.');
    await carregarClientes();
  } catch (erro) {
    toast(mensagemDeErro(erro), 'erro');
  }
}
