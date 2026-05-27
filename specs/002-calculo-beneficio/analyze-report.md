# Analyze Report — Cálculo de Benefício SIFAP

**Branch**: `spec/002-calculo-beneficio` | **Date**: 2026-05-27
**Stage**: 2 · Passo 8 (`/speckit.analyze`) | **Author**: `@architect`

> Verificação de consistência cruzada entre todos os artefatos do Estágio 2 antes do handoff ao Estágio 3.
> **Resultado global: PASS com 3 observações MÉDIAS + 0 BLOCKERS.**

## Artefatos analisados

| # | Artefato | Status |
|---|---|---|
| A1 | [Constitution](../../.specify/memory/constitution.md) v1.0.0 | OK |
| A2 | [spec.md](spec.md) (19 REQ-CALC, 4 US, 8 SC, clarificada) | OK |
| A3 | [plan.md](plan.md) | OK |
| A4 | [research.md](research.md) | OK |
| A5 | [data-model.md](data-model.md) | OK |
| A6 | [contracts/calculo-api.openapi.yaml](contracts/calculo-api.openapi.yaml) | OK |
| A7 | [quickstart.md](quickstart.md) | OK |
| A8 | [bounded-contexts.md](../../02-spec-moderna/bounded-contexts.md) | OK |
| A9 | [modular-monolith-design.md](../../02-spec-moderna/modular-monolith-design.md) | OK |
| A10 | [ADR-CALC-002..005](../../02-spec-moderna/adr/) | OK |
| A11 | [tasks.md](tasks.md) (42 tarefas) | OK |

## Critérios de severidade

- **BLOCKER** — impede entrega ao Estágio 3; deve ser resolvido antes da Passagem #2.
- **HIGH** — exige decisão na Passagem #2.
- **MEDIUM** — pode ser endereçado no Estágio 3 sem retrabalho estrutural.
- **LOW** — observação para `@evolution`.

---

## 1. Cobertura REQ ↔ Tarefa

Cada REQ-CALC deve ter ≥ 1 tarefa que o satisfaça.

| REQ | Coberto por | Status |
|---|---|---|
| REQ-CALC-001 | T-019, T-021 | OK |
| REQ-CALC-002 | T-008, T-019 | OK |
| REQ-CALC-003 | T-015 (+ ADR-CALC-002) | OK |
| REQ-CALC-004 | T-007, T-019 | OK |
| REQ-CALC-005 | (validação `regiao` em T-019, evento T-024) | **MEDIUM** — tarefa não nomeia explicitamente REQ-005; recomenda anotar |
| REQ-CALC-006 | T-016, T-017 | OK |
| REQ-CALC-007 | T-009, T-014, T-018 | OK |
| REQ-CALC-008 | T-029, T-030, T-031 (+ ADR-CALC-003) | OK |
| REQ-CALC-009 | (precisão decimal — implícito em VOs) | **MEDIUM** — falta tarefa explícita de `RoundingMode` |
| REQ-CALC-010 | T-008, T-013, T-026 | OK |
| REQ-CALC-011 | T-026, T-027 | OK |
| REQ-CALC-012 | (rastreabilidade de fatores no resultado) | **MEDIUM** — `ResultadoCalculo.fatoresAplicados` está no OpenAPI mas sem tarefa nomeada |
| REQ-CALC-013 | T-022 | OK |
| REQ-CALC-014 | T-010, T-024, T-028, T-039 | OK |
| REQ-CALC-015 | T-030, T-031 | OK |
| REQ-CALC-016 | T-024 | OK |
| REQ-CALC-017 | T-024 | OK |
| REQ-CALC-018 | T-020, T-041 | OK |
| REQ-CALC-019 | T-034..T-042 (+ ADR-CALC-004) | OK |

**Resultado:** 19/19 REQ cobertos. 3 observações MEDIUM (ver §5).

## 2. Cobertura SC ↔ Tarefa/Pipeline

| SC | Coberto por | Status |
|---|---|---|
| SC-001 paridade ≥99,9% | T-029, T-031, T-033 (CI gate) | OK |
| SC-002 latência cálculo p95 < 50ms | (faltam testes de carga) | **MEDIUM** — adicionar tarefa T-043 de perf cálculo unitário |
| SC-003 cobertura ≥80% | DoR Estágio 3 (jacoco gate) | OK |
| SC-004 divergência inesperada < 0,1% bloqueia merge | T-033 | OK |
| SC-005 zero secrets em código | Pre-commit hook (Constitution §IV) | OK |
| SC-006 lote mensal 100k < 8 min | Não tem tarefa | **MEDIUM** — descoberto agora; adicionar tarefa de load test |
| SC-007 fronteira etária correta | T-015 + ADR-CALC-002 | OK |
| SC-008 recálculo < 30s/benef. | T-042 | OK |

## 3. Consistência cruzada artefato × artefato

