# Produtos Salles — Catálogo de Condimentos

Sistema para cadastrar condimentos (CRUD com foto) e mostrar um catálogo aos clientes na hora da venda.

- **Catálogo (clientes):** `http://localhost:8080/`
- **Painel de cadastro:** endereço secreto definido em `ADMIN_CAMINHO` no `.env` (os scripts de início mostram o link)
- **API REST:** `http://localhost:8080/api/produtos`

Stack: Java 17, Spring Boot 4, Spring Data JPA, Bean Validation, Flyway, H2 (local) e PostgreSQL (servidor).

## Rodar localmente

Requisito: JDK 17 ou mais novo. O Maven já vem junto (`mvnw`).

```bash
./mvnw spring-boot:run        # Linux/Mac/Git Bash
mvnw.cmd spring-boot:run      # Windows (cmd/PowerShell)
```

Localmente os dados ficam em `./data` (banco H2) e as fotos em `./uploads`. Sem `ADMIN_SENHA` no `.env`, o painel fica **desativado**.

Rodar os testes: `./mvnw test`

## Usar o computador como servidor (acesso pelo celular)

1. Crie um arquivo `.env` na pasta do projeto com a senha do painel:
   ```
   ADMIN_SENHA=uma-senha-forte
   ADMIN_CAMINHO=/painel-algo-dificil-de-adivinhar
   LOJA_NOME=Catalogo de Condimentos
   ```
2. Dê dois cliques em **`iniciar-servidor.cmd`**. A janela mostra os endereços para abrir no celular,
   por exemplo `http://192.168.3.124:8080/`.
3. Conecte o celular no **mesmo Wi-Fi** e abra o endereço. Para o painel, use o endereço secreto mostrado na janela e entre com a senha.
4. Na primeira execução o Windows pergunta se o Java pode acessar a rede: clique em **Permitir**.
   Se o celular não abrir a página, libere a porta 8080 no Firewall do Windows
   (PowerShell como administrador):
   ```
   New-NetFirewallRule -DisplayName "Catalogo 8080" -Direction Inbound -Protocol TCP -LocalPort 8080 -Action Allow -Profile Private
   ```
   e deixe a rede Wi-Fi de casa/loja como **Privada** (Configurações > Rede e Internet > Wi-Fi > propriedades).

O computador precisa ficar ligado (sem suspender) enquanto o catálogo estiver em uso.
O IP pode mudar quando o roteador reinicia; se isso ocorrer, veja o novo endereço na janela do script
ou fixe o IP (reserva DHCP) nas configurações do roteador.

## Publicar na internet (qualquer celular, de qualquer lugar)

Dê dois cliques em **`iniciar-online.cmd`**. O script:

1. confere se há `ADMIN_SENHA` e `ADMIN_CAMINHO` no `.env` (não publica sem eles);
2. baixa o `cloudflared` na primeira vez (fica em `ferramentas/`);
3. sobe o sistema e abre um túnel gratuito da Cloudflare, sem conta e com HTTPS;
4. mostra o link (`https://....trycloudflare.com`) e já o copia, pronto para colar no WhatsApp.

Fechar a janela tira o catálogo do ar. O computador precisa estar ligado e com internet.
O link muda a cada execução. Para um link fixo, use um túnel nomeado da Cloudflare com domínio próprio.

## Segurança do painel

- **Endereço secreto**: o painel fica em `ADMIN_CAMINHO` (ex.: `/painel-k3x9q2m7wd8f`). `/admin` não existe mais.
- **Código do painel protegido**: HTML e JavaScript do painel só são entregues após o login. Ninguém consegue ver
  como o painel funciona sem a senha.
- **Login com sessão** (Spring Security): cookie `HttpOnly` + `SameSite=Strict` (+ `Secure` em HTTPS), expira após
  2 h sem uso. Use o botão **Sair** ao terminar. A senha nunca fica salva no navegador.
- **Contra adivinhação de senha**: 5 erros bloqueiam o aparelho por 15 min. 30 erros no total (ataque de vários
  lugares) bloqueiam o login por 15 min. Tentativas erradas ficam registradas no log com o IP.
- **CSRF**: toda alteração exige o token `X-XSRF-TOKEN`. Outro site não consegue agir em nome de quem está logado.
- **Cabeçalhos de segurança**: Content-Security-Policy (só scripts do próprio site), `X-Frame-Options: DENY`,
  `nosniff`, `Referrer-Policy`, painel com `noindex` e sem cache.
- **API pública só mostra itens ativos**: produtos e mercados ocultos aparecem apenas para o painel.

