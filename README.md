# Validade

SaaS de controle de validade e estoque para mercadinhos e padarias: validade por lote, alertas de vencimento, giro e sugestão de compras.
Cada empresa cliente só enxerga os próprios dados. O uso principal é pelo celular.

## Estrutura

| Pasta | Conteúdo |
|---|---|
| `backend/` | API em Java 21 + Spring Boot 4.2 (Maven). Migrations Flyway em `src/main/resources/db/migration/` |
| `frontend/` | Site em React + Vite + TypeScript, responsivo, com manifest (atalho na tela inicial) |
| `docs/` | Contexto, roadmap, ADRs e especificação de cada entrega |
| `docker-compose.yaml` | PostgreSQL 17 local, na porta 5433 |

## O que instalar

- [Docker Desktop](https://www.docker.com/products/docker-desktop/) (banco local e testes da API).
- JDK 21 (por exemplo, Eclipse Temurin 21). O Maven não precisa ser instalado: o projeto usa o `mvnw.cmd`.
- [Node.js](https://nodejs.org/) 22 ou superior (testado com 26.15).

Confira no PowerShell:

```powershell
docker --version
java -version
node --version
```

Todos os comandos abaixo são para PowerShell, e cada bloco parte da **raiz do repositório** (se já entrou em `backend/` ou `frontend/`, volte com `cd ..`).

## Subir em desenvolvimento

Use três terminais.

**1. Banco** (Docker Desktop aberto):

```powershell
docker compose up -d
docker compose ps    # o serviço "db" deve aparecer como "healthy"
```

**2. API** (as migrations rodam sozinhas ao subir):

```powershell
cd backend; .\mvnw.cmd spring-boot:run
```

- API: http://localhost:8080
- Swagger: http://localhost:8080/swagger-ui.html
- Saúde: http://localhost:8080/actuator/health

**3. Front:**

```powershell
cd frontend; npm install; npm run dev
```

Abra http://localhost:5173. O `npm install` só é necessário na primeira vez ou quando o `package.json` mudar.

Para parar: `Ctrl+C` na API e no front, e `docker compose stop` no banco. Os dados do banco ficam guardados no volume e voltam no próximo `docker compose up -d`.

## Build

API (gera o `.jar` em `backend/target/`):

```powershell
cd backend; .\mvnw.cmd clean package
```

Front (gera os arquivos em `frontend/dist/`):

```powershell
cd frontend; npm run build
```

Atenção: o endereço da API (`VITE_API_URL`) é gravado nos arquivos do front **durante o build**. Trocou o endereço? Rode `npm run build` de novo.

## Testes

API (Docker Desktop precisa estar rodando, por causa do Testcontainers):

```powershell
cd backend; .\mvnw.cmd clean test
```

Front:

```powershell
cd frontend; npm test
```

## Variáveis de ambiente

### API (`backend/`)

Todas têm padrão para desenvolvimento local; sem definir nada, a API sobe com o banco do `docker-compose.yaml`.

| Variável | Padrão | Para que serve |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5433/validade` | Endereço do banco |
| `DB_USERNAME` | `validade` | Usuário do banco |
| `DB_PASSWORD` | `validade` | Senha do banco |
| `JWT_SECRET` | valor fixo de desenvolvimento | Chave que assina o token de login. Mínimo de 32 caracteres aleatórios |
| `SWAGGER_ENABLED` | `true` | Liga ou desliga o Swagger (desligar em produção) |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | Endereços do front que podem chamar a API, separados por vírgula. Nunca use `*` |

Para definir no PowerShell, rode no mesmo terminal **antes** de subir a API (vale só para aquele terminal):

```powershell
$env:CORS_ALLOWED_ORIGINS = "http://localhost:5173,http://192.168.0.10:5173"
$env:SWAGGER_ENABLED = "false"
cd backend; .\mvnw.cmd spring-boot:run
```

> **Segurança:** o `JWT_SECRET` padrão e as senhas do banco acima servem **só para desenvolvimento**. Em qualquer outro ambiente, defina valores próprios por variável de ambiente. Segredo nunca vai para o git (nem em `.env`, nem em `application.yml`, nem no README).

### Front (`frontend/`)

| Variável | Padrão | Para que serve |
|---|---|---|
| `VITE_API_URL` | `http://localhost:8080` | Endereço da API usado pelo navegador. Entra no build |

Para mudar, copie o exemplo para `frontend/.env.local` (esse arquivo fica fora do git) e edite:

```powershell
Copy-Item frontend\.env.example frontend\.env.local
```

Depois de mudar o `.env.local`, reinicie o `npm run dev` (ou rode `npm run build` de novo).

## Abrir no celular (mesma rede Wi-Fi)

1. Descubra o IP do computador:

   ```powershell
   ipconfig
   ```

   Use o "Endereço IPv4" do adaptador Wi-Fi (ou Ethernet), por exemplo `192.168.0.10`.

2. Crie ou edite `frontend/.env.local` com o IP no lugar de `localhost`:

   ```
   VITE_API_URL=http://192.168.0.10:8080
   ```

3. Suba a API liberando a origem do celular, além da local:

   ```powershell
   $env:CORS_ALLOWED_ORIGINS = "http://localhost:5173,http://192.168.0.10:5173"
   cd backend; .\mvnw.cmd spring-boot:run
   ```

4. Suba o front (`cd frontend; npm run dev`). O Vite já aceita conexões da rede e mostra o endereço "Network" no terminal.

5. No celular, abra `http://192.168.0.10:5173`.

**Não abriu?** O firewall do Windows pode estar bloqueando as portas. Opcional, e só se precisar: abra o PowerShell **como administrador** e rode:

```powershell
New-NetFirewallRule -DisplayName "Validade dev (5173, 8080)" -Direction Inbound -Protocol TCP -LocalPort 5173,8080 -Action Allow -Profile Private
```

A regra vale só para redes marcadas como "Privada" no Windows. Para remover depois:

```powershell
Remove-NetFirewallRule -DisplayName "Validade dev (5173, 8080)"
```

Se o IP do computador mudar, atualize o `.env.local` e o `CORS_ALLOWED_ORIGINS` e reinicie a API e o front.

## Atalho na tela inicial

- **Android (Chrome):** abra o site, toque no menu (três pontos) e em "Adicionar à tela inicial".
- **iPhone (Safari):** abra o site, toque em Compartilhar e em "Adicionar à Tela de Início".

O atalho usa o nome "Validade" e o ícone verde com "V".

> **Aviso:** em HTTP pelo IP da rede (como no passo a passo acima), o atalho pode abrir como uma aba comum do navegador, e não em tela cheia. A tela cheia exige HTTPS e fica para a Entrega 11 (deploy com HTTPS). Nesta fase, basta conferir que o manifest e os ícones estão no build (`frontend/dist/manifest.webmanifest` e os `icone-*.png`).

## Ícones

Os ícones são gerados por um script que usa só módulos nativos do Node. Para regerar (por exemplo, depois de mudar o desenho no script):

```powershell
cd frontend; node scripts/gerar-icones.mjs
```

Os PNGs vão para `frontend/public/` e são commitados.

## Node fora do PATH

Se o PowerShell disser que `node` ou `npm` não é reconhecido, adicione o Node ao PATH do terminal atual:

```powershell
$env:Path = "C:\Program Files\nodejs;$env:Path"
```

Para ficar permanente, reinstale o Node marcando a opção de adicionar ao PATH, ou inclua `C:\Program Files\nodejs` em "Editar as variáveis de ambiente do sistema".

## Usando Git Bash em vez de PowerShell

No Git Bash o Node pode não estar no PATH (erro `node: command not found` ou `npm: command not found`). Adicione no terminal:

```bash
export PATH="/c/Program Files/nodejs:$PATH"
```

Na API, use `./mvnw` no lugar de `.\mvnw.cmd`.

## Documentação

- [Roadmap](docs/roadmap.md): ordem das entregas.
- [ADRs](docs/adr/): decisões de arquitetura.
- [Contexto do produto](docs/contexto.md).
- Especificação de cada entrega em `docs/entregas/`.
