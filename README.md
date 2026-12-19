# gcc188-backend

API REST do sistema de gestão da cooperativa de transportes, implementada conforme o *Levantamento de Requisitos* e o *Design* de `gcc188-docs`. Consome o contrato `br.ufla.gcc188:cooperativa-api-contract` (versão atual `0.4.1`) e implementa as interfaces geradas pelo `gcc188-api-contract`.

**Stack:** Java 25, Spring Boot 4.2.0, Spring Data JPA/Hibernate, Flyway, PostgreSQL 18, Spring Security com JWT em cookies (Nimbus JOSE), Jakarta Bean Validation, Testcontainers, ArchUnit e JaCoCo. Build com Gradle 9.1.0 (Kotlin DSL).

## Início rápido (desenvolvimento)

Requisitos: Java 25 (ou toolchain compatível) e PostgreSQL; para testes de integração, Docker ou Podman. O pacote do contrato vem do GitHub Packages e exige token `read:packages` mesmo em repositório público:

```bash
export GITHUB_ACTOR="<seu-usuario>"
export GITHUB_TOKEN="<token com read:packages>"

docker run -d --name pg -e POSTGRES_DB=cooperativa -e POSTGRES_USER=cooperativa \
  -e POSTGRES_PASSWORD=cooperativa -p 5432:5432 postgres:18

SPRING_PROFILES_ACTIVE=dev ./gradlew bootRun
```

No perfil `dev`, a API sobe em `http://localhost:8080`, usa cookies sem `Secure` e cria o administrador `admin@cooperativa.local` / `Troque-me-agora-123` (troca de senha obrigatória no primeiro acesso). O Actuator fica na porta `8081` e não deve ser publicado.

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
./gradlew test         # unitários, ArquiteturaTest e integrações (Testcontainers)
./gradlew build        # build + testes + verificação de cobertura
```

Os testes de integração usam Testcontainers e exigem Docker/Podman; se `DOCKER_HOST` não estiver definido, o build procura automaticamente o socket do Podman. O `check` exige 95% de instruções e linhas no JaCoCo. O `lefthook` valida `commit-msg` (commitlint) e roda os testes unitários no `pre-push`.

`ArquiteturaTest` verifica A1, A2, A3, A5 e A6; `FluxoContratoIntegrationTest` cobre CA-01, CA-04, CA-05 e CA-11; `MigracaoAtualizacaoTest` valida CA-14. O CI também executa Schemathesis contra o contrato publicado (configuração em `.github/schemathesis/`).
