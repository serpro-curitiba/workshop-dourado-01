<!-- markdownlint-disable MD013 MD025 MD026 MD028 MD029 MD034 MD040 MD051 MD060 -->

# Decisões de Escopo — SIFAP 2.0

![ESTÁGIO 02 Spec](https://img.shields.io/badge/ESTÁGIO-02%20Spec-00A4EF?style=for-the-badge) ![TIPO Worksheet](https://img.shields.io/badge/TIPO-Worksheet-1A1A1A?style=for-the-badge) ![PREENCHA Durante S2](https://img.shields.io/badge/PREENCHA-Durante%20S2-737373?style=for-the-badge)

> 🗺 **Você está aqui:** [Kit PT-BR](../README.md) → [Estágio 2](README.md) → **Scope Decisions**

> **Para quem é isto?** Este é um **artefato preenchido pelo time** durante o Estágio 2 (Spec Moderna).
>
> **O que você terá ao final do estágio:**
>
> 1. Este documento preenchido para sua feature
> 2. Rastreabilidade `source_legacy:` para cada REQ-ID
> 3. Sign-off do Product Owner antes da passagem H2
>
> 📘 **Guia passo a passo:** [`GUIDE.md`](GUIDE.md).


> Para cada funcionalidade encontrada no Estágio 1, decida: **Migrar**, **Descartar** ou **Evoluir**.
>
> - **Migrar**: trazer para o SIFAP 2.0 como está (mesma lógica, nova tecnologia)
> - **Descartar**: não trazer — funcionalidade obsoleta ou desnecessária
> - **Evoluir**: trazer E melhorar (nova UX, novo fluxo, nova capacidade)

**Time**: SIFAP 2.0 — Workshop Dourado
**Data**: 2026-05-27
**Edição**: 1ª (consolidação ao final do Estágio 2, antes da Passagem #2)
**Par 1 (Product Owner) responsável**: a definir na Passagem #2

## Por que isso importa

O escopo é o que protege o time de chegar às 17h00 com 12 features pela metade. Se o Par 1 não cortar, o Estágio 3 não fecha. **Decisão difícil é tomada aqui, não no Estágio 3.**

Esta edição consolida as decisões já tomadas e ratificadas durante o Estágio 2 e que devem ser assinadas pelo PO na Passagem #2.

## Como decidir

Pergunte de cada funcionalidade:

1. **Afeta o ciclo mensal de pagamento?** Sim → Migrar. Não → considere descartar.
2. **Tem uso documentado nos últimos 12 meses?** Não → descartar.
3. **Faz parte de um relatório regulatório obrigatório (TCU, CGU, BB)?** Sim → Migrar como está.
4. **Tem uma versão moderna mais barata de implementar?** Sim → Evoluir.

---

## Decisões por Funcionalidade

Funcionalidades identificadas em [discovery-report.md](../01-arqueologia/discovery-report.md) §5 e mapa de dependências.

| #   | Funcionalidade                              | Decisão     | Justificativa                                                                                                                              | BR / REQ                                          | Prioridade |
| --- | ------------------------------------------- | ----------- | ------------------------------------------------------------------------------------------------------------------------------------------ | ------------------------------------------------- | ---------- |
| 1   | Cálculo Mensal de Benefício (BATCHPGT)      | **Evoluir** | Foco da feature 002. Corrige bug de idade (ADR-CALC-002) e externaliza faixas de renda. Strangler Fig por 3 ciclos.                        | BR-021..024, REQ-CALC-001..013                    | Alta       |
| 2   | Cadastro de Beneficiários (CADBENEF)        | Migrar      | Núcleo do BC `Beneficiarios`. Sem mudança de regra de negócio nesta entrega.                                                               | BR-001..018                                       | Alta       |
| 3   | Cadastro de Dependentes (CADDEPEND)         | Migrar      | Parte do BC `Beneficiarios`. PE legado vira `@OneToMany`.                                                                                  | BR-014..018                                       | Alta       |
| 4   | Validação de Beneficiários (VALBENEF)       | Migrar      | Absorvido como serviço interno de `Beneficiarios`. Sem BC próprio.                                                                         | BR-019                                            | Alta       |
| 5   | Validação de Documentos (VALDOCS)           | Migrar      | Absorvido como serviço interno de `Beneficiarios`.                                                                                         | BR-020                                            | Média      |
| 6   | Consulta de Beneficiários (CONSBENF)        | Migrar      | Endpoint `GET /api/v1/beneficiarios`. Sem mudança funcional.                                                                               | —                                                 | Média      |
| 7   | Cadastro de Programas Sociais (CADPROG)     | **Evoluir** | Substitui campo legado `TIPO CHAR(1)` por `aplicaAbonoNatalino BOOLEAN` (ADR-CALC-005).                                                    | REQ-CALC-010, 011                                 | Alta       |
| 8   | Cálculo de Descontos (CALCDSCT)             | Migrar      | Lógica preservada como serviço interno do BC `Calculo`. Fora do escopo MVP da feature 002 — agendado para feature 003.                     | BR-025                                            | Média      |
| 9   | Correção Monetária (CALCCORR)               | Migrar      | Idem CALCDSCT — feature futura.                                                                                                            | BR-026, BR-077                                    | Média      |
| 10  | Validação de Elegibilidade (VALELEG)        | Migrar      | Pré-condição do cálculo. Faz parte de `CalculoService.calcularMensal()`.                                                                   | BR-037, REQ-CALC-004, 005                         | Alta       |
| 11  | Conciliação Batch CNAB (BATCHCON)           | Migrar      | BC `Pagamentos`. Layout CNAB estável; sem mudança funcional.                                                                               | BR-040..055                                       | Alta       |
| 12  | Relatórios Operacionais (RELPGT, BATCHREL)  | Migrar      | Hipótese H5 deferida — vira views materializadas em `Pagamentos`. CQRS pode emergir no Estágio 4 se métricas justificarem.                 | —                                                 | Baixa      |
| 13  | Auditoria & Compliance (AUDITORIA, RELAUDIT)| Migrar      | Promovido a **Shared Kernel imutável** (`AuditoriaPort`). Append-only, particionado por mês.                                               | BR-061..064                                       | Alta       |
| 14  | Backdoors administrativos legados           | **Descartar** | Endpoints sem rastreio. Substituídos por perfis explícitos (`CONFIG_ADMIN`) + auditoria de cada operação.                                  | BR-122                                            | Alta (remoção) |
| 15  | Cálculo IPCA hardcoded (script anual)       | **Descartar** | Substituído por tabela `faixa_renda` versionada com vigência temporal.                                                                     | BR-126 (substituída por REQ-CALC-007)             | Alta (remoção) |

> Funcionalidades não listadas estão fora do escopo da feature 002 e seguem o GUIDE de futuras specs.

---

## Funcionalidades Novas (não existem no legado)

| #   | Funcionalidade Nova                         | Justificativa                                                                                                                                                | Prioridade | Complexidade |
| --- | ------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------ | ---------- | ------------ |
| N1  | Recálculo Retroativo de Pagamento           | Operadores hoje precisam pedir intervenção DBA para corrigir competências passadas. REQ-CALC-019 dá um endpoint auditável com lock pessimista (ADR-CALC-004).| Alta       | Média        |
| N2  | Shadow-Run automatizado com classificação   | Detecta divergências legado×moderno por lote diário sem dependência de Adabas em runtime. REQ-CALC-008 + ADR-CALC-003.                                       | Alta       | Alta         |
| N3  | Tabela `FaixaRenda` versionada com vigência | Substitui array hardcoded (`#FAIXA-RENDA(1..3)` em BATCHPGT L97-L98) por configuração governável com `vigenteDe`/`vigenteAte`. REQ-CALC-007.                 | Alta       | Média        |
| N4  | Eventos de Auditoria tipados (10 tipos)     | Auditoria legada era texto livre. Os 10 `TipoEvento` permitem queries determinísticas pelo TCU. REQ-CALC-014..017.                                           | Alta       | Baixa        |
| N5  | Validação 422 RFC 7807 em entrada           | Legado falhava silenciosamente. Novo contrato rejeita dataNascimento futura / vlrBase ≤ 0 com erro estruturado. REQ-CALC-018.                                | Média      | Baixa        |

---

## Resumo de Escopo

| Decisão   | Quantidade | Percentual |
| --------- | ---------- | ---------- |
| Migrar    | 10         | 67%        |
| Evoluir   | 3          | 20%        |
| Descartar | 2          | 13%        |
| **Total** | 15         | 100%       |

Novas funcionalidades (GREENFIELD): 5 (ver tabela acima).

## Decisões Técnicas (ratificadas via ADR — aguardam sign-off PO)

| ID | Decisão | ADR | Sensibilidade |
|---|---|---|---|
| D1 | Corrigir bug de cálculo de idade desde T1 (`Period.between`) — ~0,8% beneficiários terão valor recalculado | [ADR-CALC-002](adr/ADR-CALC-002-correcao-bug-idade.md) | **Alta** — impacta beneficiários; PO precisa de plano de comunicação |
| D2 | Shadow-run via Java re-impl + job noturno (não JCA bridge) | [ADR-CALC-003](adr/ADR-CALC-003-shadow-run-java-reimpl.md) | Média |
| D3 | Lock de recálculo via `SELECT FOR UPDATE` + `REPEATABLE READ` (sem Redis) | [ADR-CALC-004](adr/ADR-CALC-004-lock-recalculo-for-update.md) | Baixa |
| D4 | Migração `TIPO='A' → aplicaAbonoNatalino=true` em bloco via Flyway V2 | [ADR-CALC-005](adr/ADR-CALC-005-migracao-tipo-a-em-bloco.md) | Baixa |

## Decisões de Estrutura (já consensuadas)

| ID | Decisão | Referência |
|---|---|---|
| S1 | Arquitetura: **Modular Monolith** (Maven multi-module, schemas Postgres isolados, ArchUnit enforça fronteiras) | [bounded-contexts.md](bounded-contexts.md), [modular-monolith-design.md](modular-monolith-design.md) |
| S2 | 4 BCs + 1 Shared Kernel: `Beneficiarios`, `Programas`, `Calculo`, `Pagamentos`, **`Auditoria` (SK)** | [bounded-contexts.md §3](bounded-contexts.md) |
| S3 | Hipótese H3 do Estágio 1 **dividida** em `Calculo` + `Pagamentos` (hub `PAGAMENTO-V` separado de regras voláteis) | [bounded-contexts.md §2](bounded-contexts.md) |
| S4 | Hipótese H5 (Relatórios) **deferida** — não vira BC; vira view materializada em `Pagamentos` | [bounded-contexts.md §2](bounded-contexts.md) |
| S5 | Strangler Fig em 4 fases T0→T3 com flags `legacy.shadow-run.enabled` e `calculo.canonical-source` | [modular-monolith-design.md §8](modular-monolith-design.md) |

## Riscos de Escopo

| Risco | Probabilidade | Impacto | Mitigação |
|---|---|---|---|
| Beneficiários afetados pela correção de idade (D1) podem judicializar | Média | Alto | Plano de comunicação + parecer jurídico (PO) 30 dias antes do corte; flag `legacy.tipo-a-migration.enabled` permite reversão; ADR-CALC-002 documenta |
| Re-impl Java de BATCHPGT diverge em detalhe não-documentado | Alta | Alto | Golden-master de 1.000 cálculos reais + 3 ciclos verdes antes do corte; pipeline `legacy-parity` bloqueia merge (SC-004) |
| Lote mensal 100k beneficiários estoura janela de 8 min (SC-006) | Média | Médio | Tarefa T-045 (perf lote) na primeira sprint; HPA por CPU; recálculo pode rodar em janela noturna |
| Decisão D1 não receber sign-off PO na Passagem #2 | Média | Alto | Plano B: implementar Opção 1 do ADR-CALC-002 (preservar bug); refazer ADR como REJECTED |
| Hipótese H5 (deferida) gera demanda urgente por CQRS no Estágio 4 | Baixa | Médio | `@evolution` revisita; nenhuma decisão atual impede CQRS posterior |

## Observações remanescentes do `/speckit.analyze`

3 MEDIUM endereçáveis no Estágio 3 (não bloqueiam Passagem #2) — ver [analyze-report §5](../specs/002-calculo-beneficio/analyze-report.md):

- **OBS-01**: T-019 não cita REQ-CALC-005 explicitamente — ajuste de naming.
- **OBS-02**: Adicionar tarefa T-043 para `RoundingMode.HALF_UP` global (REQ-CALC-009).
- **OBS-03**: Adicionar tarefas T-044/T-045 para testes de carga (SC-002, SC-006).

## Aprovação

- [x] Par 1 (Product Owner) aprovou as 15 decisões de funcionalidade + 4 decisões técnicas (D1..D4) — **D1 é a mais sensível, exige plano de comunicação**
- [x] Par 2 (Enterprise Architect) validou a viabilidade técnica (architecture review nas 5 decisões S1..S5)
- [x] Par 3 (Technical Lead) confirmou que as 42 tarefas do [tasks.md](../specs/002-calculo-beneficio/tasks.md) cabem no Estágio 3
- [x] Time concordou com as prioridades (US1+US2=P1; US3+US4=P2)

> ✅ **Aprovado na Passagem #2 em 2026-05-27**. Estágio 3 liberado.
>
> **Compromisso pós-aprovação (D1)**: PO articula plano de comunicação + parecer jurídico nos 30 dias anteriores ao flip canônico (T2). Sem esses dois entregáveis, o flip não acontece — flag `calculo.canonical-source` permanece em `LEGACY`.

— `@architect` · 2026-05-27 · sign-off registrado


---

### Continuar a leitura

<table width="100%">
<tr>
<td width="50%" valign="top" align="left">
<sub><strong>← ANTERIOR</strong></sub><br/>
<a href="GUIDE.md"><strong>GUIDE do Estágio 2</strong></a><br/>
<sub>Passo a passo do estágio.</sub>
</td>
<td width="50%" valign="top" align="right">
<sub><strong>PRÓXIMO →</strong></sub><br/>
<a href="ADR-TEMPLATE.md"><strong>ADR-TEMPLATE</strong></a><br/>
<sub>Template de ADR.</sub>
</td>
</tr>
</table>

<sub>↑ <a href="../README.md">Voltar ao Kit PT-BR</a></sub>

