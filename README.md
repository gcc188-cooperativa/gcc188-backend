# gcc188-backend

Backend (API REST) do sistema de gestão da cooperativa de transportes, conforme o
*Levantamento de Requisitos* e o *Design*: Java 25, Spring Boot 4, Spring Data JPA/Hibernate,
Flyway, PostgreSQL, Spring Security com JWT em cookies (Nimbus JOSE).

> **Estado:** build verificado localmente com Java 25 + Gradle 9.1.0 (`compileJava` e
> `compileTestJava` sem avisos de deprecação). Os testes de integração (Testcontainers)
> exigem um daemon Docker ou compatível (ex.: socket da API do Podman em `DOCKER_HOST`).
> Rode `./gradlew build`.

## Como rodar

O pacote de contrato (`br.ufla.gcc188:cooperativa-api-contract:0.4.0`) é baixado do
GitHub Packages, que exige autenticação mesmo em pacote público. Exporte um token com
`read:packages` antes de rodar o Gradle (o CI usa `GITHUB_ACTOR`/`GITHUB_TOKEN`):

```bash
export GITHUB_ACTOR="<seu-usuario>"
export GITHUB_TOKEN="<token com read:packages>"
docker run -d --name pg -e POSTGRES_DB=cooperativa -e POSTGRES_USER=cooperativa \
  -e POSTGRES_PASSWORD=cooperativa -p 5432:5432 postgres:17
SPRING_PROFILES_ACTIVE=dev ./gradlew bootRun
```

O perfil `dev` cria o administrador `admin@cooperativa.local` / `Troque-me-agora-123`
(troca de senha obrigatória no primeiro acesso) e usa cookies sem `Secure`.
Em produção: `app.auth.jwt-secret` (≥ 32 bytes), `app.bootstrap.admin.*`, `spring.datasource.*`
como *secrets* em `/run/secrets/` (configtree) ou variáveis de ambiente.
Actuator na porta 8081 (não publicar).

## Estrutura (Design, seção 5)

Pacotes por módulo, com camadas internas: `br.ufla.cooperativa.{shared,auth,usuarios,cooperados,clientes,contratos,pagamentos,despesas,relatorios}`
e, em cada um, `service/ web/ persistence/`. Os DTOs e enumerações vêm do pacote de contrato
gerado (`br.ufla.gcc188.cooperativa.api[.model]`), e os controladores implementam as interfaces
geradas. `web` nunca depende de `persistence` (regra A1, verificada por ArchUnit); os serviços
devolvem os modelos do contrato.

* Eventos síncronos: `ContratoAprovado` gera o cronograma; `ContratoCancelado` cancela PREVISTO;
  `SessoesInvalidadas` revoga refresh tokens.
* Portas: `PendenciasFinanceiras` (encerramento, RN06) e `PagamentosDoContrato` (detalhe do contrato).
* Escopo (RN10): `EscopoDoUsuario` gera a `Specification`; fora do escopo → 404.
* Erros: `application/problem+json` (RFC 9457) com `campos_invalidos`, `codigo_regra`, `correlation_id`.
* Autenticação: `ACCESS_TOKEN` (JWT, 15 min), `REFRESH_TOKEN` (rotativo, 7 dias, hash SHA-256 no banco,
  reuso revoga a família), `XSRF-TOKEN` + `X-XSRF-TOKEN`. Bloqueio após 5 falhas por 15 min.

## Releases, imagens e ramos

- **Fluxo:** _Git Flow_ adaptado (Design, cap. 3). `develop` é o branch de integração e
  o branch padrão no GitHub; `master` recebe somente o PR de promoção de `develop` ou o
  PR automático do Release Please.
- **Versões:** o Release Please abre o PR de release a cada push em `master`; ao integrá-lo,
  cria a tag `vX.Y.Z` (sem prefixo de componente) e a release. As tags históricas usam
  `gcc188-backend-vX.Y.Z` (até `0.5.0`). O PR de retorno leva a versão e o changelog de
  volta para `develop` por _merge commit_.
- **Imagens no GHCR** (`ghcr.io/gcc188-cooperativa/gcc188-backend`):
  - `edge` e `sha-<commit>`: o CI publica a cada push em `develop`, somente depois do job
    `build` passar;
  - `X.Y.Z`: o workflow de release publica quando a tag é criada em `master`;
  - o pacote é público (leitura anônima de `edge`, `X.Y.Z` e `latest`), conforme a
    decisão de distribuição do projeto.

## Regras de uso do Git (tarefa #21)

