"""Copia produtos, clientes, vendedores e fotos do sistema deste computador para o site publicado.

1. Ligue o sistema local (iniciar-servidor.cmd).
2. Rode:  python ferramentas/migrar-para-nuvem.py https://SEU-SITE.workers.dev

A senha e o endereco do painel local sao lidos do .env. Os do site sao perguntados na hora
(nada e gravado). Pode rodar de novo: o que ja existe no site nao e duplicado.
"""
import getpass
import json
import os
import sys
import urllib.parse
import urllib.request
import uuid
from http.cookiejar import CookieJar
from pathlib import Path

PROJETO = Path(__file__).resolve().parent.parent


class Painel:
    """Uma sessao logada no painel de um servidor (local ou publicado)."""

    def __init__(self, url, caminho, senha):
        self.url = url.rstrip("/")
        self.cookies = CookieJar()
        self.http = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(self.cookies))
        self.http.addheaders = [("User-Agent", "migracao-produtos-salles")]
        self._pedir("GET", f"{caminho}/entrar")
        corpo = urllib.parse.urlencode({"usuario": "admin", "senha": senha}).encode()
        self._pedir("POST", f"{caminho}/entrar", corpo, "application/x-www-form-urlencoded")
        self._pedir("GET", caminho)  # recebe o novo token CSRF da sessao logada

    def _pedir(self, metodo, caminho, corpo=None, tipo=None):
        pedido = urllib.request.Request(self.url + caminho, data=corpo, method=metodo)
        if tipo:
            pedido.add_header("Content-Type", tipo)
        token = next((c.value for c in self.cookies if c.name == "XSRF-TOKEN"), None)
        if token and metodo != "GET":
            pedido.add_header("X-XSRF-TOKEN", urllib.parse.unquote(token))
        # O Render gratuito pode demorar cerca de 1 minuto para "acordar".
        with self.http.open(pedido, timeout=180) as resposta:
            return resposta.read()

    def ler(self, caminho):
        return json.loads(self._pedir("GET", caminho))

    def baixar(self, caminho):
        return self._pedir("GET", caminho)

    def enviar(self, metodo, caminho, dados):
        resposta = self._pedir(metodo, caminho, json.dumps(dados).encode("utf-8"), "application/json")
        return json.loads(resposta)

    def enviar_fotos(self, metodo, caminho, campo, fotos):
        divisor = uuid.uuid4().hex
        corpo = b""
        for foto in fotos:
            corpo += (f'--{divisor}\r\nContent-Disposition: form-data; name="{campo}"; filename="foto.jpg"\r\n'
                      "Content-Type: application/octet-stream\r\n\r\n").encode() + foto + b"\r\n"
        corpo += f"--{divisor}--\r\n".encode()
        self._pedir(metodo, caminho, corpo, f"multipart/form-data; boundary={divisor}")

    def produtos(self):
        pagina, total, itens = 0, 1, []
        while pagina < total:
            resposta = self.ler(f"/api/produtos?size=100&page={pagina}")
            itens += resposta["conteudo"]
            total, pagina = resposta["totalPaginas"], pagina + 1
        return itens


def copiar_produtos(origem, destino):
    def chave(p):
        return p["nome"], p["unidade"], round(p["preco"], 2)

    existentes = {chave(p): p for p in destino.produtos()}
    criados = fotos = 0
    campos = ("nome", "descricao", "categoria", "preco", "unidade", "ativo", "unidadesPorPacote")
    for produto in origem.produtos():
        no_site = existentes.get(chave(produto))
        if no_site is None:
            no_site = destino.enviar("POST", "/api/produtos", {c: produto[c] for c in campos})
            criados += 1
        if produto["imagemUrl"] and not no_site["imagemUrl"]:
            foto = origem.baixar(produto["imagemUrl"])
            destino.enviar_fotos("PUT", f"/api/produtos/{no_site['id']}/imagem", "arquivo", [foto])
            fotos += 1
    print(f"Produtos criados: {criados} | fotos de produtos enviadas: {fotos}")


def copiar_clientes(origem, destino):
    existentes = {(c["nome"], c["cidade"]): c for c in destino.ler("/api/clientes")}
    criados = fotos = 0
    campos = ("nome", "cidade", "endereco", "descricao", "ativo")
    for cliente in origem.ler("/api/clientes"):
        no_site = existentes.get((cliente["nome"], cliente["cidade"]))
        if no_site is None:
            no_site = destino.enviar("POST", "/api/clientes", {c: cliente[c] for c in campos})
            criados += 1
        if cliente["fotos"] and not no_site["fotos"]:
            for foto in cliente["fotos"]:  # uma por vez, na ordem: a primeira continua sendo a capa
                destino.enviar_fotos("POST", f"/api/clientes/{no_site['id']}/fotos", "arquivos",
                                     [origem.baixar(foto["url"])])
                fotos += 1
    print(f"Clientes criados: {criados} | fotos de clientes enviadas: {fotos}")


def copiar_vendedores(origem, destino):
    existentes = {v["whatsapp"] for v in destino.ler("/api/vendedores")}
    criados = 0
    for vendedor in origem.ler("/api/vendedores"):
        if vendedor["whatsapp"] not in existentes:
            destino.enviar("POST", "/api/vendedores", {c: vendedor[c] for c in ("nome", "whatsapp", "ativo")})
            criados += 1
    print(f"Vendedores criados: {criados}")


def ler_env():
    arquivo = PROJETO / ".env"
    if not arquivo.exists():
        return {}
    linhas = arquivo.read_text(encoding="utf-8").splitlines()
    return dict(linha.split("=", 1) for linha in linhas if "=" in linha and not linha.startswith("#"))


def main():
    if len(sys.argv) != 2:
        sys.exit("Uso: python ferramentas/migrar-para-nuvem.py https://SEU-SITE.workers.dev")
    env = ler_env()
    url_local = os.getenv("ORIGEM_URL", "http://localhost:8080")
    caminho_local = os.getenv("ORIGEM_PAINEL") or env.get("ADMIN_CAMINHO", "").strip()
    senha_local = os.getenv("ORIGEM_SENHA") or (env.get("ADMIN_SENHA") or env.get("ADMIN_TOKEN", "")).strip()

    caminho_site = os.getenv("DESTINO_PAINEL") or input("Endereco secreto do painel no SITE (ex.: /painel-abc123): ").strip()
    senha_site = os.getenv("DESTINO_SENHA") or getpass.getpass("Senha do painel no SITE (nao aparece ao digitar): ")

    try:
        print("Entrando no sistema local...")
        origem = Painel(url_local, caminho_local, senha_local)
        print("Entrando no site (pode demorar 1 minuto)...")
        destino = Painel(sys.argv[1], caminho_site, senha_site)
        copiar_produtos(origem, destino)
        copiar_clientes(origem, destino)
        copiar_vendedores(origem, destino)
    except urllib.error.HTTPError as erro:
        sys.exit(f"Falhou ({erro.code}) em {erro.url}. Confira o endereco do painel e a senha.")
    except urllib.error.URLError as erro:
        sys.exit(f"Sem conexao: {erro.reason}. O sistema local esta ligado?")
    print("Pronto!")


if __name__ == "__main__":
    main()
