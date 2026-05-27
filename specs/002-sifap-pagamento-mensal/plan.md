# Implementation Plan: Pagamento Mensal de Benefícios Sociais

**Branch**: `spec/001-sifap-pagamento-mensal` | **Date**: 2026-05-27 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification em [specs/002-sifap-pagamento-mensal/spec.md](spec.md)

> Nota: a divergência entre o nome da branch (`spec/001-*`) e o diretório (`specs/002-*`) é conhecida e não bloqueia. Resolvida na ordem de merge `spec/*` → `develop` (ver Constituição §Development Workflow).

## Summary

Substituir o miolo do legado SIFAP (`BATCHPGT.NSN` + `CALCBENF.NSN` + `CALCDSCT.NSN`, 29 anos em produção Natural/Adabas) por um **bounded context "Cálculo & Pagamento"** dentro de um Modular Monolith Java 21 + Spring Boot 3.3, com frontend Next.js 15 (App Router) para a prévia individual e o disparo de fechamento. A migração segue **Strangler Fig**: leitura espelhada das tabelas legadas de cadastro (`BENEFICIARIO`, `PROGRAMA-SOCIAL`) em PostgreSQL 16; escrita exclusiva em `PAGAMENTO`, `AUDITORIA` e `SNAPSHOT_REGRA` deste contexto. Idempotência por `(cpf, programa, competencia)`, descontos progressivos com estratégia plugável (Triângulo do Desconto), floor em zero para líquido negativo e mascaramento de PII em todas as fronteiras.

Abordagem técnica: cálculo orquestrado por serviço de domínio puro (sem side effects), persistência via JPA com `@Version` para concorrência, batch retomável usando Spring Batch com checkpoint por chunk, eventos de auditoria emitidos por outbox transacional, e testes de equivalência regra-a-regra rodando o Natural espelhado em homologação via fixture comparativa.

## Technical Context

**Language/Version**: Java 21 (LTS, virtual threads habilitadas para o I/O do batch); TypeScript 5 strict (frontend)

**Primary Dependencies**:
- Backend: Spring Boot 3.3 (`spring-boot-starter-web`, `-data-jpa`, `-batch`, `-security`, `-validation`, `-actuator`), Hibernate 6, Flyway 10, MapStruct 1.5, springdoc-openapi 2.x, Testcontainers 1.20
- Frontend: Next.js 15 App Router, React 19, Tailwind CSS 3.4, shadcn/ui, Zod (validação de borda), React Hook Form

**Storage**: PostgreSQL 16 — schema único `sifap_pagamento` para este BC. Views/tabelas espelhadas read-only do legado em schema separado `legado_ro` (alimentado por replicação fora do escopo desta feature, ver A2).

**Testing**:
- Backend: JUnit 5 + AssertJ + Testcontainers (PostgreSQL); WireMock para fontes externas; **suíte de equivalência** comparando saída moderna vs. Natural espelhado (fixture CSV exportada do legado, ver SC-003)
- Frontend: Vitest + React Testing Library + Playwright (smoke da prévia individual e do fechamento)

**Target Platform**: Linux server (container Docker), runtime JVM 21 (HotSpot). Frontend em Node 20 LTS server runtime (App Router SSR + RSC). Workshop executa local via Docker Compose; produção fica fora de escopo (Terraform `plan` apenas, conforme constituição).

**Project Type**: **Web application** (backend Java + frontend Next.js) — Opção 2 do template estrutural.

**Performance Goals**:
- Fechamento de 100 000 beneficiários em ≤ 30 min (SC-001)
- Prévia individual p95 ≤ 2 s, pior caso ≤ 5 s (SC-006, FR-022)
- Throughput de cálculo individual ≥ 60 beneficiários/s por instância em homologação

