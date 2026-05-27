---
description: "Lista de tarefas — Pagamento Mensal de Benefícios Sociais"
---

# Tasks: Pagamento Mensal de Benefícios Sociais

**Input**: Design documents em [specs/002-sifap-pagamento-mensal/](./)

**Prerequisites**: [plan.md](plan.md), [spec.md](spec.md). Os artefatos de Phase 0/1 (`research.md`, `data-model.md`, `contracts/`, `quickstart.md`) são gerados como tarefas explícitas abaixo (não pré-existem).

**Tests**: **INCLUÍDOS**. Razão: Princípio V da [constituição](../../.specify/memory/constitution.md) exige test-first e suíte de equivalência regra-a-regra contra o Natural para toda FR com `source_legacy:` apontando para `.NSN`. SC-003 reforça (≥99% paridade, ≤R$ 0,01).

**Organization**: Tarefas agrupadas por user story (US1, US2, US3) para permitir entrega incremental. MVP = US1 isolada.

## Format: `[ID] [P?] [Story?] Description`

- **[P]** = paralelizável (arquivo diferente, sem dependência de tarefa incompleta)
- **[Story]** = US1 / US2 / US3 quando aplicável (Setup, Foundation, Polish não levam label)
- Cada tarefa cita caminho de arquivo exato

## Path Conventions

