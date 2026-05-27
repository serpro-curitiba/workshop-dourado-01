# Tasks — Cálculo de Benefício SIFAP

**Branch**: `spec/002-calculo-beneficio` | **Date**: 2026-05-27 | **Spec**: [spec.md](spec.md)
**Stage**: 2 · Passo 8 (`/speckit.tasks`) | **Author**: `@architect`

> Backlog implementável para o Estágio 3 (`@builder`).
> Agrupado por User Story (US1..US4 — ver [spec.md](spec.md)).
> Cada tarefa carrega: `[P]` (paralelizável dentro da US) · REQ-CALC rastreado · estimativa relativa (S=≤2h · M=meio dia · L=dia) · dependências (`deps`).
> Total: **42 tarefas**.

## Convenções

- **ID**: `T-NNN` sequencial.
- **`[P]`**: pode rodar em paralelo com outras `[P]` da mesma fase (sem dependência mútua).
- **REQ**: identificador da spec que esta tarefa satisfaz.
- **Path**: caminho onde o arquivo nasce (relativo ao repo).
- **Test gate**: critério objetivo de "pronto" — escrito ANTES do código (Princípio III).

---

## Fase 0 — Setup do esqueleto (deps: nenhuma)

| ID | [P] | Tarefa | REQ | Est. | Path | Test gate |
|---|:---:|---|---|---|---|---|
| T-001 |  | Criar `backend/pom.xml` parent agregando `shared-kernel`, `modulo-beneficiarios`, `modulo-programas`, `modulo-calculo`, `modulo-pagamentos`, `modulo-auditoria`, `app` | Constitution §II | M | `backend/pom.xml` | `mvn -N validate` passa |
| T-002 | [P] | Esqueleto `modulo-calculo/pom.xml` declarando dep apenas em `shared-kernel` | Constitution §II | S | `backend/modulo-calculo/pom.xml` | `mvn -pl modulo-calculo compile` |
| T-003 | [P] | Esqueleto `shared-kernel/pom.xml` (sem deps de aplicação) | Constitution §II | S | `backend/shared-kernel/pom.xml` | `mvn -pl shared-kernel compile` |
| T-004 | [P] | Setup `docker-compose.yml` na raiz com Postgres 16 (porta 5432, DB `sifap`) | quickstart §2 | S | `docker-compose.yml` | `docker compose up -d postgres` healthcheck OK |
| T-005 |  | ArchUnit `ModuleBoundaryTest` enforçando isolamento de módulos | bounded-contexts.md §6 | M | `backend/app/src/test/java/.../ModuleBoundaryTest.java` | Test passa; violação proposital reprova |
| T-006 | [P] | Configurar Flyway no `modulo-calculo` apontando para `backend/db/migration` | data-model.md §4 | S | `application.yml` (dev) | `mvn flyway:info` lista 0 |

## Fase 1 — Shared kernel (deps: T-001..T-003)

| ID | [P] | Tarefa | REQ | Est. | Path | Test gate |
|---|:---:|---|---|---|---|---|
| T-007 | [P] | Interface `BeneficiarioPort` + DTO `BeneficiarioCalculoView` | REQ-CALC-004 | S | `shared-kernel/.../beneficiarios/BeneficiarioPort.java` | Compila; teste fake `InMemoryBeneficiarioPort` |
| T-008 | [P] | Interface `ProgramaPort` + DTO `ProgramaCalculoView` (com `aplicaAbonoNatalino`) | REQ-CALC-002, 010 | S | `shared-kernel/.../programas/ProgramaPort.java` | idem |
| T-009 | [P] | Interface `FaixaRendaPort` + DTO `FaixaRenda` | REQ-CALC-007 | S | `shared-kernel/.../beneficiarios/FaixaRendaPort.java` | idem |
| T-010 | [P] | Interface `AuditoriaPort` + enum `TipoEvento` (10 valores) + record `EventoAuditoria` | REQ-CALC-014..017 | S | `shared-kernel/.../auditoria/` | idem |
| T-011 | [P] | Record `BeneficioCalculadoEvent` + `DivergenciaShadowRunEvent` | bounded-contexts.md §4 | S | `shared-kernel/.../eventos/` | Spring `ApplicationEventPublisher` recebe |

## Fase 2 — Migrações DB (deps: T-006)