**Constraints**:
- Idempotência forte por `(cpf, programa, competencia)` — constraint `UNIQUE` + verificação prévia (FR-016)
- Diferença máxima R$ 0,01 vs. Natural para 99% dos casos (SC-003) — `BigDecimal` com `RoundingMode.HALF_EVEN`, escala 2
- PII mascarada em log/erro (FR-020) — logger filter custom; sem CPF em string concatenada
- CORS allowlist explícita; sem `*` em produção
- Acesso a dados exclusivamente via JPA/JPQL — concatenação SQL proibida (Constituição §IV)

**Scale/Scope**: A1 assume ≤ 500 000 beneficiários ativos por programa na competência inicial. Workshop demonstra com fixture sintética de 100 beneficiários (10 inativos + 90 ativos). 23 FRs, 7 entidades-chave, 3 user stories.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

Avaliação vs. [.specify/memory/constitution.md](../../.specify/memory/constitution.md) v1.0.0:

| Princípio | Status | Evidência |
|---|---|---|
| **I. Spec-Driven + Legacy Traceability** | ✅ PASS | Todas as 23 FRs em [spec.md](spec.md) carregam `source_legacy:` apontando para `.NSN` específico (com âncoras `#LNN` quando aplicável) ou `[GREENFIELD]` com justificativa. CI `legacy-traceability` deve passar. |
| **II. Strangler Fig** | ✅ PASS | A2 da spec confirma estratégia. Leitura de `legado_ro.*` (espelhado) + escrita só em `sifap_pagamento.*`. Equivalência regra-a-regra exigida pelo SC-003 (≥99%, ≤R$ 0,01). |
| **III. Modular Monolith + Bounded Contexts** | ✅ PASS | Único BC `pagamento` neste plan. Sem microsserviços, sem event bus distribuído, sem schema compartilhado entre BCs (apenas leitura do espelho legado). Portas explícitas via REST `/api/v1/pagamentos` e `/api/v1/calculos`. |
| **IV. Security & Privacy at Boundaries** | ✅ PASS | FR-020 mascaramento de PII; Spring Security + OAuth2 Resource Server para autenticação (A3); validação Bean Validation + Zod nas bordas; JPA/JPQL exclusivo; CORS allowlist por ambiente; secrets via env vars no docker-compose dev e Key Vault no Terraform `plan`. |
| **V. Test-First & Equivalence** | ✅ PASS | Suíte de equivalência é gate de merge para qualquer FR com `source_legacy` apontando `.NSN`. Cada teste cita `FR-NNN` em comentário. Mistérios MYS-013/017/018/019/021/023 já mapeados em Clarifications ou diferidos para ADR explícita (não fechamento implícito). |

**Resultado**: 5/5 princípios PASS — Phase 0 liberada. Sem entradas em Complexity Tracking.

**ADRs pendentes** (não bloqueiam Phase 0, mas DEVEM existir antes de `/speckit.implement`):
- ADR-001: Estratégia oficial de contribuição social (FR-015, Q1 da clarify) — diferida ao PO/jurídico, decisão por A/B test em homologação.
- ADR-002: Política de `desconto_nao_absorvido` (FR-023, Q5) — acúmulo, prescrição ou absorção em competência futura.
- ADR-003: Mapeamento JPA do PE group `BENEFICIARIO.DESCONTOS` (dependência listada na spec).
- ADR-004: Chave de idempotência — constraint composta `(cpf, programa, ano, mes)` + estratégia de "liberação" via estorno (FR-016/FR-017).
- ADR-005: Snapshot de versão de regra — formato JSONB vs. tabela normalizada (FR-003).

## Project Structure

### Documentation (this feature)

```text
specs/002-sifap-pagamento-mensal/
├── plan.md              # Este arquivo
├── spec.md              # Já existe (clarify Q1-Q5 integrada)
├── research.md          # Phase 0 — pesquisas resolvendo "NEEDS RESEARCH"
├── data-model.md        # Phase 1 — entidades, agregados, invariantes
├── quickstart.md        # Phase 1 — passo-a-passo de validação manual
├── contracts/           # Phase 1 — OpenAPI dos endpoints REST
│   ├── pagamento-api.yaml
│   └── calculo-api.yaml
├── checklists/
│   └── requirements.md  # Já existe (0 markers abertos)
└── tasks.md             # Phase 2 — gerado por /speckit.tasks
```

