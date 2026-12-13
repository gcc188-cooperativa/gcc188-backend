<!-- Título no padrão Conventional Commits: `tipo(escopo): descrição (RF-xxx-NN)`.
     O job `titulo-do-pr` do CI valida o título. -->

## O que muda

<!-- Resumo objetivo da alteração e do porquê. -->

## Rastreabilidade

- **Requisitos funcionais (RF):** RF-XXX-NN (ou `—`)
- **Requisitos não funcionais (RNF):** RNF-NN (ou `—`)
- **Cartão do Kanban:** #NN (link do cartão/projeto)
- **Issue:** closes #NN

## Como validar

<!-- Passos para reproduzir/testar a mudança e evidência (saída de teste, curl, print). -->

## Checklist

- [ ] Título do PR no padrão Conventional Commits (`tipo(escopo): descrição (RF-xxx-NN)`).
- [ ] `./gradlew build` verde localmente — cole a evidência ou justifique a ausência.
- [ ] Testes automatizados adicionados/atualizados para o comportamento novo.
- [ ] Documentação (`README`, `TESTES.md` ou Design) atualizada quando aplicável.
- [ ] Sem segredos, credenciais ou artefatos gerados no diff.
- [ ] PR aberto para `develop`; promoção para `master` só via PR de `develop` ou de release.
