# gcc188-backend

API REST do sistema de gestão da cooperativa de transportes, implementada conforme o *Levantamento de Requisitos* e o *Design* de `gcc188-docs`. Consome o contrato `br.ufla.gcc188:cooperativa-api-contract` (versão fixada em `gradle/libs.versions.toml`) e implementa as interfaces geradas pelo `gcc188-api-contract`.

**Stack:** Java 25, Spring Boot 4.2.X, Spring Data JPA/Hibernate, Flyway, PostgreSQL 18, Spring Security com JWT em cookies (Nimbus JOSE), Jakarta Bean Validation, Testcontainers, ArchUnit e JaCoCo. Build com Gradle 9.9.X (Kotlin DSL).

## Início rápido (desenvolvimento)

Requisitos: Java 25 (ou toolchain compatível) e PostgreSQL; para testes de integração, Docker ou Podman. O pacote do contrato vem do GitHub Packages e exige token `read:packages` mesmo em repositório público:

```bash
export GITHUB_ACTOR="<seu-usuario>"
export GITHUB_TOKEN="<token com read:packages>"

docker run -d --name pg -e POSTGRES_DB=cooperativa -e POSTGRES_USER=cooperativa \
  -e POSTGRES_PASSWORD=cooperativa -p 5432:5432 postgres:18

export DB_URL="jdbc:postgresql://localhost:5432/cooperativa"
export DB_USER="cooperativa"
export DB_PASSWORD="cooperativa"
export APP_AUTH_JWT_SECRET="$(openssl rand -base64 48)"
export APP_BOOTSTRAP_ADMIN_EMAIL="<e-mail do administrador>"
export APP_BOOTSTRAP_ADMIN_PASSWORD="<senha com 12 ou mais caracteres>"
SPRING_PROFILES_ACTIVE=dev ./gradlew bootRun
```

No perfil `dev`, a API sobe em `http://localhost:8080`, usa cookies sem `Secure` e exige `DB_URL`/`DB_USER`/`DB_PASSWORD` e `APP_AUTH_JWT_SECRET` (≥ 32 bytes) por ambiente. O administrador inicial só é criado se `app.bootstrap.admin.email` e `app.bootstrap.admin.password` (ou `APP_BOOTSTRAP_ADMIN_EMAIL`/`APP_BOOTSTRAP_ADMIN_PASSWORD`) forem definidos, com troca de senha obrigatória no primeiro acesso. Em desenvolvimento local, o `gcc188-infra` gera essas credenciais em `secrets/` com `scripts/init-env.sh`, sem credencial fixa. O Actuator fica na porta `8081` e não deve ser publicado.

Em produção, forneça por `/run/secrets/` (`spring.config.import=optional:configtree:/run/secrets/`) ou variáveis de ambiente: `spring.datasource.username`, `spring.datasource.password`, `app.auth.jwt-secret` (≥ 32 bytes), `app.bootstrap.admin.email` e `app.bootstrap.admin.password`. O perfil `prod` usa cookies `Secure` e logs JSON.

Para instalar os ganchos locais (opcional): `npm ci` (instala commitlint/lefthook e os ganchos).

## Estrutura e arquitetura

Pacotes por módulo em `src/main/java/br/ufla/cooperativa/`: `shared`, `auth`, `usuarios`, `cooperados`, `clientes`, `contratos`, `pagamentos`, `despesas` e `relatorios`. Cada módulo separa `service/`, `web/` e `persistence/`; `web` nunca depende de `persistence` (regra A1, verificada por ArchUnit) e os controladores implementam as interfaces e usam os modelos do contrato.

- **Eventos síncronos:** `ContratoAprovado` gera o cronograma; `ContratoCancelado` cancela parcelas `PREVISTO`; `SessoesInvalidadas` revoga refresh tokens.
- **Portas:** `PendenciasFinanceiras` (encerramento, RN06) e `PagamentosDoContrato` (detalhe do contrato).
- **Escopo (RN10):** `EscopoDoUsuario` gera a `Specification`; acesso fora do escopo retorna 404.
- **Erros:** `application/problem+json` (RFC 9457) com `campos_invalidos`, `codigo_regra` e `correlation_id`.
- **Autenticação:** `ACCESS_TOKEN` (JWT, 15 min), `REFRESH_TOKEN` rotativo de 7 dias com hash SHA-256 no banco (reuso revoga a família), `XSRF-TOKEN` + `X-XSRF-TOKEN` e bloqueio de 5 falhas por 15 min.
- **Migrações:** Flyway em `src/main/resources/db/migration/`; o Hibernate roda com `ddl-auto=validate`.