### Source Code (repository root)

```text
backend/
├── src/main/java/br/gov/serpro/sifap/
│   ├── SifapApplication.java
│   ├── pagamento/                         # Bounded Context Cálculo & Pagamento
│   │   ├── api/                           # Controllers REST (porta de entrada)
│   │   │   ├── FechamentoFolhaController.java
│   │   │   ├── CalculoPreviaController.java
│   │   │   └── AuditoriaController.java
│   │   ├── domain/                        # Domínio puro — sem Spring, sem JPA
│   │   │   ├── model/                     # Beneficiario (read model), Pagamento, Desconto, Snapshot, EventoAuditoria
│   │   │   ├── service/                   # CalculoService, FechamentoService
│   │   │   ├── strategy/                  # ContribuicaoSocialStrategy (FR-015 plugável)
│   │   │   └── policy/                    # TetoDescontoPolicy, FloorZeroPolicy (FR-013, FR-023)
│   │   ├── infra/
│   │   │   ├── jpa/                       # @Entity, @Repository — sem regra de negócio
│   │   │   ├── batch/                     # Spring Batch Job + Step + Reader/Processor/Writer
│   │   │   ├── outbox/                    # Auditoria assíncrona via outbox (FR-019)
│   │   │   └── security/                  # PiiMaskingFilter, AuthzAspect
│   │   ├── config/                        # PagamentoModuleConfig, FeatureFlags
│   │   └── PagamentoModule.java           # API público do BC (ports)
│   └── legado/                            # Read-only views do espelho legado
│       └── jpa/                           # BeneficiarioRoEntity, ProgramaSocialRoEntity
├── src/main/resources/
│   ├── application.yml
│   ├── application-dev.yml
│   └── db/migration/                      # Flyway
│       ├── V001__schema_pagamento.sql
│       ├── V002__constraint_idempotencia.sql
│       └── V003__outbox_auditoria.sql
├── src/test/java/br/gov/serpro/sifap/pagamento/
│   ├── domain/                            # Testes unitários puros (JUnit 5)
│   ├── api/                               # Testes de contrato (MockMvc + OpenAPI)
│   ├── integration/                       # Testcontainers (PostgreSQL real)
│   └── equivalencia/                      # Comparação vs. fixture do Natural (SC-003)
│       ├── FixtureLegadoLoader.java
│       └── EquivalenciaCalcBenefTest.java
└── pom.xml

frontend/
├── app/
│   ├── (operador)/
│   │   ├── fechamento/
│   │   │   └── page.tsx                   # Server Component — dispara fechamento (US1)
│   │   └── previa/
│   │       └── [cpf]/page.tsx             # US2 — prévia individual
│   ├── (auditor)/
│   │   └── auditoria/
│   │       └── [pagamentoId]/page.tsx     # US3 — histórico
│   ├── api/                               # Server Actions (não BFF — apenas proxy + Zod)
│   └── layout.tsx
├── components/
│   ├── ui/                                # shadcn/ui (Button, Table, Dialog…)
│   ├── pagamento/
│   │   ├── resumo-fechamento.tsx
│   │   ├── detalhe-calculo.tsx
│   │   └── timeline-auditoria.tsx
│   └── pii/
│       └── cpf-masked.tsx                 # FR-020 no client
├── lib/
│   ├── api-client.ts                      # fetch tipado contra OpenAPI
│   └── schemas/                           # Zod schemas espelhando OpenAPI
├── tests/
│   ├── components/                        # Vitest + RTL
│   └── e2e/                               # Playwright smoke
├── package.json
└── tsconfig.json

infra/
├── compose/
│   └── docker-compose.yml                 # PostgreSQL 16 + backend + frontend (workshop local)
└── terraform/                             # plan-only no workshop
    ├── main.tf
    ├── postgres.tf
    └── keyvault.tf
```