Para trocar a senha ou o endereço, edite `ADMIN_SENHA`/`ADMIN_CAMINHO` no `.env` e reinicie o servidor.

## Remoção automática do fundo das fotos

No painel, ao escolher a foto de um produto, o sistema **remove o fundo e deixa branco**, com o produto
centralizado numa imagem quadrada. Uma prévia aparece antes de salvar. Se o recorte não ficar bom, desmarque
"Remover o fundo automaticamente" para usar a foto original. Produtos que já têm foto ganham o botão
**"Remover fundo desta foto"**.

- Roda no próprio servidor, com o modelo de IA **IS-Net** (licença Apache-2.0) via ONNX Runtime. Nenhuma foto é enviada a serviço externo.
- O modelo (~170 MB) fica em `modelos/` e é baixado automaticamente pelos scripts de início na primeira vez, com conferência de integridade (SHA-256).
  No Docker, ele é baixado durante o build.
- Leva de 1 a 2 segundos por foto. Sem o modelo, o restante do sistema funciona normalmente e o painel usa a foto original.
- Fotos do celular têm a rotação corrigida e são reduzidas no navegador antes do envio.

## Carrinho e pedido pelo WhatsApp

No catálogo, o cliente adiciona os produtos ao **carrinho** e escolhe a quantidade de pacotes (ou unidades).
Ao finalizar, informa o nome e o estabelecimento, e o sistema abre o WhatsApp do vendedor com a mensagem
do pedido pronta: itens, quantidades, subtotais e total.

Os números que recebem os pedidos são cadastrados na aba **Vendedores** do painel. O primeiro pode vir do `.env`:

```
WHATSAPP_VENDEDOR=5519999999999
```

**Pacotes:** cada produto tem "Unidades por pacote", e o preço do pacote é o preço unitário × unidades.
Se o campo ficar vazio no painel, a regra calcula pela embalagem:

| Embalagem | Unidades por pacote |
|---|---|
| Abaixo de 50g | 12 (chocolate colorido: 10) |
| 50g | 10 (orégano 50g: vendido por unidade) |
| 100g | 5 |
| Demais tamanhos, ml e unidades | 1 (vendido por unidade) |

O valor pode ser ajustado em qualquer produto pelo painel (Editar → Unidades por pacote).

## Vendedores

No painel, aba **Vendedores**, cadastre quem recebe pedidos (nome e WhatsApp com DDD). No carrinho, o cliente
escolhe para quem enviar. Com um único vendedor, ele já vem marcado. "Pausado" some do carrinho sem ser apagado.
Na primeira execução, se não houver nenhum, o sistema cria o "Vendedor principal" com `WHATSAPP_VENDEDOR`.

API: `GET /api/vendedores` (pública, só ativos) · `POST`, `PUT /{id}`, `DELETE /{id}` (exigem login).

## Endpoints

| Método | Rota | Descrição | Senha |
|---|---|---|---|
| GET | `/api/produtos?busca=&categoria=&somenteAtivos=&page=&size=` | Lista paginada | — |
| GET | `/api/produtos/{id}` | Detalhe | — |
| GET | `/api/produtos/categorias` | Categorias existentes | — |
| POST | `/api/produtos` | Cadastra (JSON) | ✔ |
| PUT | `/api/produtos/{id}` | Atualiza (JSON) | ✔ |
| DELETE | `/api/produtos/{id}` | Exclui (e apaga a foto) | ✔ |
| PUT | `/api/produtos/{id}/imagem` | Envia/troca a foto (multipart, campo `arquivo`) | ✔ |
| DELETE | `/api/produtos/{id}/imagem` | Remove a foto | ✔ |
| GET | `/api/produtos/{id}/imagem` | Baixa a foto | — |

**Clientes (mercados), aba "Nossos clientes":**

| Método | Rota | Descrição | Senha |
|---|---|---|---|
| GET | `/api/clientes?somenteAtivos=` | Lista (ordem alfabética, com fotos) | — |
| GET | `/api/clientes/{id}` | Detalhe | — |
| POST / PUT / DELETE | `/api/clientes` · `/api/clientes/{id}` | Cadastra, atualiza e exclui (JSON) | ✔ |
| POST | `/api/clientes/{id}/fotos` | Envia uma ou várias fotos (multipart, campo `arquivos`, máx. 12 por cliente) | ✔ |
| PUT | `/api/clientes/{id}/fotos/{fotoId}/capa` | Define a foto de capa | ✔ |
| DELETE | `/api/clientes/{id}/fotos/{fotoId}` | Remove uma foto | ✔ |
| GET | `/api/clientes/{id}/fotos/{fotoId}` | Baixa a foto | — |

