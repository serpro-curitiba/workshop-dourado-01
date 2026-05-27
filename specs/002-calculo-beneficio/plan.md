# Implementation Plan: Cálculo de Benefício SIFAP

**Branch**: `spec/002-calculo-beneficio` | **Date**: 2026-05-27 | **Spec**: [spec.md](spec.md)
**Stage**: 2 · Passo 5 (`/speckit.plan`) | **Author**: `@architect`

**Input**: Feature specification from [`specs/002-calculo-beneficio/spec.md`](spec.md)

## Summary

Substituir incrementalmente o cálculo mensal de benefício hoje rodado por `BATCHPGT.NSN` (legado Natural/Adabas) por um serviço Java equivalente, com **paridade comportamental ≥99,9%** durante 3 ciclos de shadow-run, **correção controlada do bug de idade** (`Period.between` em vez de `ANO − ANO-NASC`), **externalização das faixas de renda** para tabela versionada, e novo caso de uso de **recálculo retroativo** (REQ-CALC-019). Arquitetura: Modular Monolith Spring Boot 3.3 com BC `Calculo` stateless consumindo `Beneficiarios`/`Programas` via portas in-process e publicando `BeneficioCalculadoEvent` para `Pagamentos`.

## Technical Context

**Language/Version**: Java 21 (preview features off) · TypeScript 5.5 strict (frontend admin, fora do escopo da feature 002)

**Primary Dependencies**: Spring Boot 3.3, Spring Data JPA, Hibernate 6.5, Flyway 10, Jackson 2.17, MapStruct 1.6, springdoc-openapi 2.6

**Storage**: PostgreSQL 16 (schema `calculo` + leitura `beneficiarios`, `programas`; escrita evento → `auditoria`). Sem cache distribuído nesta fase.

**Testing**: JUnit 5, AssertJ, Testcontainers (Postgres 16), WireMock (stubs de portas), `golden-master` para paridade legado (CSV exportado do `BATCHPGT` real)

**Target Platform**: Container Linux (Azure App Service / AKS) — JVM 21 com `-XX:+UseZGC`

**Project Type**: Web service (REST API) — backend único; frontend admin existe mas não é entregue nesta feature

**Performance Goals**: Cálculo unitário p95 < 50 ms; lote mensal de 100k beneficiários < 8 min em pod 4 vCPU/8GB (SC-006)

**Constraints**: Paridade ≥99,9% com BATCHPGT excluindo `DIVERGENCIA_ESPERADA_IDADE` (SC-001); divergência inesperada < 0,1% bloqueia merge (SC-004); recálculo retroativo < 30 s/beneficiário (SC-008); zero leitura de Adabas em runtime de produção (apenas job noturno de comparação)

**Scale/Scope**: ~120k beneficiários ativos · ~5 programas sociais · ~12 faixas de renda vigentes · 1 lote/mês + recálculos sob demanda

## Constitution Check

*GATE: Deve passar antes da Phase 0. Re-checagem após Phase 1.*

| Princípio | Status | Evidência |
|---|:---:|---|
| **I — Legacy Traceability NON-NEGOTIABLE** | PASS | Toda REQ-CALC-001..019 carrega `source_legacy:` (ver [spec.md](spec.md)). GREENFIELD justificado para REQ-CALC-003 (correção de bug de idade) com ADR planejado. |
| **II — Modular Monolith First** | PASS | Comunicação inter-context 100% in-process (ver [bounded-contexts.md](../../02-spec-moderna/bounded-contexts.md)). Nenhum broker novo. |
| **III — Test-First with Legacy Parity NON-NEGOTIABLE** | PASS | Golden-master de 1.000 cálculos extraídos de `PAGAMENTO-V` produção. Pipeline `legacy-parity` bloqueia merge se divergência > 0,1%. |
| **IV — Security & Data Protection NON-NEGOTIABLE** | PASS | CPF mascarado em logs (`***.***.***-##`); valores de benefício nunca em log nível INFO; eventos de auditoria com payload mascarado. |
| **V — Strangler Fig Migration** | PASS | Flag `legacy.shadow-run.enabled` controla coexistência; BATCHPGT.NSN permanece em produção até 3 ciclos verdes. |

**Resultado: PASS** — nenhuma violação. Tabela `Complexity Tracking` ao final fica vazia.

## Project Structure

### Documentation (this feature)

