import { api, toast } from '/js/api.js';
import { aplicarIcones } from '/js/icones.js';
import { carregarProdutos, iniciarProdutos } from './admin-produtos.js';
import { carregarClientes, iniciarClientes } from './admin-clientes.js';
import { carregarVendedores, iniciarVendedores } from './admin-vendedores.js';

const ABAS = {
  produtos: { carregar: carregarProdutos, carregada: false },
  clientes: { carregar: carregarClientes, carregada: false },
  vendedores: { carregar: carregarVendedores, carregada: false },
};

function abaAtual() {
  const aba = location.hash.slice(1);
  return aba in ABAS ? aba : 'produtos';
}

function mostrarAba() {
  const atual = abaAtual();
  for (const nome of Object.keys(ABAS)) {
    document.getElementById(`aba-${nome}`).hidden = nome !== atual;
  }
  document.querySelectorAll('[data-aba]').forEach((link) => {
    if (link.dataset.aba === atual) link.setAttribute('aria-current', 'page');
    else link.removeAttribute('aria-current');
  });
  const aba = ABAS[atual];
  if (!aba.carregada) {
    aba.carregada = true;
    aba.carregar().catch((erro) => toast(`Falha ao carregar: ${erro.message}`, 'erro'));
  }
}

/** Encerra a sessao no servidor e volta para a tela de login. */
async function sair() {
  const painel = document.body.dataset.painel;
  try {
    await api(`${painel}/sair`, { metodo: 'POST' });
  } finally {
    window.location.replace(`${painel}/entrar`);
  }
}

function iniciar() {
  // A senha antiga ficava salva no navegador; agora o acesso e por login com sessao.
  try { localStorage.removeItem('catalogo.adminToken'); } catch { /* sem armazenamento */ }

  aplicarIcones();
  // Botoes "Cancelar" fecham o dialogo em que estao.
  document.querySelectorAll('[data-fechar]').forEach((botao) =>
    botao.addEventListener('click', () => botao.closest('dialog').close()));
  document.getElementById('sair').addEventListener('click', sair);

  iniciarProdutos();
  iniciarClientes();
  iniciarVendedores();
  window.addEventListener('hashchange', mostrarAba);
  mostrarAba();
}

iniciar();