Rotas marcadas com ✔ exigem **login no painel** (sessão) e o token CSRF no cabeçalho `X-XSRF-TOKEN`.
Visitantes só enxergam produtos e clientes **ativos**.
Erros seguem o padrão **Problem Details** (RFC 9457).

Exemplo de cadastro:

```json
{ "nome": "Pimenta do Reino", "categoria": "Pimentas", "preco": 12.50,
  "unidade": "Pote 100g", "descricao": "Moída na hora", "ativo": true }
```

Fotos: JPG, PNG ou WEBP de até 5 MB. O formato é conferido pelo conteúdo do arquivo, não pelo nome.

## Estrutura

```
src/main/java/br/com/catalogo
├── produto/     Entidade, repositório, serviço, controller e DTOs do produto
├── cliente/     Clientes (mercados) e galeria de fotos
├── imagem/      Armazenamento das fotos (interface + implementação em disco)
├── config/      Propriedades, proteção por senha e configuração web
└── comum/       Tratamento global de erros e respostas compartilhadas
src/main/resources
├── db/migration Migrações do banco (Flyway)
└── static/      Telas do catálogo e do painel (HTML/CSS/JS)
```

## Publicar na nuvem (grátis): Cloudflare + Render + Neon

```
Navegador ──► Cloudflare (arquivos do front + repasse) ──► Render (Java) ──► Neon (PostgreSQL: dados e fotos)
```

Para o navegador é um endereço só: o Worker (`cloudflare/worker.js`) repassa a API e o painel ao Render.

**1. Banco (neon.tech):** crie um projeto (região *US East*) e copie a *connection string* (`postgresql://...`).

**2. Back-end (render.com):** *New → Blueprint*, escolha este repositório (usa o `render.yaml`) e preencha:

| Variável | Valor |
|---|---|
| `DATABASE_URL` | a connection string do Neon |
| `ADMIN_SENHA` | senha forte do painel |
| `ADMIN_CAMINHO` | endereço secreto: `/painel-` seguido de letras e números aleatórios |
| `PROXY_SECRET` | texto longo aleatório (o mesmo vai na Cloudflare) |
| `WHATSAPP_VENDEDOR` | 55 + DDD + número |

**3. Front-end (dash.cloudflare.com):** *Workers & Pages → Create → Import a repository*, escolha este repositório
(comando de deploy `npx wrangler deploy`). Depois, em *Settings → Variables and Secrets*, crie:

| Nome | Tipo | Valor |
|---|---|---|
| `BACKEND_URL` | Text | endereço do Render, ex.: `https://produtos-salles-api.onrender.com` |
| `PROXY_SECRET` | Secret | o mesmo valor usado no Render |

**4. Levar os dados do computador:** com o sistema local ligado:

```bash
python ferramentas/migrar-para-nuvem.py https://produtos-salles.SEU-USUARIO.workers.dev
```

Limites do plano grátis: o back "dorme" após um tempo sem uso (o primeiro acesso demora cerca de 1 minuto) e a
remoção de fundo fica desativada no site (trate as fotos no sistema local).

A cada `git push`, o Render e a Cloudflare publicam a nova versão.

## Subir para um servidor próprio

O perfil `prod` usa PostgreSQL e lê a configuração de variáveis de ambiente:

| Variável | Exemplo |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `prod` |
| `DATABASE_URL` | `jdbc:postgresql://host:5432/catalogo` |
| `DATABASE_USERNAME` / `DATABASE_PASSWORD` | credenciais do banco |
| `ADMIN_SENHA` | senha forte do painel (**obrigatória**) |
| `ADMIN_CAMINHO` | endereço secreto do painel, ex.: `/painel-k3x9q2m7wd8f` (**obrigatório**) |
| `UPLOAD_DIR` | pasta persistente para as fotos |
| `LOJA_NOME` | nome exibido no catálogo |

**Opção 1: VPS com Docker** (a mais simples):

```bash
cp .env.example .env   # preencha as senhas
docker compose up -d --build
```

**Opção 2: outra plataforma**: use o `Dockerfile` e um PostgreSQL gerenciado. Em produção as fotos ficam no
banco (`ARMAZENAMENTO=banco`). Com `ARMAZENAMENTO=disco`, monte um volume persistente em `/app/uploads`.

Use HTTPS no servidor, porque a senha do painel trafega no header das requisições.