**Structure Decision**: **Web application (Opção 2)**. Justificativa: o spec descreve duas user stories operadas por humanos via UI (US1 fechamento, US2 prévia) e uma auditoria também via UI (US3); o cálculo é serviço de backend exposto via REST. Single-project não comporta o frontend Next.js sem misturar toolchains; mobile não é requerido. A estrutura backend segue **package-by-feature** dentro de `br.gov.serpro.sifap.pagamento.*` conforme [modular-monolith.instructions.md](../../.github/instructions/modular-monolith.instructions.md) (Constituição §III): `domain/` puro, `api/` e `infra/` como adapters, sem dependência reversa. Leitura do espelho legado isolada em `legado/` para que o BC `pagamento` dependa apenas de portas, facilitando o eventual desligamento do legado (final do Strangler Fig).

## Phase 0 — Research (próximo passo)

Itens a investigar e documentar em `research.md`:

1. **Spring Batch chunk-resumability** — confirmar mecanismo de checkpoint que satisfaz FR-018 (retomada sem reprocessamento) com idempotência forte. Alternativa: chunks idempotentes + `UPSERT … ON CONFLICT DO NOTHING` no writer.
2. **Outbox pattern transacional** — escolher entre Debezium-free outbox manual (tabela `outbox_auditoria` + scheduler) vs. Spring Modulith Events. Critério: simplicidade no workshop + FR-019.
3. **Fixture de equivalência** — formato de export do Natural (CSV vs. JSON), schema mínimo `(cpf, competencia, bruto, descontos[], liquido, deduzido_nao_absorvido)`. Documentar como será produzida no workshop (script `11-scripts/` ou snapshot anonimizado).
4. **Estratégia plugável de contribuição social** — interface Java + qualifier `@ConditionalOnProperty` para alternar implementações sem deploy (FR-015).
5. **PiiMaskingFilter** — biblioteca (Logback `MessageConverter` custom vs. SLF4J MDC) e padrão de regex para CPF (`\d{3}\.?\d{3}\.?\d{3}-?\d{2}`).
6. **BigDecimal precision policy** — escala/rounding consistentes entre Java e PostgreSQL (`numeric(15,2)`) — confirmar não-divergência em multiplicação por fator de faixa.

## Phase 1 — Design (após Phase 0)

Entregáveis em `data-model.md`, `contracts/*.yaml`, `quickstart.md`:

- **data-model.md**: agregado `Pagamento` (raiz), value objects `Competencia`, `ValorMonetario`, `Cpf`; invariantes (`liquido ≥ 0`, unicidade da tupla, snapshot imutável após persistência); diagrama Mermaid das entidades.
- **contracts/pagamento-api.yaml** (OpenAPI 3.1): `POST /api/v1/folhas/{programa}/{ano}-{mes}/fechamento`, `POST /api/v1/folhas/{programa}/{ano}-{mes}/estorno`, `GET /api/v1/pagamentos/{id}`, `GET /api/v1/pagamentos/{id}/auditoria`.
- **contracts/calculo-api.yaml**: `POST /api/v1/calculos/previa` (body: `{cpf, programa, competencia}`).
- **quickstart.md**: passo-a-passo manual com `docker compose up`, seed da fixture, disparo de US1 via curl, conferência do resumo.

**Re-check Constitution após Phase 1**: validar que nenhum endpoint vaza PII no path; validar que nenhuma entidade JPA é exposta diretamente em DTO de resposta.

## Complexity Tracking

> Sem violações de Constitution Check. Seção mantida vazia conforme orientação.

| Violation | Why Needed | Simpler Alternative Rejected Because |
|-----------|------------|-------------------------------------|
| _(nenhuma)_ | — | — |