```text
specs/002-calculo-beneficio/
├── spec.md                              # /speckit.specify + /speckit.clarify (concluído)
├── plan.md                              # ESTE arquivo (/speckit.plan)
├── research.md                          # Phase 0 — decisões técnicas justificadas
├── data-model.md                        # Phase 1 — entidades JPA + ERD
├── quickstart.md                        # Phase 1 — bootstrap dev local
├── contracts/
│   └── calculo-api.openapi.yaml         # Phase 1 — contrato REST v1
└── tasks.md                             # Phase 2 — gerado por /speckit.tasks (próximo passo)
```

### Source Code (repository root)

```text
backend/
├── pom.xml                              # Maven multi-module (parent)
├── shared-kernel/                       # contratos cross-BC (Port interfaces, eventos, DTOs)
│   └── src/main/java/br/gov/sifap/shared/
│       ├── auditoria/AuditoriaPort.java
│       ├── beneficiarios/BeneficiarioPort.java
│       ├── beneficiarios/FaixaRendaPort.java
│       ├── programas/ProgramaPort.java
│       └── eventos/BeneficioCalculadoEvent.java
├── modulo-calculo/                      # BC Calculo (foco desta feature)
│   ├── src/main/java/br/gov/sifap/calculo/
│   │   ├── api/                         # REST controllers
│   │   ├── application/                 # services (CalculoService, RecalculoService)
│   │   ├── domain/                      # value objects (Idade, FatorIdade, FatorFamilia, FaixaRendaAplicada)
│   │   ├── infrastructure/
│   │   │   ├── parity/                  # shadow-run comparator + golden-master loader
│   │   │   └── legacy/                  # LegacyBatchAdapter (Java re-impl — ADR-CALC-003)
│   │   └── config/                      # @Configuration, feature flags
│   └── src/test/java/br/gov/sifap/calculo/
│       ├── unit/
│       ├── integration/                 # @SpringBootTest com Testcontainers
│       └── parity/                      # golden-master vs BATCHPGT real
├── modulo-beneficiarios/                # já existe (esqueleto); expõe BeneficiarioPort + FaixaRendaPort
├── modulo-programas/                    # já existe (esqueleto); expõe ProgramaPort
├── modulo-pagamentos/                   # consome BeneficioCalculadoEvent (fora do escopo desta feature)
├── modulo-auditoria/                    # implementa AuditoriaPort (append-only)
└── db/migration/                        # Flyway
    ├── V1__baseline.sql
    ├── V2__migrate_tipo_a.sql           # migração TIPO='A' → aplicaAbonoNatalino=true (ADR-CALC-005)
    └── V3__faixa_renda.sql              # cria tabela faixa_renda externalizada (REQ-CALC-007)
```

**Structure Decision**: Maven multi-module monolítico. Cada `modulo-*` é um JAR independente compilado, com dependência *somente* sobre `shared-kernel`. O JAR final (`app/`) agrega todos. Esta estrutura aplica fisicamente a regra do Princípio II — um módulo não consegue importar classe de outro sem passar pelas portas declaradas em `shared-kernel`.

## Phase 0 — Research

Ver [research.md](research.md). Resolveu as 3 perguntas em aberto da spec:

1. **Shadow-run** → Java re-implementação (não JCA bridge) — vira **ADR-CALC-003**.
2. **Lock retroativo** → PostgreSQL `SELECT FOR UPDATE` em transação `REPEATABLE READ` — vira **ADR-CALC-004**.
3. **Migração `TIPO='A'`** → migração em bloco via Flyway `V2`, com PO sign-off na Passagem #2 — vira **ADR-CALC-005**.

## Phase 1 — Design

- **Modelo de dados:** ver [data-model.md](data-model.md). 5 entidades JPA principais; nenhuma owned pelo BC `Calculo`.
- **Contratos REST:** ver [contracts/calculo-api.openapi.yaml](contracts/calculo-api.openapi.yaml). 3 endpoints: `POST /api/v1/calculos`, `POST /api/v1/calculos/recalculos`, `GET /api/v1/calculos/{id}`.
- **Quickstart:** ver [quickstart.md](quickstart.md). Sobe Postgres via Docker Compose, roda `mvn spring-boot:run -pl app`, invoca `POST /calculos` com payload de exemplo.

## Phase 2 — Tasks (não gerado aqui)

Gerado pelo `/speckit.tasks` no Passo 8. Pré-requisito: este `plan.md` + `data-model.md` + `contracts/` consistentes.

## Complexity Tracking

*Vazio — nenhuma violação constitucional a justificar.*

---

— `@architect` · 2026-05-27