| ID | [P] | Tarefa | REQ | Est. | Path | Test gate |
|---|:---:|---|---|---|---|---|
| T-012 |  | `V1__baseline.sql` — schemas + tabelas core + `pg_partman` | data-model.md §4 | M | `backend/db/migration/V1__baseline.sql` | Testcontainers Postgres aplica sem erro |
| T-013 |  | `V2__migrate_tipo_a.sql` (ADR-CALC-005) idempotente | REQ-CALC-010 | S | `backend/db/migration/V2__migrate_tipo_a.sql` | Aplicação 2× sem erro; teste valida `aplica_abono_natalino` |
| T-014 |  | `V3__faixa_renda.sql` + seed reproduzindo BATCHPGT L97-L98 | REQ-CALC-007 | M | `backend/db/migration/V3__faixa_renda.sql` | 3 linhas seed presentes pós-migrate |

---

## US1 — Cálculo mensal padrão (P1) — deps: Fase 1+2

| ID | [P] | Tarefa | REQ | Est. | Path | Test gate |
|---|:---:|---|---|---|---|---|
| T-015 | [P] | Value Object `Idade` com `Period.between` | REQ-CALC-003 | S | `modulo-calculo/domain/Idade.java` | `IdadeTest` cobre fronteira de aniversário (cf. ADR-CALC-002) |
| T-016 | [P] | Value Object `FatorIdade` (switch Java 21 reproduzindo BATCHPGT L264-L274) | REQ-CALC-006 | S | `modulo-calculo/domain/FatorIdade.java` | 4 testes parametrizados nos degraus 0/60/65/70 |
| T-017 | [P] | Value Object `FatorFamilia` (BATCHPGT L249-L256) | REQ-CALC-006 | S | `modulo-calculo/domain/FatorFamilia.java` | Testes para 0, 1, 2, 3+ dependentes |
| T-018 | [P] | `FaixaRendaAplicada` com binary search por `valorTeto` | REQ-CALC-007 | S | `modulo-calculo/domain/FaixaRendaAplicada.java` | Teste de cobertura e não-sobreposição |
| T-019 |  | `CalculoService.calcularMensal()` orquestrando VOs + ports | REQ-CALC-001, 002 | M | `modulo-calculo/application/CalculoService.java` | Teste integração com ports stubadas |
| T-020 |  | Validação 422 (dataNascimento futura, vlrBase ≤ 0) | REQ-CALC-018 | S | `modulo-calculo/api/CalculoExceptionHandler.java` | Teste WebMvc retorna 422 RFC 7807 |
| T-021 |  | Controller `POST /api/v1/calculos` conforme OpenAPI | REQ-CALC-001 | M | `modulo-calculo/api/CalculoController.java` | Contract test contra `calculo-api.openapi.yaml` |
| T-022 |  | Controller `GET /api/v1/calculos/{id}` | REQ-CALC-013 | S | idem | idem |
| T-023 | [P] | Publicar `BeneficioCalculadoEvent` ao final do cálculo | bounded-contexts.md §4 | S | `CalculoService` | Teste captura via `ApplicationEvents` |
| T-024 | [P] | Publicar `AuditoriaPort.publicar` em sucesso/falha (REQ-CALC-014) | REQ-CALC-014, 016, 017 | M | `CalculoService` | Verificação de 5 tipos de evento em testes |
| T-025 |  | **Golden-master loader** lendo CSV de Blob/local | quickstart §3 | M | `modulo-calculo/infrastructure/parity/GoldenMasterLoader.java` | 1.000 registros carregam < 5s |

## US2 — Dezembro com 13º + abono natalino (P1) — deps: US1

| ID | [P] | Tarefa | REQ | Est. | Path | Test gate |
|---|:---:|---|---|---|---|---|
| T-026 |  | Branch de cálculo: `competencia.getMonth() == DECEMBER && programa.aplicaAbonoNatalino()` | REQ-CALC-010, 011 | M | `CalculoService` | Teste paramétrico Jan..Dez × abono true/false (24 casos) |
| T-027 | [P] | Preenchimento `Pagamento.vlrAbono` somente quando aplicável | REQ-CALC-011 | S | `CalculoService` | Assert `vlrAbono == null` fora de dezembro |
| T-028 | [P] | Evento `BENEFICIO_CALCULADO` com discriminador `inclui_abono=true/false` no payload | REQ-CALC-014 | S | `CalculoService` | Inspeção do JSON do evento |

## US3 — Shadow-run vs BATCHPGT (P2) — deps: US1

