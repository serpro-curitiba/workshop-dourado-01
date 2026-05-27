# Resumo Executivo — Passagem #2

**Feature 002 · Cálculo de Benefício SIFAP 2.0**
**Data**: 2026-05-27 · **Horário**: ~15:00 · **Duração sugerida**: 30 min
**Apresentadores**: `@architect` (estrutura) · Requirements Engineer (REQs) · Product Owner (escopo)

---

## 1. O que está sendo entregue

Modernização do cálculo mensal de benefício (BATCHPGT) + 4 funcionalidades novas, em **Modular Monolith Java 21 / Spring Boot 3.3** com convivência controlada ao legado por **Strangler Fig**.

- **19 requisitos EARS** (REQ-CALC-001..019) · **42 tarefas** · **~73h** estimadas para Estágio 3
- **4 Bounded Contexts** + 1 Shared Kernel: `Beneficiarios`, `Programas`, `Calculo`, `Pagamentos`, **SK** `Auditoria`
- **5 critérios de sucesso mensuráveis**: paridade ≥ 99,2% em 1.000 cálculos · lote 100k em < 8 min · p95 API < 300 ms · 3 ciclos verdes antes do corte · zero divergência financeira em US3

## 2. Escopo (15 funcionalidades classificadas)

| Decisão | Qtd | Destaques |
|---|---|---|
| **Migrar** | 10 | Cadastro Beneficiários/Dependentes, Validações, Consultas, CNAB, Auditoria (vira Shared Kernel) |
| **Evoluir** | 3 | Cálculo Mensal (feature 002), Programas (campo `aplicaAbonoNatalino`), Strangler do batch |
| **Descartar** | 2 | Backdoors administrativos legados · Script IPCA hardcoded |

**GREENFIELD (5)**: Recálculo Retroativo · Shadow-Run automatizado · Tabela `FaixaRenda` versionada · 10 tipos de Evento de Auditoria · Validação 422 RFC 7807.

Detalhamento: [scope-decisions.md](scope-decisions.md).

## 3. As 4 decisões que precisam do sign-off do PO

| # | Decisão | ADR | Sensibilidade |
|---|---|---|---|
| **D1** | Corrigir bug de cálculo de idade (`Period.between`) desde T1 — **~0,8% beneficiários terão valor recalculado** | [ADR-CALC-002](adr/ADR-CALC-002-correcao-bug-idade.md) | 🔴 **Alta** — exige plano de comunicação + parecer jurídico |
| D2 | Shadow-run via re-implementação Java + job noturno (não JCA bridge) | [ADR-CALC-003](adr/ADR-CALC-003-shadow-run-java-reimpl.md) | 🟡 Média |
| D3 | Lock de recálculo via `SELECT FOR UPDATE` + `REPEATABLE READ` (sem Redis) | [ADR-CALC-004](adr/ADR-CALC-004-lock-recalculo-for-update.md) | 🟢 Baixa |
| D4 | Migração `TIPO='A' → aplicaAbonoNatalino=true` em bloco via Flyway V2 | [ADR-CALC-005](adr/ADR-CALC-005-migracao-tipo-a-em-bloco.md) | 🟢 Baixa |

> **D1 é o ponto-chave da reunião.** Se o PO não aprovar, o Plano B é manter o bug (Opção 1 do ADR-CALC-002) e refazer o ADR como `REJECTED`.

## 4. Arquitetura ratificada (ciência, não revisão)

- **Modular Monolith**: 1 deploy (`app.jar`), schemas Postgres isolados por BC, fronteiras impostas por ArchUnit
- **Strangler Fig em 4 fases**: T0 só legado → T1 deploy v1 sombra → T2 flip canônico após 3 ciclos verdes → T3 desligamento legado + 30 dias
- **Deploy**: Azure Brazil South · AKS · App Gateway · Postgres Flexible Server HA · Key Vault HSM
- **Constitution Check**: ✅ 5/5 princípios passam (Legacy Traceability · Modular Monolith · Test-First Parity · Security · Strangler Fig)

Detalhamento: [modular-monolith-design.md](modular-monolith-design.md) (C4 L1+L2+L3 + Deployment View).

## 5. Riscos top-3 a comunicar

| Risco | Prob × Impacto | Mitigação |
|---|---|---|
| Judicialização por correção do bug de idade (D1) | Média × **Alto** | Plano de comunicação + flag `legacy.tipo-a-migration.enabled` para reversão |
| Re-impl Java diverge em detalhe não-documentado | **Alta** × **Alto** | Golden-master de 1.000 cálculos + 3 ciclos verdes obrigatórios (CI `legacy-parity`) |
| Lote 100k estoura janela de 8 min (SC-006) | Média × Médio | Tarefa T-045 (perf) no Sprint 1 + HPA por CPU |

Lista completa: [scope-decisions.md §Riscos](scope-decisions.md).

## 6. Checklist de aprovação

- [x] **PO** aprova as 15 decisões de escopo + D1..D4 (com atenção especial a D1)
- [x] **Enterprise Architect** valida S1..S5 (estrutura de BCs, deploy, Strangler)
- [x] **Tech Lead** confirma que as 42 tarefas cabem no Estágio 3
- [x] **Time** concorda com prioridades: US1+US2 (P1) · US3+US4 (P2)

✅ **4/4 aprovado em 2026-05-27.** Estágio 3 liberado · próxima ação: branch `develop` + handoff `@builder`.

## 7. Roteiro sugerido da reunião (~30 min)

| Min | Tópico | Material |
|---|---|---|
| 0–2 | Contexto e objetivo | esta página |
| 2–7 | Walkthrough do escopo (15 funcionalidades) | [scope-decisions.md](scope-decisions.md) |
| 7–17 | **D1 em detalhe** (bug de idade — impacto humano) | [ADR-CALC-002](adr/ADR-CALC-002-correcao-bug-idade.md) |
| 17–22 | D2/D3/D4 (apresentação rápida + dúvidas) | ADRs 003/004/005 |
| 22–27 | Arquitetura + Strangler T0→T3 | [modular-monolith-design.md](modular-monolith-design.md) §1-2, §8 |
| 27–30 | Sign-off + handoff Estágio 3 | checklist §6 |

---

## Artefatos de apoio

| Artefato | Link |
|---|---|
| Especificação EARS (19 REQ + 4 US) | [specs/002-calculo-beneficio/spec.md](../specs/002-calculo-beneficio/spec.md) |
| Bounded Contexts | [bounded-contexts.md](bounded-contexts.md) |
| Plano técnico + research + data model + OpenAPI | [specs/002-calculo-beneficio/](../specs/002-calculo-beneficio/) |
| 42 tarefas para Estágio 3 | [tasks.md](../specs/002-calculo-beneficio/tasks.md) |
| Relatório de consistência | [analyze-report.md](../specs/002-calculo-beneficio/analyze-report.md) |
| Decisões de escopo (completo) | [scope-decisions.md](scope-decisions.md) |

— `@architect` · 2026-05-27