- **Ramos:** _Git Flow_ adaptado (Design, cap. 3) — `master` recebe somente PR de `develop` (ou o PR automático de _release_); trabalho em `feat/*`, `fix/*`, `docs/*`, `chore/*`, `ci/*`, `test/*` e `hotfix/*`, com PR revisado e _squash merge_ em `develop`. Release Please cria a tag `vX.Y.Z` (ver “Releases, imagens e ramos”).
- **Commits:** _Conventional Commits_ `tipo(escopo): descrição (RF-xxx-NN)`; o escopo é o módulo (`auth`, `usuarios`, `cooperados`, `clientes`, `contratos`, `pagamentos`, `despesas`, `relatorios`, `shared`, além de `ci`, `deps`, `docs`, `build`, `config`). Ex.: `feat(usuarios): inativar usuário (RF-USR-04)`. Referência sugerida na tarefa: [iuricode/padrões-de-commits](https://github.com/iuricode/padroes-de-commits); adotamos Conventional Commits em vez disso por compatibilidade com commitlint, Release Please e geração automática de changelog.
- **Pastas:** código e testes em `src/main/` e `src/test/`; migrações versionadas em `src/main/resources/db/migration/`. Documentação de requisitos/design fica em `gcc188-docs`; nada de documento foi inserido neste repositório.
- **`.gitignore`:** ignora artefatos gerados e arquivos locais para evitar sujeira no repositório e vazamento de segredos.
  - `.gradle/`, `build/`: cache e saídas do Gradle, reproduzíveis pelo build.
  - `node_modules/`: dependências do tooling Node (commitlint/lefthook), instaladas por `npm ci`.
  - `.idea/`, `.vscode/`, `*.iml`: metadados de IDE/editor, específicos da máquina.
  - `.env`, `.env.*` (exceto `.env.example`), `secrets/`: credenciais e configuração local sensível.
  - `*.log`, `.DS_Store`, `Thumbs.db`: logs e arquivos de sistema operacional.
- **Verificação:** `lefthook` roda `commit-msg` (commitlint) e `pre-push` (`./gradlew test --tests '*Test' -x jacocoTestReport`); o CI valida em PR o commitlint, o título do PR, o `build` (Testcontainers) e o CodeQL, publica as imagens `edge`/`sha-<commit>` em `develop` e o Release Please gera o _changelog_. O `commitlint.config.js` fixa a lista de escopos alinhada aos módulos acima.

## Desvios e decisões a confirmar

1. **Contrato (D06/D07):** consumido via Maven (`br.ufla.gcc188:cooperativa-api-contract:0.4.0`,
   GitHub Packages); os DTOs manuais e as enumerações de domínio foram substituídos pelos
   modelos e interfaces gerados. As divergências de contrato/backend estão documentadas em
   `gcc188-api-contract/docs/divergencias-backend.md`.
2. **MapStruct (D12)** não usado: mapeamentos manuais dos modelos gerados (`paraResponse`). **Lombok** adicionado para entidades.
3. **Spotless/Checkstyle** fora do build; **JaCoCo** gera relatório e o `check` exige 95% de
   instruções e linhas (acima do limite de 70% do RNF-11).
4. **`cpf` e `token_hash`** são `VARCHAR` (não `CHAR`), para o `ddl-auto=validate` do Hibernate.
5. **A4 (ArchUnit)** não aplicada: entidades de módulos diferentes se associam por JPA
   (pagamento→contrato, despesa→cooperado/contrato), como as chaves estrangeiras exigem.
6. **RN03 × parcela:** a taxa só é comparada ao bruto de cada parcela ao *submeter* (e aprovar),
   pois CA-02 parte de um RASCUNHO já existente com taxa inválida.
7. Quem elabora o contrato não o aprova (RN12): responde 422 `RN12` (ex.: administrador que criou).
8. Totais de despesas (RF-DSP-05) agregados em memória; relatórios usam JPQL com projeções.
9. `login` e `refresh` são isentos de CSRF (o refresh usa cookie `SameSite=Strict`, conforme o contrato); demais `POST` exigem `X-XSRF-TOKEN`.
10. Versão do Spring Boot fixada em `4.0.0` no catálogo (PD12): ajustar para a linha estável vigente.
11. k6 (desempenho) é executado no repositório de infraestrutura, conforme o Design; o backend não o roda no próprio CI.

## Testes

`./gradlew test` — unitários (taxa, parcelamento, estados, documentos), ArquiteturaTest (A1, A2, A3, A5, A6)
e `FluxoContratoIntegrationTest` (PostgreSQL via Testcontainers; requer Docker): CA-01, CA-04, CA-05, CA-11.

O CI também valida o contrato com Schemathesis contra a aplicação em execução e aplica as migrações da
última *tag* seguidas das atuais no mesmo banco, deixando o Hibernate validar o esquema (CA-14). Os jobs
`contrato` e `migracoes` ficam em `.github/workflows/ci.yml`, com a configuração do Schemathesis em
`.github/schemathesis/`.