| ID | [P] | Tarefa | REQ | Est. | Path | Test gate |
|---|:---:|---|---|---|---|---|
| T-029 |  | `LegacyBatchAdapter` re-impl Java de BATCHPGT (ADR-CALC-003) | REQ-CALC-008 | L | `modulo-calculo/infrastructure/legacy/LegacyBatchAdapter.java` | Golden-master de 1.000 cálculos: ≥99,9% paridade |
| T-030 | [P] | `ShadowRunComparator` classifica `DIVERGENCIA_ESPERADA_IDADE` vs `INESPERADA` | REQ-CALC-008, 015 | M | `modulo-calculo/infrastructure/parity/ShadowRunComparator.java` | Teste com deltas conhecidos por idade |
| T-031 |  | `ShadowRunJob` (`@Scheduled` cron diário) usando `RecalculoJob` infra | SC-001, SC-004 | M | `modulo-calculo/infrastructure/parity/ShadowRunJob.java` | Job rola com Testcontainers + golden-master |
| T-032 | [P] | Feature flag `legacy.shadow-run.enabled` (default true) | Strangler T1 | S | `application.yml` + `@ConditionalOnProperty` | Flag false = adapter não carrega |
| T-033 | [P] | Pipeline CI `legacy-parity` bloqueia merge se divergência inesperada > 0,1% | SC-004 | M | `.github/workflows/legacy-parity.yml` | PR com regressão fabricada reprova |

## US4 — Recálculo retroativo (P2) — deps: US1+US3 (lock requer infra estável)

| ID | [P] | Tarefa | REQ | Est. | Path | Test gate |
|---|:---:|---|---|---|---|---|
| T-034 |  | Adicionar `@Version` e enum `Origem`/`StatusPagamento` em `Pagamento` | data-model.md §2.4 | S | `modulo-pagamentos/domain/Pagamento.java` | Teste de unique constraint |
| T-035 |  | Repo method `findByBeneficiarioAndCompetenciaBetweenForUpdate` (ADR-CALC-004) | REQ-CALC-019 | M | `modulo-pagamentos/infrastructure/PagamentoRepository.java` | Teste de concorrência com 2 threads — uma espera |
| T-036 |  | `RecalculoService.recalcularRetroativo()` com `@Transactional(REPEATABLE_READ)` | REQ-CALC-019 | L | `modulo-calculo/application/RecalculoService.java` | Teste estorno + recalc dentro do mesmo commit |
| T-037 |  | Controller `POST /api/v1/calculos/recalculos` retornando 202 + Location | REQ-CALC-019 | M | `modulo-calculo/api/RecalculoController.java` | Contract test contra OpenAPI |
| T-038 | [P] | Controller `GET /api/v1/calculos/recalculos/{jobId}` | REQ-CALC-019 | S | idem | idem |
| T-039 | [P] | Evento `BENEFICIO_RECALCULADO` com `pagamento_retroativo_of` no payload | REQ-CALC-014 | S | `RecalculoService` | Asserção via `ApplicationEvents` |
| T-040 | [P] | Métrica Micrometer `pg_lock_wait_time_ms` exposta | ADR-CALC-004 | S | `RecalculoService` + `@Timed` | `/actuator/prometheus` mostra |
| T-041 | [P] | Validação 422 para período inválido (`de > ate`) ou motivo < 10 chars | REQ-CALC-019 | S | `RecalculoExceptionHandler` | Teste 422 RFC 7807 |
| T-042 |  | Performance test SC-008: recálculo 12 meses < 30s | SC-008 | M | `modulo-calculo/test/perf/RecalculoPerfTest.java` | JUnit + assertion temporal |

---

## Mapa de dependências (visão por fase)

```text
Fase 0 (setup) ──┬─→ Fase 1 (shared-kernel) ──┬─→ US1 ──┬─→ US2
                 └─→ Fase 2 (DB migrations) ──┘         ├─→ US3 (parity)
                                                        └─→ US4 (recálculo)
```

## Resumo por categoria

| Categoria | Qtd | Est. total | % com `[P]` |
|---|---:|---:|---:|
| Setup + Shared Kernel | 11 | ~12h | 64% |
| DB migrations | 3 | ~5h | 0% |
| US1 — mensal padrão | 11 | ~20h | 45% |
| US2 — dezembro + abono | 3 | ~4h | 67% |
| US3 — shadow-run | 5 | ~16h | 60% |
| US4 — recálculo | 9 | ~16h | 56% |
| **Total** | **42** | **~73h** | **52%** |

## Definição de Pronto do Estágio 3 (`@builder`)

- [ ] T-001..T-042 fechadas com PR aprovado e merge em `develop`.
- [ ] `mvn verify` verde (todos os testes + ArchUnit + golden-master).
- [ ] Pipeline `legacy-parity` ≥99,9% paridade (excluindo `DIVERGENCIA_ESPERADA_IDADE`).
- [ ] Cobertura ≥80% em `modulo-calculo`.
- [ ] Swagger UI mostra os 4 endpoints conforme OpenAPI.
- [ ] Quickstart [quickstart.md](quickstart.md) executa do zero em < 10 min.

---

— `@architect` · 2026-05-27 (próximo agente: `@builder`)
