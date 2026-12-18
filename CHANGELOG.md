# Changelog

## [0.7.2](https://github.com/gcc188-cooperativa/gcc188-backend/compare/v0.7.1...v0.7.2) (2026-12-18)


### Bug Fixes

* **shared:** rejeitar deslocamento de paginação acima de int ([#186](https://github.com/gcc188-cooperativa/gcc188-backend/issues/186)) ([637e4c8](https://github.com/gcc188-cooperativa/gcc188-backend/commit/637e4c8730d98c1dd23398d5c2d3142c7012c0fc))

## [0.7.1](https://github.com/gcc188-cooperativa/gcc188-backend/compare/v0.7.0...v0.7.1) (2026-12-18)


### Bug Fixes

* **shared:** rejeitar parâmetros de consulta tipados vazios ([#182](https://github.com/gcc188-cooperativa/gcc188-backend/issues/182)) ([79b6cee](https://github.com/gcc188-cooperativa/gcc188-backend/commit/79b6ceedaa61e1896cc4ef79379fbe3463a9dc69))
* **shared:** responder problem+json e validar valores monetários ([#179](https://github.com/gcc188-cooperativa/gcc188-backend/issues/179)) ([3493154](https://github.com/gcc188-cooperativa/gcc188-backend/commit/3493154cfe494ea244e2bf1bcfe7d47f12f6a1b5))

## [0.7.0](https://github.com/gcc188-cooperativa/gcc188-backend/compare/v0.6.2...v0.7.0) (2026-12-15)


### Features

* **shared:** consumir contrato OpenAPI gerado (D06/D07) ([#172](https://github.com/gcc188-cooperativa/gcc188-backend/issues/172)) ([68e075a](https://github.com/gcc188-cooperativa/gcc188-backend/commit/68e075a0e625ab20958593198c2aa322d3fb120f))

## [0.6.2](https://github.com/gcc188-cooperativa/gcc188-backend/compare/v0.6.1...v0.6.2) (2026-12-14)


### Bug Fixes

* **build:** adicionar buildpack do health checker ([#167](https://github.com/gcc188-cooperativa/gcc188-backend/issues/167)) ([e1dca31](https://github.com/gcc188-cooperativa/gcc188-backend/commit/e1dca31c775555bbb5117832ec29ff56fb8e2fa4))

## [0.6.1](https://github.com/gcc188-cooperativa/gcc188-backend/compare/v0.6.0...v0.6.1) (2026-12-14)


### Bug Fixes

* **build:** habilitar health checker do Paketo ([#163](https://github.com/gcc188-cooperativa/gcc188-backend/issues/163)) ([aba3a77](https://github.com/gcc188-cooperativa/gcc188-backend/commit/aba3a77c461ea6f6c7f1c0686a9665d0f4813f84))

## [0.6.0](https://github.com/gcc188-cooperativa/gcc188-backend/compare/v0.5.0...v0.6.0) (2026-12-13)


### Features

* **auth:** autenticação JWT, sessões e CSRF (RF-AUT-01 a 03) ([9b494db](https://github.com/gcc188-cooperativa/gcc188-backend/commit/9b494dbbde3c82d10cab907909f109fa03e80b92))
* **clientes:** cadastro e vínculo de clientes (RF-CLI-01 a 04) ([d0114ea](https://github.com/gcc188-cooperativa/gcc188-backend/commit/d0114eaa10deab2bb8d13f9da5372a005ef6e55d))
* **contratos:** ciclo de aprovação e cronograma de pagamentos (RF-CTR-01 a 10) ([84b2486](https://github.com/gcc188-cooperativa/gcc188-backend/commit/84b2486f93b5a62f7a65a1978c95d0f78ad9a984))
* **cooperandos:** cadastro e vínculo de cooperandos (RF-COO-01 a 04) ([8e473af](https://github.com/gcc188-cooperativa/gcc188-backend/commit/8e473af0152924c6f45e4703d5cb937a70539d4d))
* **despesas:** despesas por origem e totalização (RF-DSP-01 a 05) ([f1be183](https://github.com/gcc188-cooperativa/gcc188-backend/commit/f1be1838fa2dafa534e7f20d2018e18203ffa057))
* **pagamentos:** baixa, repasse e estorno (RF-PAG-01 a 05) ([147a73c](https://github.com/gcc188-cooperativa/gcc188-backend/commit/147a73cdcfd49516b04b9b56dfc9be9151acd3c5))
* promoção de develop para master (Sprint 3) ([#149](https://github.com/gcc188-cooperativa/gcc188-backend/issues/149)) ([69a679b](https://github.com/gcc188-cooperativa/gcc188-backend/commit/69a679b4d7ccbbfb588b41383954123e3385b523))
* **relatorios:** extratos, resumo financeiro e inadimplência (RF-REL-01 a 04) ([9f211e4](https://github.com/gcc188-cooperativa/gcc188-backend/commit/9f211e4cf59258ea47a812449c22cf5100017883))
* **shared:** erros RFC 9457, paginação, auditoria e tempo de negócio ([7d84729](https://github.com/gcc188-cooperativa/gcc188-backend/commit/7d847298222b0e6de4e2eac95b2c029c6fd24c53))
* **usuarios:** cadastro de usuários (CRUD, RF-USR-01 a 04) ([b8ebfad](https://github.com/gcc188-cooperativa/gcc188-backend/commit/b8ebfadeecd82098134745a70d55973c82e0a474))


### Bug Fixes

* **ci:** apontar o PR de release para o master (D30) ([#65](https://github.com/gcc188-cooperativa/gcc188-backend/issues/65)) ([e8f8856](https://github.com/gcc188-cooperativa/gcc188-backend/commit/e8f8856f8a89f82fff62ade2e6b1e4aca93c13fe))
* **ci:** bump da action do Trivy para v0.36.0 ([#1](https://github.com/gcc188-cooperativa/gcc188-backend/issues/1)) ([68ee8c0](https://github.com/gcc188-cooperativa/gcc188-backend/commit/68ee8c07b7e6b6cf156967fe44cf1e551ddaf8bd))
* **ci:** publicar a imagem no mesmo run do release-please (D30) ([#135](https://github.com/gcc188-cooperativa/gcc188-backend/issues/135)) ([27e7d3f](https://github.com/gcc188-cooperativa/gcc188-backend/commit/27e7d3f289ef9ec88ee16bcb2b9b67b6f070188b))


### Performance Improvements

* **db:** índices das consultas principais ([2e88078](https://github.com/gcc188-cooperativa/gcc188-backend/commit/2e88078cba24de515dc9437337c3b0efeb650159))

## [0.5.0](https://github.com/gcc188-cooperativa/gcc188-backend/compare/gcc188-backend-v0.4.0...gcc188-backend-v0.5.0) (2026-12-03)


### Features

* promoção de develop para master (Sprint 3) ([#149](https://github.com/gcc188-cooperativa/gcc188-backend/issues/149)) ([69a679b](https://github.com/gcc188-cooperativa/gcc188-backend/commit/69a679b4d7ccbbfb588b41383954123e3385b523))

## [0.4.0](https://github.com/gcc188-cooperativa/gcc188-backend/compare/gcc188-backend-v0.3.0...gcc188-backend-v0.4.0) (2026-11-25)


### Features

* **auth:** autenticação JWT, sessões e CSRF (RF-AUT-01 a 03) ([9b494db](https://github.com/gcc188-cooperativa/gcc188-backend/commit/9b494dbbde3c82d10cab907909f109fa03e80b92))
* **clientes:** cadastro e vínculo de clientes (RF-CLI-01 a 04) ([d0114ea](https://github.com/gcc188-cooperativa/gcc188-backend/commit/d0114eaa10deab2bb8d13f9da5372a005ef6e55d))
* **contratos:** ciclo de aprovação e cronograma de pagamentos (RF-CTR-01 a 10) ([84b2486](https://github.com/gcc188-cooperativa/gcc188-backend/commit/84b2486f93b5a62f7a65a1978c95d0f78ad9a984))
* **cooperandos:** cadastro e vínculo de cooperandos (RF-COO-01 a 04) ([8e473af](https://github.com/gcc188-cooperativa/gcc188-backend/commit/8e473af0152924c6f45e4703d5cb937a70539d4d))
* **despesas:** despesas por origem e totalização (RF-DSP-01 a 05) ([f1be183](https://github.com/gcc188-cooperativa/gcc188-backend/commit/f1be1838fa2dafa534e7f20d2018e18203ffa057))
* **pagamentos:** baixa, repasse e estorno (RF-PAG-01 a 05) ([147a73c](https://github.com/gcc188-cooperativa/gcc188-backend/commit/147a73cdcfd49516b04b9b56dfc9be9151acd3c5))
* **relatorios:** extratos, resumo financeiro e inadimplência (RF-REL-01 a 04) ([9f211e4](https://github.com/gcc188-cooperativa/gcc188-backend/commit/9f211e4cf59258ea47a812449c22cf5100017883))
* **shared:** erros RFC 9457, paginação, auditoria e tempo de negócio ([7d84729](https://github.com/gcc188-cooperativa/gcc188-backend/commit/7d847298222b0e6de4e2eac95b2c029c6fd24c53))
* **usuarios:** cadastro de usuários (CRUD, RF-USR-01 a 04) ([b8ebfad](https://github.com/gcc188-cooperativa/gcc188-backend/commit/b8ebfadeecd82098134745a70d55973c82e0a474))


### Bug Fixes

* **ci:** apontar o PR de release para o master (D30) ([#65](https://github.com/gcc188-cooperativa/gcc188-backend/issues/65)) ([e8f8856](https://github.com/gcc188-cooperativa/gcc188-backend/commit/e8f8856f8a89f82fff62ade2e6b1e4aca93c13fe))
* **ci:** bump da action do Trivy para v0.36.0 ([#1](https://github.com/gcc188-cooperativa/gcc188-backend/issues/1)) ([68ee8c0](https://github.com/gcc188-cooperativa/gcc188-backend/commit/68ee8c07b7e6b6cf156967fe44cf1e551ddaf8bd))
* **ci:** publicar a imagem no mesmo run do release-please (D30) ([#135](https://github.com/gcc188-cooperativa/gcc188-backend/issues/135)) ([27e7d3f](https://github.com/gcc188-cooperativa/gcc188-backend/commit/27e7d3f289ef9ec88ee16bcb2b9b67b6f070188b))


### Performance Improvements

* **db:** índices das consultas principais ([2e88078](https://github.com/gcc188-cooperativa/gcc188-backend/commit/2e88078cba24de515dc9437337c3b0efeb650159))

## [0.3.0](https://github.com/gcc188-cooperativa/gcc188-backend/compare/gcc188-backend-v0.2.1...gcc188-backend-v0.3.0) (2026-11-25)


### Bug Fixes

* **api:** aceitar credenciais aninhadas do contrato ([aadd6f4](https://github.com/gcc188-cooperativa/gcc188-backend/commit/aadd6f4))
* **auth:** isentar refresh de csrf conforme o contrato ([b8f9598](https://github.com/gcc188-cooperativa/gcc188-backend/commit/b8f9598))
* **auth:** manter cookie CSRF entre requisições autenticadas ([8c767e5](https://github.com/gcc188-cooperativa/gcc188-backend/commit/8c767e5))
* **contratos:** alinha testes de integração ao contrato renomeado ([#142](https://github.com/gcc188-cooperativa/gcc188-backend/issues/142)) ([7fdeb11](https://github.com/gcc188-cooperativa/gcc188-backend/commit/7fdeb11))
* **shared:** ajusta rotas de integração para cooperados ([#142](https://github.com/gcc188-cooperativa/gcc188-backend/issues/142)) ([baf411f](https://github.com/gcc188-cooperativa/gcc188-backend/commit/baf411f))
* **test(auth):** estabiliza teste de integração do cookie CSRF ([137107a](https://github.com/gcc188-cooperativa/gcc188-backend/commit/137107a))


### Other Changes

* **cooperados:** renomear cooperando para cooperado no backend ([5333f50](https://github.com/gcc188-cooperativa/gcc188-backend/commit/5333f50))
* **build(docker):** adicionar imagem local de desenvolvimento e dockerignore ([92c94e0](https://github.com/gcc188-cooperativa/gcc188-backend/commit/92c94e0))
* **ci:** exigir lefthook no script prepare (tarefa #21) ([310b197](https://github.com/gcc188-cooperativa/gcc188-backend/commit/310b197))

## [0.2.1](https://github.com/gcc188-cooperativa/gcc188-backend/compare/gcc188-backend-v0.2.0...gcc188-backend-v0.2.1) (2026-11-11)


### Bug Fixes

* **ci:** publicar a imagem no mesmo run do release-please (D30) ([#135](https://github.com/gcc188-cooperativa/gcc188-backend/issues/135)) ([27e7d3f](https://github.com/gcc188-cooperativa/gcc188-backend/commit/27e7d3f289ef9ec88ee16bcb2b9b67b6f070188b))

## [0.2.0](https://github.com/gcc188-cooperativa/gcc188-backend/compare/gcc188-backend-v0.1.0...gcc188-backend-v0.2.0) (2026-11-11)


### Features

* **auth:** autenticação JWT, sessões e CSRF (RF-AUT-01 a 03) ([9b494db](https://github.com/gcc188-cooperativa/gcc188-backend/commit/9b494dbbde3c82d10cab907909f109fa03e80b92))
* **clientes:** cadastro e vínculo de clientes (RF-CLI-01 a 04) ([d0114ea](https://github.com/gcc188-cooperativa/gcc188-backend/commit/d0114eaa10deab2bb8d13f9da5372a005ef6e55d))
* **contratos:** ciclo de aprovação e cronograma de pagamentos (RF-CTR-01 a 10) ([84b2486](https://github.com/gcc188-cooperativa/gcc188-backend/commit/84b2486f93b5a62f7a65a1978c95d0f78ad9a984))
* **cooperados:** cadastro e vínculo de cooperados (RF-COO-01 a 04) ([8e473af](https://github.com/gcc188-cooperativa/gcc188-backend/commit/8e473af0152924c6f45e4703d5cb937a70539d4d))
* **despesas:** despesas por origem e totalização (RF-DSP-01 a 05) ([f1be183](https://github.com/gcc188-cooperativa/gcc188-backend/commit/f1be1838fa2dafa534e7f20d2018e18203ffa057))
* **pagamentos:** baixa, repasse e estorno (RF-PAG-01 a 05) ([147a73c](https://github.com/gcc188-cooperativa/gcc188-backend/commit/147a73cdcfd49516b04b9b56dfc9be9151acd3c5))
* **relatorios:** extratos, resumo financeiro e inadimplência (RF-REL-01 a 04) ([9f211e4](https://github.com/gcc188-cooperativa/gcc188-backend/commit/9f211e4cf59258ea47a812449c22cf5100017883))
* **shared:** erros RFC 9457, paginação, auditoria e tempo de negócio ([7d84729](https://github.com/gcc188-cooperativa/gcc188-backend/commit/7d847298222b0e6de4e2eac95b2c029c6fd24c53))
* **usuarios:** cadastro de usuários (CRUD, RF-USR-01 a 04) ([b8ebfad](https://github.com/gcc188-cooperativa/gcc188-backend/commit/b8ebfadeecd82098134745a70d55973c82e0a474))


### Bug Fixes

* **ci:** bump da action do Trivy para v0.36.0 ([#1](https://github.com/gcc188-cooperativa/gcc188-backend/issues/1)) ([68ee8c0](https://github.com/gcc188-cooperativa/gcc188-backend/commit/68ee8c07b7e6b6cf156967fe44cf1e551ddaf8bd))


### Performance Improvements

* **db:** índices das consultas principais ([2e88078](https://github.com/gcc188-cooperativa/gcc188-backend/commit/2e88078cba24de515dc9437337c3b0efeb650159))