```text
src/main/java/br/ufla/cooperativa/   # módulos e camadas
src/main/resources/                  # configuração e migrações Flyway
src/test/java/br/ufla/cooperativa/   # unitários, arquitetura e integração
.github/workflows/                   # ci, governance e release
.github/schemathesis/                # configuração do teste de contrato
```

## Testes e verificações locais

```bash
npm ci                 # instala commitlint/lefthook
./gradlew unitTest     # somente unitários e ArquiteturaTest, sem Testcontainers
./gradlew test         # unitários, ArquiteturaTest e integrações (Testcontainers)
./gradlew build        # build + testes + verificação de cobertura
```

Os testes de integração usam Testcontainers e exigem Docker/Podman; se `DOCKER_HOST` não estiver definido, o build procura automaticamente o socket do Podman. O `check` exige 95% de instruções e linhas no JaCoCo. O `lefthook` valida `commit-msg` (commitlint) e roda somente os testes unitários no `pre-push` (`./gradlew unitTest`, sem Testcontainers).

`ArquiteturaTest` verifica A1, A2, A3, A5 e A6; `FluxoContratoIntegrationTest` cobre CA-01, CA-04, CA-05 e CA-11; `MigracaoAtualizacaoTest` valida CA-14. O CI também executa Schemathesis contra o contrato publicado (configuração em `.github/schemathesis/`).

## CI

| Job | O que verifica |
| --- | --- |
| `build` | build Gradle, testes com Testcontainers, cobertura de 95%, imagem Paketo e varredura Trivy (não bloqueante) |
| `contrato` | Schemathesis contra a aplicação em execução, usando o pacote publicado do contrato |
| `migracoes` | aplica as migrações da última tag `vX.Y.Z` e depois as atuais no mesmo banco (CA-14) |
| `imagem-edge` | publica `edge` e `sha-<commit>` no GHCR a cada push em `develop`, após o `build` passar |
| `codeql` | análise estática de segurança do código Java |
| `governance` | título do PR, commits no padrão e origem permitida para `master` |

## Ramos, releases e imagens

- **Fluxo:** _Git Flow_ adaptado (Design, cap. 4). `develop` é o ramo de integração e padrão no GitHub; recebe PRs de `docs/*`, `feat/*`, `fix/*`, `chore/*`, `ci/*`, `test/*` e `hotfix/*` com _squash merge_. `master` recebe apenas promoções de `develop` ou o PR de release, por _merge commit_.
- **Commits:** Conventional Commits com escopo válido em `commitlint.config.js` (módulos e `ci`, `deps`, `docs`, `build`, `config`). Exemplo: `feat(usuarios): inativar usuário (RF-USR-04)`. Requisitos e Design ficam em `gcc188-docs`.
- **Versões:** o Release Please abre o PR de release a cada push em `master`; ao integrá-lo, cria a tag `vX.Y.Z` e a release (tags históricas usam `gcc188-backend-vX.Y.Z` até 0.5.0) e abre um PR de retorno `master → develop`. O `CHANGELOG.md` é gerado automaticamente.
- **Imagens:** o pacote `ghcr.io/gcc188-cooperativa/gcc188-backend` é público. `edge` e `sha-<commit>` são publicados a cada push em `develop`; `X.Y.Z` é publicado quando a tag é criada em `master`. O workflow `release.yml` também cria o PR de retorno para `develop`.

## Decisões e desvios registrados

- **Contrato:** os DTOs e enumerações manuais foram substituídos pelos modelos e interfaces gerados do pacote Maven; divergências históricas estão em `gcc188-api-contract/docs/divergencias-backend.md`.
- **Mapeamento:** MapStruct (D12) não é usado; os mapeamentos são manuais (`paraResponse`). Lombok é usado nas entidades.
- **Qualidade:** Spotless/Checkstyle não fazem parte do build; JaCoCo exige 95% de instruções e linhas, conforme o RNF-11.
- **Banco:** `cpf` e `token_hash` são `VARCHAR` (não `CHAR`) para manter o `ddl-auto=validate` do Hibernate.
- **ArchUnit:** A4 não é aplicada porque entidades de módulos distintos se associam por JPA; A1, A2, A3, A5 e A6 são verificadas em `ArquiteturaTest`.
- **Regras de negócio:** RN03 só é comparada ao valor bruto da parcela ao submeter/aprovar (CA-02 parte de rascunho); quem elabora o contrato não pode aprová-lo (RN12 → 422).
- **Relatórios:** totais de despesas (RF-DSP-05) são agregados em memória e relatórios usam JPQL com projeções.
- **Segurança:** `login` e `refresh` são isentos de CSRF (o refresh usa cookie `SameSite=Strict`); os demais `POST` exigem `X-XSRF-TOKEN`.
- **Desempenho:** o teste k6 (RNF-10) roda no `gcc188-infra`, não neste repositório.