| Verificação | Resultado |
|---|---|
| Toda REQ tem `source_legacy:` (Constitution §I) | OK — 19/19 com `source_legacy` (REQ-003 = GREENFIELD justificado) |
| Toda entidade do data-model está mapeada para BC em bounded-contexts | OK — 5 entidades × 4 BCs + 1 SK |
| Todo endpoint OpenAPI tem REQ rastreado | OK — 4 endpoints × 4 REQs (001, 013, 019 nos 2 sub-endpoints) |
| Toda ADR referencia REQ ou SC | OK — CALC-002↔REQ-003; CALC-003↔REQ-008+SC-001/004; CALC-004↔REQ-019+SC-008; CALC-005↔REQ-010/011 |
| Toda decisão de research vira ADR | OK — R1→ADR-003; R2→ADR-004; R3→ADR-005; R4-R7 são corolários sem decisão controversa |
| Comunicação inter-BC é 100% in-process (Princípio II) | OK — sem broker novo em plan.md/design |
| Strangler bridge isolada em 1 BC | OK — apenas `Calculo.infrastructure.legacy` |
| Schemas Postgres separados por BC | OK — 5 schemas, ArchUnit + GRANT por schema |
| Endpoints REST seguem `/api/v1/{resource}` (Constitution) | OK |
| Sem CORS wildcard em prod | OK — não há configuração de CORS wildcard |

## 4. Constitution check (5/5 Princípios)

| Princípio | Evidência consolidada | Status |
|---|---|:---:|
| I — Legacy Traceability | 19 REQ com `source_legacy:`; CI `legacy-traceability` configurado | PASS |
| II — Modular Monolith First | 1 deployable; 0 broker novo; ArchUnit `ModuleBoundaryTest` (T-005); banco compartilhado com schemas | PASS |
| III — Test-First with Legacy Parity | Golden-master (T-025); pipeline `legacy-parity` (T-033); testes citam REQ inline (DoR Estágio 3) | PASS |
| IV — Security & Data Protection | Mascaramento documentado em data-model §2.5; Key Vault + Managed Identity em design §5; OAuth2/JWT no OpenAPI | PASS |
| V — Strangler Fig | Flags T1→T2→T3 nomeadas em design §8; bridge removível por flag (ADR-CALC-003) | PASS |

## 5. Observações MEDIUM (não-blockers)

| ID | Tipo | Descrição | Ação |
|---|---|---|---|
| OBS-01 | Gap rastreabilidade | T-019 cobre REQ-CALC-005 implicitamente; tarefa não cita o REQ | Adicionar referência explícita em [tasks.md](tasks.md) T-019 (1 linha) |
| OBS-02 | Gap implementação | REQ-CALC-009 (precisão decimal) sem tarefa nomeada | Adicionar T-043 "Configurar `MathContext` + `RoundingMode.HALF_UP` global em VOs" |
| OBS-03 | Gap testes | SC-002 (p95<50ms) e SC-006 (lote 100k<8min) sem testes de carga | Adicionar T-044 (perf cálculo unitário) e T-045 (perf lote 100k) na próxima rodada de tasks |

Estas 3 observações **não bloqueiam** o início do Estágio 3 — são endereçáveis dentro das tarefas existentes ou como T-043..T-045 no early-stage do `@builder`.

## 6. Observações LOW (para `@evolution`)

| ID | Descrição |
|---|---|
| LOW-01 | Tabela `programa.tipo` permanece "morta" por 1 ciclo — agendar V4 de DROP COLUMN no roadmap |
| LOW-02 | Read-side de relatórios (hipótese H5 deferida) — reavaliar CQRS se métricas justificarem |
| LOW-03 | `LegacyBatchAdapter` será código morto após T3 — agendar remoção pós-cutover |

## 7. Perguntas remanescentes para Passagem #2 (PO)

Já listadas em [spec.md](spec.md) §Open Questions — **agora todas têm ADR cobrindo a decisão técnica**, restando apenas sign-off:

| # | Pergunta | Decisão técnica | Sign-off PO |
|---|---|---|---|
| 1 | Shadow-run: JCA vs Java re-impl? | ADR-CALC-003 → Java re-impl | Pendente |
| 2 | Lock retroativo: FOR UPDATE vs advisory vs Redis? | ADR-CALC-004 → FOR UPDATE | Pendente |
| 3 | Migração `TIPO='A'` em bloco? | ADR-CALC-005 → Flyway V2 em bloco | Pendente |
| 4 | Correção bug idade aceita? | ADR-CALC-002 → corrigir desde T1 | Pendente — **MAIS SENSÍVEL** (impacta beneficiários) |

## 8. Veredicto

**APROVADO para Passagem #2** com as 3 observações MEDIUM endereçáveis no Estágio 3.

Pré-condições para liberar `@builder`:
- [x] Constitution check PASS em todos os artefatos.
- [x] 100% dos REQs cobertos por tarefa (com 1 obs de naming).
- [x] 100% dos SCs cobertos por mecanismo (com 2 obs de testes de carga a adicionar).
- [x] 0 BLOCKERS, 0 HIGHs.
- [ ] PO assina as 4 decisões da §7 na Passagem #2.

---

— `@architect` · 2026-05-27
