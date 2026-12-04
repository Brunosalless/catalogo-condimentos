// Tela de login do painel. A senha vai so para o servidor (HTTPS no acesso online) e nunca fica salva.
import { cabecalhoCsrf } from './api.js';
import { aplicarIcones } from './icones.js';

const painel = document.body.dataset.painel;
const form = document.getElementById('form-login');
const campoSenha = document.getElementById('senha');
const botaoEntrar = document.getElementById('entrar');
const botaoVer = document.getElementById('ver-senha');
const caixaErro = document.getElementById('erro-login');

function mostrarErro(texto) {
  caixaErro.textContent = texto;
  caixaErro.hidden = false;
  campoSenha.select();
}

function minutos(segundos) {
  const total = Math.max(1, Math.ceil(segundos / 60));
  return `${total} ${total === 1 ? 'minuto' : 'minutos'}`;
}

async function entrar(evento) {
  evento.preventDefault();
  caixaErro.hidden = true;
  if (!campoSenha.value) {
    mostrarErro('Digite a senha.');
    return;
  }

  botaoEntrar.disabled = true;
  try {
    const resposta = await fetch(`${painel}/entrar`, {
      method: 'POST',
      credentials: 'same-origin',
      headers: { 'Content-Type': 'application/x-www-form-urlencoded', ...cabecalhoCsrf() },
      body: new URLSearchParams({ usuario: 'admin', senha: campoSenha.value }),
    });

    if (resposta.ok) {
      window.location.replace(painel);
      return;
    }
    if (resposta.status === 429) {
      mostrarErro(`Muitas tentativas erradas. Por segurança, aguarde ${minutos(Number(resposta.headers.get('Retry-After')))} e tente de novo.`);
    } else if (resposta.status === 403) {
      // Token de seguranca expirado (pagina aberta ha muito tempo): recarrega e o usuario tenta de novo.
      window.location.reload();
    } else {
      mostrarErro('Senha incorreta.');
    }
  } catch {
    mostrarErro('Sem conexão com o servidor. Verifique a internet e tente novamente.');
  } finally {
    botaoEntrar.disabled = false;
  }
}

botaoVer.addEventListener('click', () => {
  const mostrando = campoSenha.type === 'text';
  campoSenha.type = mostrando ? 'password' : 'text';
  botaoVer.setAttribute('aria-pressed', String(!mostrando));
  botaoVer.setAttribute('aria-label', mostrando ? 'Mostrar senha' : 'Ocultar senha');
  campoSenha.focus();
});

aplicarIcones();
form.addEventListener('submit', entrar);