Estrutura **Web app** (Opção 2) conforme [plan.md#project-structure](plan.md):
- Backend Java: `backend/src/main/java/br/gov/serpro/sifap/`
- Backend tests: `backend/src/test/java/br/gov/serpro/sifap/`
- Frontend Next.js: `frontend/app/`, `frontend/components/`, `frontend/lib/`
- Infra: `infra/compose/`, `infra/terraform/`

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Inicialização dos projetos backend e frontend, toolchain e protótipo.

- [ ] T001 Criar estrutura de diretórios `backend/`, `frontend/`, `infra/compose/`, `infra/terraform/` na raiz do repo conforme [plan.md#project-structure](plan.md)
- [ ] T002 [P] Inicializar projeto Maven em [backend/pom.xml](../../backend/pom.xml) com Spring Boot 3.3, Java 21, dependências `web`, `data-jpa`, `batch`, `security`, `validation`, `actuator`, Flyway 10, MapStruct 1.5, springdoc-openapi 2.x, Testcontainers 1.20
- [ ] T003 [P] Inicializar projeto Next.js 15 em [frontend/package.json](../../frontend/package.json) com TypeScript 5 strict, Tailwind CSS 3.4, shadcn/ui, Zod, React Hook Form, Vitest, Playwright
- [ ] T004 [P] Configurar Spotless + Checkstyle no backend ([backend/pom.xml](../../backend/pom.xml)) e ESLint + Prettier no frontend ([frontend/.eslintrc.json](../../frontend/.eslintrc.json), [frontend/.prettierrc](../../frontend/.prettierrc))
- [ ] T005 [P] Criar [infra/compose/docker-compose.yml](../../infra/compose/docker-compose.yml) com PostgreSQL 16, serviço backend e serviço frontend para uso local no workshop
- [ ] T006 [P] Criar symlinks ou pastas `prototype/backend` → `backend/` e `prototype/frontend` → `frontend/` (referência exigida por [copilot-instructions.md](../../.github/copilot-instructions.md))
- [ ] T007 Adicionar workflow CI [.github/workflows/legacy-traceability.yml](../../.github/workflows/legacy-traceability.yml) que falha o PR se algum FR em `specs/**/spec.md` não tiver linha `source_legacy:`

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Bases compartilhadas por todas as user stories — schema, segurança, BC skeleton.

**⚠ CRITICAL**: Nenhuma user story pode começar antes desta fase completar.

### Phase 0/1 do plan (Research + Design)

- [ ] T008 Criar [specs/002-sifap-pagamento-mensal/research.md](research.md) cobrindo os 6 itens listados em [plan.md#phase-0-research](plan.md) (Spring Batch resumability, outbox, fixture, estratégia plugável, PII masking, BigDecimal precision)
- [ ] T009 [P] Criar [specs/002-sifap-pagamento-mensal/data-model.md](data-model.md) com agregado `Pagamento` (raiz), VOs `Competencia`, `ValorMonetario`, `Cpf`, invariantes (liquido ≥ 0, unicidade da tupla), diagrama Mermaid
- [ ] T010 [P] Criar [specs/002-sifap-pagamento-mensal/contracts/pagamento-api.yaml](contracts/pagamento-api.yaml) (OpenAPI 3.1) com `POST /api/v1/folhas/{programa}/{ano}-{mes}/fechamento`, `POST .../estorno`, `GET /api/v1/pagamentos/{id}`, `GET /api/v1/pagamentos/{id}/auditoria`
- [ ] T011 [P] Criar [specs/002-sifap-pagamento-mensal/contracts/calculo-api.yaml](contracts/calculo-api.yaml) (OpenAPI 3.1) com `POST /api/v1/calculos/previa`
- [ ] T012 [P] Criar [specs/002-sifap-pagamento-mensal/quickstart.md](quickstart.md) com passo-a-passo `docker compose up` + seed fixture + disparo US1 via curl + conferência do resumo

### ADRs bloqueadoras de `/speckit.implement`

- [ ] T013 [P] Criar ADR-001 em [docs/adr/ADR-001-estrategia-contribuicao-social.md](../../docs/adr/ADR-001-estrategia-contribuicao-social.md) decidindo estrutura da estratégia plugável FR-015 (a interface + qualifier `@ConditionalOnProperty`; a escolha da implementação oficial fica em aberto para A/B)
- [ ] T014 [P] Criar ADR-002 em [docs/adr/ADR-002-politica-desconto-nao-absorvido.md](../../docs/adr/ADR-002-politica-desconto-nao-absorvido.md) (FR-023 — acúmulo, prescrição ou absorção em competência futura)
- [ ] T015 [P] Criar ADR-003 em [docs/adr/ADR-003-mapeamento-jpa-desconto.md](../../docs/adr/ADR-003-mapeamento-jpa-desconto.md) (PE group `BENEFICIARIO.DESCONTOS` → entidade JPA)
- [ ] T016 [P] Criar ADR-004 em [docs/adr/ADR-004-chave-idempotencia-pagamento.md](../../docs/adr/ADR-004-chave-idempotencia-pagamento.md) (`UNIQUE(cpf, programa, ano, mes)` + liberação por estorno explícito — FR-016/017)
- [ ] T017 [P] Criar ADR-005 em [docs/adr/ADR-005-snapshot-regra-formato.md](../../docs/adr/ADR-005-snapshot-regra-formato.md) (JSONB vs tabela normalizada — FR-003)

### Schema e migrações

- [ ] T018 Criar Flyway migration [backend/src/main/resources/db/migration/V001__schema_pagamento.sql](../../backend/src/main/resources/db/migration/V001__schema_pagamento.sql) com schema `sifap_pagamento`, tabelas `pagamento`, `desconto_aplicado`, `snapshot_regra`, sem constraints de idempotência ainda
- [ ] T019 Criar Flyway migration [backend/src/main/resources/db/migration/V002__constraint_idempotencia.sql](../../backend/src/main/resources/db/migration/V002__constraint_idempotencia.sql) com `UNIQUE(cpf, programa_id, ano, mes) WHERE status <> 'ESTORNADO'` (FR-016)
- [ ] T020 Criar Flyway migration [backend/src/main/resources/db/migration/V003__outbox_auditoria.sql](../../backend/src/main/resources/db/migration/V003__outbox_auditoria.sql) com tabelas `evento_auditoria` e `outbox_auditoria` (FR-019)
- [ ] T021 Criar Flyway migration [backend/src/main/resources/db/migration/V004__legado_ro_views.sql](../../backend/src/main/resources/db/migration/V004__legado_ro_views.sql) com schema `legado_ro` + views read-only mock de `beneficiario_ro` e `programa_social_ro` (A2 do spec)

### Infraestrutura cross-cutting

- [ ] T022 [P] Implementar `PiiMaskingFilter` em [backend/src/main/java/br/gov/serpro/sifap/pagamento/infra/security/PiiMaskingFilter.java](../../backend/src/main/java/br/gov/serpro/sifap/pagamento/infra/security/PiiMaskingFilter.java) (Logback `MessageConverter` mascarando CPF — FR-020, Princípio IV)
- [ ] T023 [P] Configurar Spring Security + OAuth2 Resource Server JWT em [backend/src/main/java/br/gov/serpro/sifap/pagamento/infra/security/SecurityConfig.java](../../backend/src/main/java/br/gov/serpro/sifap/pagamento/infra/security/SecurityConfig.java) (A3 do spec)
- [ ] T024 [P] Implementar `GlobalExceptionHandler` em [backend/src/main/java/br/gov/serpro/sifap/pagamento/api/GlobalExceptionHandler.java](../../backend/src/main/java/br/gov/serpro/sifap/pagamento/api/GlobalExceptionHandler.java) com códigos de erro estáveis (`PROGRAMA_SUSPENSO`, `PROGRAMA_ENCERRADO`, `BENEFICIARIO_INATIVO`, `BLOQUEADO_CLASSIFICACAO`, `DUPLICATE_PAYMENT`) e mascaramento de PII em payload
- [ ] T025 [P] Configurar CORS allowlist por ambiente em [backend/src/main/resources/application.yml](../../backend/src/main/resources/application.yml) (sem `*`, Princípio IV)
- [ ] T026 [P] Implementar `SnapshotRegraService` skeleton em [backend/src/main/java/br/gov/serpro/sifap/pagamento/domain/service/SnapshotRegraService.java](../../backend/src/main/java/br/gov/serpro/sifap/pagamento/domain/service/SnapshotRegraService.java) (FR-003)
- [ ] T027 [P] Implementar Outbox publisher scheduled em [backend/src/main/java/br/gov/serpro/sifap/pagamento/infra/outbox/OutboxPublisher.java](../../backend/src/main/java/br/gov/serpro/sifap/pagamento/infra/outbox/OutboxPublisher.java) (FR-019)
- [ ] T028 Criar entrypoint `SifapApplication` + `PagamentoModuleConfig` em [backend/src/main/java/br/gov/serpro/sifap/SifapApplication.java](../../backend/src/main/java/br/gov/serpro/sifap/SifapApplication.java) e [backend/src/main/java/br/gov/serpro/sifap/pagamento/config/PagamentoModuleConfig.java](../../backend/src/main/java/br/gov/serpro/sifap/pagamento/config/PagamentoModuleConfig.java)

### Fixture de equivalência (gate de testes)

- [ ] T029 [P] Criar fixture sintética em [backend/src/test/resources/fixtures/legado/calcbenef-baseline.csv](../../backend/src/test/resources/fixtures/legado/calcbenef-baseline.csv) (100 beneficiários: 10 inativos, 90 ativos com perfis diversos — Independent Test US1)
- [ ] T030 [P] Implementar `FixtureLegadoLoader` em [backend/src/test/java/br/gov/serpro/sifap/pagamento/equivalencia/FixtureLegadoLoader.java](../../backend/src/test/java/br/gov/serpro/sifap/pagamento/equivalencia/FixtureLegadoLoader.java) (SC-003)

### Frontend foundation

- [ ] T031 [P] Configurar `frontend/lib/api-client.ts` em [frontend/lib/api-client.ts](../../frontend/lib/api-client.ts) tipado contra OpenAPI (gera tipos via `openapi-typescript` a partir de T010/T011)
- [ ] T032 [P] Configurar layout raiz e tema shadcn/ui em [frontend/app/layout.tsx](../../frontend/app/layout.tsx) e [frontend/components/ui/](../../frontend/components/ui/)
- [ ] T033 [P] Implementar `CpfMasked` component em [frontend/components/pii/cpf-masked.tsx](../../frontend/components/pii/cpf-masked.tsx) (FR-020 client-side)

**Checkpoint**: Foundation pronta — user stories podem iniciar em paralelo.

---

## Phase 3: User Story 1 — Gerar folha mensal de um programa social (Priority: P1) 🎯 MVP

**Goal**: Operador dispara fechamento mensal para um programa; sistema percorre beneficiários ativos, calcula bruto/descontos/líquido, persiste pagamentos com idempotência, emite resumo executivo.

**Independent Test**: Executar fechamento em competência de teste com fixture de 100 beneficiários (10 inativos + 90 ativos) e verificar: (a) 90 pagamentos gerados; (b) cada `(cpf, programa, competência)` único; (c) reexecução não duplica; (d) resumo consistente. Substitui [`BATCHPGT.NSN`](../../01-arqueologia/legado-sifap/natural-programs/BATCHPGT.NSN).

### Tests for User Story 1 ⚠ (write FIRST, ensure FAIL)

- [ ] T034 [P] [US1] Teste unitário `CompetenciaTest` em [backend/src/test/java/br/gov/serpro/sifap/pagamento/domain/model/CompetenciaTest.java](../../backend/src/test/java/br/gov/serpro/sifap/pagamento/domain/model/CompetenciaTest.java) cobrindo FR-001 e FR-002 (recusa futura > 1 mês)
- [ ] T035 [P] [US1] Teste unitário `CalculoBrutoTest` em [backend/src/test/java/br/gov/serpro/sifap/pagamento/domain/service/CalculoBrutoTest.java](../../backend/src/test/java/br/gov/serpro/sifap/pagamento/domain/service/CalculoBrutoTest.java) cobrindo FR-007 (`bruto = base × fator_faixa`) e FR-008 (dezembro: +13º + abono configurável default R$ 50,00)
- [ ] T036 [P] [US1] Teste unitário `AplicacaoDescontosTest` em [backend/src/test/java/br/gov/serpro/sifap/pagamento/domain/service/AplicacaoDescontosTest.java](../../backend/src/test/java/br/gov/serpro/sifap/pagamento/domain/service/AplicacaoDescontosTest.java) cobrindo FR-010/011 (janela vigência), FR-013 (teto 30% não-judicial + alerta `TETO_DESCONTO_APLICADO`), FR-014 (judicial ignora teto), FR-023 (floor zero + `desconto_nao_absorvido`)
- [ ] T037 [P] [US1] Teste unitário `EstrategiaContribuicaoSocialTest` em [backend/src/test/java/br/gov/serpro/sifap/pagamento/domain/strategy/EstrategiaContribuicaoSocialTest.java](../../backend/src/test/java/br/gov/serpro/sifap/pagamento/domain/strategy/EstrategiaContribuicaoSocialTest.java) cobrindo FR-015 (3% flat / 3-5-7-9% progressivo / strategy switch por config)
- [ ] T038 [P] [US1] Teste integração `FechamentoFolhaIT` em [backend/src/test/java/br/gov/serpro/sifap/pagamento/integration/FechamentoFolhaIT.java](../../backend/src/test/java/br/gov/serpro/sifap/pagamento/integration/FechamentoFolhaIT.java) com Testcontainers cobrindo: 90 pagamentos gerados, idempotência (FR-016 — reexecução rejeitada), bloqueio por programa suspenso (FR-006 — `PROGRAMA_SUSPENSO`/`PROGRAMA_ENCERRADO`), bloqueio `BLOQUEADO_CLASSIFICACAO` por tipo `C` (FR-012)
- [ ] T039 [P] [US1] Teste de contrato `FolhaApiContractTest` em [backend/src/test/java/br/gov/serpro/sifap/pagamento/api/FolhaApiContractTest.java](../../backend/src/test/java/br/gov/serpro/sifap/pagamento/api/FolhaApiContractTest.java) validando endpoint vs. [contracts/pagamento-api.yaml](contracts/pagamento-api.yaml)
- [ ] T040 [P] [US1] Teste equivalência `EquivalenciaCalcBenefTest` em [backend/src/test/java/br/gov/serpro/sifap/pagamento/equivalencia/EquivalenciaCalcBenefTest.java](../../backend/src/test/java/br/gov/serpro/sifap/pagamento/equivalencia/EquivalenciaCalcBenefTest.java) carregando fixture T029 e validando ≥99% de paridade líquido vs. Natural com Δ ≤ R$ 0,01 (SC-003, Princípio V)
- [ ] T041 [P] [US1] Teste E2E Playwright em [frontend/tests/e2e/fechamento.spec.ts](../../frontend/tests/e2e/fechamento.spec.ts) cobrindo: operador abre tela, dispara fechamento, vê resumo
- [ ] T042 [P] [US1] Teste retomada `FechamentoRetomadaIT` em [backend/src/test/java/br/gov/serpro/sifap/pagamento/integration/FechamentoRetomadaIT.java](../../backend/src/test/java/br/gov/serpro/sifap/pagamento/integration/FechamentoRetomadaIT.java) cobrindo FR-018 (falha parcial → retomada sem reprocessamento)

### Implementation for User Story 1

**Domain (puro, sem Spring/JPA)**:

- [ ] T043 [P] [US1] Implementar VO `Cpf` em [backend/src/main/java/br/gov/serpro/sifap/pagamento/domain/model/Cpf.java](../../backend/src/main/java/br/gov/serpro/sifap/pagamento/domain/model/Cpf.java) (validação dígitos, `toString()` mascarado por padrão)
- [ ] T044 [P] [US1] Implementar VO `Competencia` em [backend/src/main/java/br/gov/serpro/sifap/pagamento/domain/model/Competencia.java](../../backend/src/main/java/br/gov/serpro/sifap/pagamento/domain/model/Competencia.java) (FR-001/002)
- [ ] T045 [P] [US1] Implementar VO `ValorMonetario` em [backend/src/main/java/br/gov/serpro/sifap/pagamento/domain/model/ValorMonetario.java](../../backend/src/main/java/br/gov/serpro/sifap/pagamento/domain/model/ValorMonetario.java) (BigDecimal escala 2, HALF_EVEN)
- [ ] T046 [P] [US1] Implementar entidade de domínio `Pagamento` (raiz de agregado) em [backend/src/main/java/br/gov/serpro/sifap/pagamento/domain/model/Pagamento.java](../../backend/src/main/java/br/gov/serpro/sifap/pagamento/domain/model/Pagamento.java) com invariante `liquido ≥ 0` e campo `descontoNaoAbsorvido`
- [ ] T047 [P] [US1] Implementar `DescontoAplicado` e `TipoDesconto` em [backend/src/main/java/br/gov/serpro/sifap/pagamento/domain/model/DescontoAplicado.java](../../backend/src/main/java/br/gov/serpro/sifap/pagamento/domain/model/DescontoAplicado.java) com tipo `PENDENTE_CLASSIFICACAO` para `'C'` fantasma (FR-012)
- [ ] T048 [P] [US1] Implementar interface `EstrategiaContribuicaoSocial` + 3 implementações (`Flat3Strategy`, `Progressiva3579Strategy`, `FuturaStrategy` placeholder) em [backend/src/main/java/br/gov/serpro/sifap/pagamento/domain/strategy/](../../backend/src/main/java/br/gov/serpro/sifap/pagamento/domain/strategy/) — FR-015
- [ ] T049 [P] [US1] Implementar `TetoDescontoPolicy` (30% não-judicial) em [backend/src/main/java/br/gov/serpro/sifap/pagamento/domain/policy/TetoDescontoPolicy.java](../../backend/src/main/java/br/gov/serpro/sifap/pagamento/domain/policy/TetoDescontoPolicy.java) — FR-013/014
- [ ] T050 [P] [US1] Implementar `FloorZeroPolicy` em [backend/src/main/java/br/gov/serpro/sifap/pagamento/domain/policy/FloorZeroPolicy.java](../../backend/src/main/java/br/gov/serpro/sifap/pagamento/domain/policy/FloorZeroPolicy.java) — FR-023
- [ ] T051 [US1] Implementar `CalculoService` em [backend/src/main/java/br/gov/serpro/sifap/pagamento/domain/service/CalculoService.java](../../backend/src/main/java/br/gov/serpro/sifap/pagamento/domain/service/CalculoService.java) orquestrando bruto (FR-007/008/009) → estratégia (FR-015) → teto (FR-013/014) → floor (FR-023) — depende de T043-T050
- [ ] T052 [US1] Implementar `FechamentoService` em [backend/src/main/java/br/gov/serpro/sifap/pagamento/domain/service/FechamentoService.java](../../backend/src/main/java/br/gov/serpro/sifap/pagamento/domain/service/FechamentoService.java) que valida programa ATIVO (FR-006), snapshot (FR-003), filtra ativos (FR-004), invoca cálculo, retorna resumo (FR-021) — depende de T051

**Infra JPA + Batch**:

- [ ] T053 [P] [US1] Implementar `PagamentoJpaEntity` + `PagamentoRepository` em [backend/src/main/java/br/gov/serpro/sifap/pagamento/infra/jpa/PagamentoJpaEntity.java](../../backend/src/main/java/br/gov/serpro/sifap/pagamento/infra/jpa/PagamentoJpaEntity.java) e `PagamentoRepository.java` (JPA only, sem SQL string — Princípio IV)
- [ ] T054 [P] [US1] Implementar `BeneficiarioRoEntity` + `ProgramaSocialRoEntity` read-only em [backend/src/main/java/br/gov/serpro/sifap/legado/jpa/](../../backend/src/main/java/br/gov/serpro/sifap/legado/jpa/) mapeando `legado_ro.*` (A2 — Strangler)
- [ ] T055 [US1] Implementar Spring Batch `FechamentoFolhaJob` em [backend/src/main/java/br/gov/serpro/sifap/pagamento/infra/batch/FechamentoFolhaJob.java](../../backend/src/main/java/br/gov/serpro/sifap/pagamento/infra/batch/FechamentoFolhaJob.java) com chunk size, reader (beneficiários ativos), processor (chama `FechamentoService`), writer com `UPSERT … ON CONFLICT DO NOTHING` (retomabilidade — FR-018)

**API REST + Frontend US1**:

- [ ] T056 [US1] Implementar `FechamentoFolhaController` em [backend/src/main/java/br/gov/serpro/sifap/pagamento/api/FechamentoFolhaController.java](../../backend/src/main/java/br/gov/serpro/sifap/pagamento/api/FechamentoFolhaController.java) com `POST /api/v1/folhas/{programa}/{ano}-{mes}/fechamento` (Bean Validation + OpenAPI annotations)
- [ ] T057 [US1] Implementar `EstornoFolhaEndpoint` adicionando `POST .../estorno` em [backend/src/main/java/br/gov/serpro/sifap/pagamento/api/FechamentoFolhaController.java](../../backend/src/main/java/br/gov/serpro/sifap/pagamento/api/FechamentoFolhaController.java) — FR-017
- [ ] T058 [P] [US1] Implementar página server component em [frontend/app/(operador)/fechamento/page.tsx](../../frontend/app/(operador)/fechamento/page.tsx) com formulário (programa + competência) e exibição do resumo executivo
- [ ] T059 [P] [US1] Implementar componente `ResumoFechamento` em [frontend/components/pagamento/resumo-fechamento.tsx](../../frontend/components/pagamento/resumo-fechamento.tsx) — totais (FR-021)
- [ ] T060 [P] [US1] Adicionar Zod schemas em [frontend/lib/schemas/fechamento.ts](../../frontend/lib/schemas/fechamento.ts) espelhando contrato OpenAPI
- [ ] T061 [US1] Conectar página fechamento → API client → backend; mascarar CPF em logs do server action (FR-020)

**Checkpoint US1**: Fechamento executável end-to-end com idempotência, programa suspenso bloqueado, 13º + abono em dezembro, floor zero registrado. Equivalência ≥99% vs. Natural. **MVP demonstrável**.

---

## Phase 4: User Story 2 — Consultar prévia de cálculo individual (Priority: P1)

**Goal**: Operador/auditor seleciona beneficiário + competência + programa e visualiza detalhamento (base, fator, bruto, descontos vigentes, líquido, alertas) **sem registrar pagamento**.

**Independent Test**: Beneficiário com 1 desconto vigente R$ 40 + 1 expirado → prévia mostra só o vigente; líquido = bruto − 40. Beneficiário inativo → `BENEFICIARIO_INATIVO`. Resposta ≤ 2 s p95.

### Tests for User Story 2 ⚠

- [ ] T062 [P] [US2] Teste integração `PreviaCalculoIT` em [backend/src/test/java/br/gov/serpro/sifap/pagamento/integration/PreviaCalculoIT.java](../../backend/src/test/java/br/gov/serpro/sifap/pagamento/integration/PreviaCalculoIT.java) cobrindo FR-005 (`BENEFICIARIO_INATIVO`), FR-006 (`PROGRAMA_SUSPENSO`), FR-010/011 (vigência), FR-013 (alerta teto)
- [ ] T063 [P] [US2] Teste de contrato `PreviaApiContractTest` em [backend/src/test/java/br/gov/serpro/sifap/pagamento/api/PreviaApiContractTest.java](../../backend/src/test/java/br/gov/serpro/sifap/pagamento/api/PreviaApiContractTest.java) vs. [contracts/calculo-api.yaml](contracts/calculo-api.yaml)
- [ ] T064 [P] [US2] Teste de performance `PreviaPerformanceTest` em [backend/src/test/java/br/gov/serpro/sifap/pagamento/integration/PreviaPerformanceTest.java](../../backend/src/test/java/br/gov/serpro/sifap/pagamento/integration/PreviaPerformanceTest.java) com 100 acessos concorrentes — p95 ≤ 2 s (SC-006/FR-022)
- [ ] T065 [P] [US2] Teste E2E Playwright em [frontend/tests/e2e/previa.spec.ts](../../frontend/tests/e2e/previa.spec.ts) (busca por CPF, exibição mascarada, exibição detalhada)

### Implementation for User Story 2

- [ ] T066 [US2] Implementar `CalculoPreviaService` em [backend/src/main/java/br/gov/serpro/sifap/pagamento/domain/service/CalculoPreviaService.java](../../backend/src/main/java/br/gov/serpro/sifap/pagamento/domain/service/CalculoPreviaService.java) reusando `CalculoService` (T051) mas **sem persistir** (read-only); inclui validações FR-005 e FR-006
- [ ] T067 [US2] Implementar `CalculoPreviaController` em [backend/src/main/java/br/gov/serpro/sifap/pagamento/api/CalculoPreviaController.java](../../backend/src/main/java/br/gov/serpro/sifap/pagamento/api/CalculoPreviaController.java) com `POST /api/v1/calculos/previa`
- [ ] T068 [P] [US2] Implementar página em [frontend/app/(operador)/previa/[cpf]/page.tsx](../../frontend/app/(operador)/previa/[cpf]/page.tsx) (server component que faz fetch da prévia)
- [ ] T069 [P] [US2] Implementar componente `DetalheCalculo` em [frontend/components/pagamento/detalhe-calculo.tsx](../../frontend/components/pagamento/detalhe-calculo.tsx) (lista de descontos com origem, alertas, líquido)
- [ ] T070 [P] [US2] Adicionar Zod schema em [frontend/lib/schemas/previa.ts](../../frontend/lib/schemas/previa.ts)
- [ ] T071 [US2] Conectar página prévia ao API client com error boundary para `BENEFICIARIO_INATIVO`/`PROGRAMA_SUSPENSO` e máscara de CPF (FR-020)

**Checkpoint US2**: Prévia individual independente da US1 (não exige folha gerada). US1 + US2 cobrem a operação diária.

---

## Phase 5: User Story 3 — Auditar histórico de cálculo de um pagamento (Priority: P2)

**Goal**: Auditor seleciona pagamento e visualiza histórico imutável de eventos (cálculo, correções, estornos) com ator, timestamp, antes/depois e versão de regra.

**Independent Test**: Após US1 + 1 correção manual → histórico tem ≥ 2 eventos (`PAGAMENTO_CALCULADO`, `PAGAMENTO_CORRIGIDO`), cada um com snapshot completo. Pré-requisito de produção.

### Tests for User Story 3 ⚠

- [ ] T072 [P] [US3] Teste integração `AuditoriaPagamentoIT` em [backend/src/test/java/br/gov/serpro/sifap/pagamento/integration/AuditoriaPagamentoIT.java](../../backend/src/test/java/br/gov/serpro/sifap/pagamento/integration/AuditoriaPagamentoIT.java) cobrindo FR-019 (todo write → evento; PAGAMENTO_CALCULADO, PAGAMENTO_CORRIGIDO, PAGAMENTO_ESTORNADO, DESCONTO_NAO_ABSORVIDO)
- [ ] T073 [P] [US3] Teste outbox `OutboxPublisherIT` em [backend/src/test/java/br/gov/serpro/sifap/pagamento/integration/OutboxPublisherIT.java](../../backend/src/test/java/br/gov/serpro/sifap/pagamento/integration/OutboxPublisherIT.java) verificando publicação at-least-once
- [ ] T074 [P] [US3] Teste E2E Playwright em [frontend/tests/e2e/auditoria.spec.ts](../../frontend/tests/e2e/auditoria.spec.ts) (timeline renderizada)

### Implementation for User Story 3

- [ ] T075 [P] [US3] Implementar entidade de domínio `EventoAuditoria` em [backend/src/main/java/br/gov/serpro/sifap/pagamento/domain/model/EventoAuditoria.java](../../backend/src/main/java/br/gov/serpro/sifap/pagamento/domain/model/EventoAuditoria.java) (tipo, ator, timestamp, antes/depois JSON)
- [ ] T076 [P] [US3] Implementar `EventoAuditoriaJpaEntity` + `EventoAuditoriaRepository` em [backend/src/main/java/br/gov/serpro/sifap/pagamento/infra/jpa/EventoAuditoriaJpaEntity.java](../../backend/src/main/java/br/gov/serpro/sifap/pagamento/infra/jpa/EventoAuditoriaJpaEntity.java)
- [ ] T077 [US3] Implementar `AuditoriaPagamentoService` em [backend/src/main/java/br/gov/serpro/sifap/pagamento/domain/service/AuditoriaPagamentoService.java](../../backend/src/main/java/br/gov/serpro/sifap/pagamento/domain/service/AuditoriaPagamentoService.java) que registra evento em mesma transação do write principal (outbox pattern — depende de T075/076)
- [ ] T078 [US3] Integrar `AuditoriaPagamentoService` nos pontos de escrita: `FechamentoService` (T052), estorno (T057), correção manual — gerando `PAGAMENTO_CALCULADO`, `PAGAMENTO_ESTORNADO`, `PAGAMENTO_CORRIGIDO`
- [ ] T079 [US3] Implementar `AuditoriaController` em [backend/src/main/java/br/gov/serpro/sifap/pagamento/api/AuditoriaController.java](../../backend/src/main/java/br/gov/serpro/sifap/pagamento/api/AuditoriaController.java) com `GET /api/v1/pagamentos/{id}/auditoria`
- [ ] T080 [P] [US3] Implementar página em [frontend/app/(auditor)/auditoria/[pagamentoId]/page.tsx](../../frontend/app/(auditor)/auditoria/[pagamentoId]/page.tsx)
- [ ] T081 [P] [US3] Implementar componente `TimelineAuditoria` em [frontend/components/pagamento/timeline-auditoria.tsx](../../frontend/components/pagamento/timeline-auditoria.tsx)

**Checkpoint US3**: Auditoria completa, sistema pronto para promoção a `stage`.

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: Endurecimento, documentação e validação final.

- [ ] T082 [P] Atualizar [docs/runbook.md](../../docs/runbook.md) com procedimentos operacionais (disparo, estorno, retomada após falha)
- [ ] T083 [P] Atualizar [04-evolucao/agent-experience-report.md](../../04-evolucao/agent-experience-report.md) com lições da geração de código por agente
- [ ] T084 [P] Adicionar Terraform `plan-only` em [infra/terraform/main.tf](../../infra/terraform/main.tf), [postgres.tf](../../infra/terraform/postgres.tf), [keyvault.tf](../../infra/terraform/keyvault.tf) com tags `project`/`environment`/`owner` (Princípio §Technology Constraints)
- [ ] T085 [P] Executar `terraform fmt -check` + `terraform validate` (CI workflow [.github/workflows/iac.yml](../../.github/workflows/iac.yml))
- [ ] T086 [P] Hardening Spring Security — desabilitar endpoints actuator sensíveis em produção, configurar headers (`Strict-Transport-Security`, `Content-Security-Policy`)
- [ ] T087 [P] Adicionar scan de secrets em pre-commit + CI workflow [.github/workflows/secret-scan.yml](../../.github/workflows/secret-scan.yml) (Princípio IV)
- [ ] T088 [P] Adicionar lint de PII — regra customizada que detecta `log.*cpf` sem chamada ao mascaramento
- [ ] T089 Executar [specs/002-sifap-pagamento-mensal/quickstart.md](quickstart.md) end-to-end e registrar tempos vs. SC-001/SC-006
- [ ] T090 Rodar [01-arqueologia/business-rules-catalog.md](../../01-arqueologia/business-rules-catalog.md) BPT-01..13 + CBN-01..13 + CDC-01..13 contra a suíte de equivalência — confirmar ≥99% cobertura (SC-003)
- [ ] T091 Auditoria de mascaramento de PII por amostragem (SC-005) — script de grep nos logs de teste verificando ausência de CPF não-mascarado

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: sem dependências — pode começar imediatamente.
- **Foundational (Phase 2)**: depende de Setup. **BLOQUEIA todas as user stories.**
  - Dentro de Phase 2: ADRs (T013-T017) bloqueiam T046-T055; migrations (T018-T021) bloqueiam testes de integração; fixture (T029-T030) bloqueia T040.
- **User Story 1 (Phase 3)**: depende de Phase 2 completa. MVP.
- **User Story 2 (Phase 4)**: depende de Phase 2 + reusa `CalculoService` da US1 (T051). Pode rodar em paralelo com US1 após T051 estar pronto.
- **User Story 3 (Phase 5)**: depende de Phase 2; integra com US1/US2 mas testada independentemente.
- **Polish (Phase 6)**: depende de todas as US desejadas estarem completas.

### User Story Dependencies

- **US1 (P1)**: independente. Substitui BATCHPGT — MVP do workshop.
- **US2 (P1)**: lógica independente de US1; **compartilha `CalculoService` (T051)**. Em equipe, dev B pode começar T062-T071 enquanto dev A finaliza T053-T061.
- **US3 (P2)**: integra com escritas de US1; pode ser desenvolvida em paralelo com US1 (entidade + repo + service), mas T078 (wire-up) depende de T052/057.

### Within Each User Story

- Testes (T034-T042, T062-T065, T072-T074) MUST ser escritos **antes** das implementações correspondentes e MUST falhar inicialmente (Princípio V).
- Models/VOs antes de Services.
- Services antes de Controllers.
- Backend antes do Frontend dentro da mesma US (frontend depende de OpenAPI estável).

### Parallel Opportunities

- **Setup**: T002, T003, T004, T005, T006 em paralelo (arquivos distintos).
- **Foundational Phase 0/1**: T009, T010, T011, T012 em paralelo após T008.
- **ADRs**: T013-T017 em paralelo (5 arquivos distintos).
- **Cross-cutting infra**: T022-T027 em paralelo.
- **US1 tests**: T034-T042 em paralelo (9 testes em arquivos distintos).
- **US1 domain models/policies/strategies**: T043-T050 em paralelo (8 VOs/entidades/policies).
- **US1 frontend**: T058-T060 em paralelo.
- **US2 frontend**: T068-T070 em paralelo.
- **US3 entities + repos**: T075-T076 em paralelo.
- **Polish**: T082-T088 em paralelo.

### Parallel Team Strategy (workshop com 5 pessoas)

Após Foundational completa:
- **Dev A (backend domain)**: T043-T052 → entrega T051 para destravar US2
- **Dev B (backend infra)**: T053-T057 + T075-T079
- **Dev C (frontend)**: T058-T061 → depois T068-T071 → depois T080-T081
- **Dev D (testes equivalência + fixture)**: T029-T030, T040, T090
- **Dev E (IaC + observabilidade + polish)**: T084-T088

---

## Parallel Example: User Story 1 testes

```bash
# Launch all US1 tests together (after Foundational + domain skeleton):
Task: "Teste unitário CompetenciaTest em backend/.../CompetenciaTest.java"
Task: "Teste unitário CalculoBrutoTest em backend/.../CalculoBrutoTest.java"
Task: "Teste unitário AplicacaoDescontosTest em backend/.../AplicacaoDescontosTest.java"
Task: "Teste unitário EstrategiaContribuicaoSocialTest em backend/.../EstrategiaContribuicaoSocialTest.java"
Task: "Teste integração FechamentoFolhaIT em backend/.../FechamentoFolhaIT.java"
Task: "Teste contrato FolhaApiContractTest em backend/.../FolhaApiContractTest.java"
Task: "Teste equivalência EquivalenciaCalcBenefTest em backend/.../EquivalenciaCalcBenefTest.java"
Task: "Teste E2E fechamento.spec.ts em frontend/tests/e2e/"
Task: "Teste retomada FechamentoRetomadaIT em backend/.../FechamentoRetomadaIT.java"
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. **Phase 1: Setup** (T001-T007) — projeto inicializado.
2. **Phase 2: Foundational** (T008-T033) — schema, ADRs, segurança, fixture.
3. **Phase 3: User Story 1** (T034-T061) — fechamento mensal end-to-end.
4. **STOP & VALIDATE**: rodar Independent Test US1; conferir SC-001/002/003; demo do MVP.
5. Decisão: ir para `develop` ou direto para `stage` se confiança alta.

### Incremental Delivery

1. Setup + Foundational → infra pronta.
2. + US1 → MVP (substitui BATCHPGT). Demo + merge `develop`.
3. + US2 → operadores podem responder dúvidas online (substitui CALCBENF). Demo.
4. + US3 → auditoria completa, sistema pronto para `stage`.
5. + Polish → endurecimento + IaC validado, sistema pronto para `main` (após review pares).

### Parallel Team Strategy

Após T033 (Foundational checkpoint), 5 devs trabalham conforme matriz acima. Sincronização diária; passagens entre estágios conforme [00-TEAM-FLOW.md](../../00-TEAM-FLOW.md).

---

## Notes

- **Total de tarefas**: **91** (T001-T091).
- **Distribuição**:
  - Phase 1 (Setup): 7 tarefas
  - Phase 2 (Foundational): 26 tarefas (T008-T033)
  - Phase 3 (US1 — MVP): 28 tarefas (T034-T061) — 9 testes + 19 implementação
  - Phase 4 (US2): 10 tarefas (T062-T071) — 4 testes + 6 implementação
  - Phase 5 (US3): 10 tarefas (T072-T081) — 3 testes + 7 implementação
  - Phase 6 (Polish): 10 tarefas (T082-T091)
- **Paralelizáveis ([P])**: 64 de 91 (~70%).
- **Mapeamento Story → critério independente**:
  - **US1**: Independent Test no [spec.md US1](spec.md#user-story-1--gerar-folha-mensal-de-um-programa-social-priority-p1) — 90 pagamentos, idempotência, 13º/abono em dezembro, programa suspenso bloqueia.
  - **US2**: Independent Test no [spec.md US2](spec.md#user-story-2--consultar-prévia-de-cálculo-individual-priority-p1) — vigência, teto, inativo.
  - **US3**: Independent Test no [spec.md US3](spec.md#user-story-3--auditar-histórico-de-cálculo-de-um-pagamento-priority-p2) — eventos com snapshot completo.
- **MVP scope sugerido**: **Phase 1 + Phase 2 + Phase 3** (T001-T061). Pula US2/US3 para a 2ª iteração se workshop estiver apertado.
- **Commit estratégia**: 1 commit por checkpoint de fase + 1 commit por implementação de FR (mensagem cita `FR-NNN` e `source_legacy`).
- **Format validation**: ✅ todas as 91 tarefas seguem `- [ ] T### [P?] [Story?] Description com caminho`. Setup/Foundational/Polish sem label de story; User Story phases sempre com label.
- **Evitar**: tarefas vagas, conflito em mesmo arquivo entre tarefas marcadas [P], dependências cross-story que quebrem independência testável.
