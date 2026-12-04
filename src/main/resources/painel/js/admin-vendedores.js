import { abrirDialogo, api, el, estadoVazio, toast } from '/js/api.js';
import { comCarregamento, limparErros, mensagemDeErro, mostrarErros } from './admin-comum.js';
import { icone } from '/js/icones.js';

const lista = document.getElementById('lista-vendedores');
const dialogo = document.getElementById('dialogo-vendedor');
const form = document.getElementById('form-vendedor');
const caixaErro = document.getElementById('erro-vendedor');

let emEdicao = null;

export function iniciarVendedores() {
  document.getElementById('novo-vendedor').addEventListener('click', () => abrirForm());
  form.addEventListener('submit', salvar);
}

export async function carregarVendedores() {
  const vendedores = await api('/api/vendedores');
  lista.replaceChildren(...(vendedores.length
    ? vendedores.map(item)
    : [estadoVazio('Nenhum vendedor', 'Cadastre quem vai receber os pedidos pelo WhatsApp.',
      el('button', { class: 'btn btn--primario', type: 'button', onclick: () => abrirForm() }, icone('mais'), 'Novo vendedor'))]));
}

/** "5562999999999" -> "+55 (62) 99999-9999" */
function formatarNumero(numero) {
  const partes = numero.match(/^55(\d{2})(\d{4,5})(\d{4})$/);
  return partes ? `+55 (${partes[1]}) ${partes[2]}-${partes[3]}` : `+${numero}`;
}

function item(vendedor) {
  return el('article', { class: 'item' },
    el('div', { class: 'item__thumb' }, el('div', { class: 'sem-foto' }, icone('pessoa'))),
    el('div', {},
      el('h3', { class: 'item__titulo' }, vendedor.nome),
      el('p', { class: 'item__meta' },
        el('span', {}, formatarNumero(vendedor.whatsapp)),
        el('span', { class: `status status--${vendedor.ativo ? 'ativo' : 'inativo'}` },
          vendedor.ativo ? 'Recebendo pedidos' : 'Pausado'))),
    el('div', { class: 'item__acoes' },
      el('button', { class: 'btn btn--secundario btn--pequeno', type: 'button', onclick: () => abrirForm(vendedor) },
        icone('editar'), 'Editar'),
      el('button', {
        class: 'btn btn--perigo btn--pequeno', type: 'button', 'aria-label': `Excluir ${vendedor.nome}`,
        onclick: () => excluir(vendedor),
      }, icone('lixeira'))));
}

function abrirForm(vendedor = null) {
  emEdicao = vendedor;
  form.reset();
  limparErros(form, caixaErro);
  document.getElementById('titulo-form-vendedor').textContent = vendedor ? 'Editar vendedor' : 'Novo vendedor';
  if (vendedor) {
    form.elements.nome.value = vendedor.nome;
    form.elements.whatsapp.value = formatarNumero(vendedor.whatsapp);
    form.elements.ativo.checked = vendedor.ativo;
  }
  abrirDialogo(dialogo);
  form.elements.nome.focus();
}

async function salvar(evento) {
  evento.preventDefault();
  limparErros(form, caixaErro);
  const dados = {
    nome: form.elements.nome.value,
    whatsapp: form.elements.whatsapp.value,
    ativo: form.elements.ativo.checked,
  };
  await comCarregamento(form.querySelector('[type="submit"]'), 'Salvando...', async () => {
    try {
      const eraNovo = !emEdicao;
      if (eraNovo) await api('/api/vendedores', { metodo: 'POST', json: dados });
      else await api(`/api/vendedores/${emEdicao.id}`, { metodo: 'PUT', json: dados });
      dialogo.close();
      toast(eraNovo ? 'Vendedor cadastrado!' : 'Vendedor atualizado!');
      await carregarVendedores();
    } catch (erro) {
      mostrarErros(form, caixaErro, erro);
    }
  });
}

async function excluir(vendedor) {
  if (!confirm(`Excluir o vendedor "${vendedor.nome}"?`)) return;
  try {
    await api(`/api/vendedores/${vendedor.id}`, { metodo: 'DELETE' });
    toast('Vendedor excluído.');
    await carregarVendedores();
  } catch (erro) {
    toast(mensagemDeErro(erro), 'erro');
  }
}
