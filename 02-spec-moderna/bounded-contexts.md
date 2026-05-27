# Bounded Contexts — SIFAP 2.0

> **Estágio 2 · Passo 4 · `/carve-bounded-contexts`**
> Autor: `@architect` · Data: 2026-05-27 · Status: **Proposto** (aguarda revisão técnica + PO sign-off na Passagem #2)
> Inputs: [discovery-report.md §7](../01-arqueologia/discovery-report.md) · [dependency-map.md](../01-arqueologia/dependency-map.md) · [business-rules-catalog.md](../01-arqueologia/business-rules-catalog.md) · [glossary.md](../01-arqueologia/glossary.md) · [specs/002-calculo-beneficio/spec.md](../specs/002-calculo-beneficio/spec.md)

---

## 1. Critérios de Avaliação

Cada hipótese do Estágio 1 é avaliada em três dimensões (escala **H**igh / **M**edium / **L**ow):

| Critério | Definição operacional | Indicador no legado |
|---|---|---|
| **Coesão** | Grau em que os elementos do contexto colaboram para um único objetivo de negócio. | Quantos verbos de negócio distintos os programas executam sobre o mesmo DDM. |
| **Acoplamento** | Dependência (entrada+saída) entre este contexto e os demais. | Nº de programas externos que leem/escrevem o DDM possuído + nº de DDMs externos que este contexto consulta. |
| **Frequência de mudança** | Volatilidade histórica das regras de negócio do contexto. | Densidade de `BR-XXX` marcadas como REQ-LEG/MUDANÇA RECENTE no [business-rules-catalog.md](../01-arqueologia/business-rules-catalog.md). |

**Regra de decisão:**
- Hipótese com 3× **H** em coesão / 1× **L**~**M** em acoplamento → ✅ aceitar como BC.
- Hipótese com coesão **M** + acoplamento **H** + freq. **H** → ⚠️ **dividir** (sinal de hub de risco).
- Hipótese puramente read-side → ⚠️ **deferir** (vira view materializada, não BC).
- Hipótese cross-cutting consumida por todos → ⚠️ **promover a Shared Kernel imutável**.

---

## 2. Avaliação das Hipóteses do Estágio 1

Hipóteses extraídas de [discovery-report.md §7 linha 206](../01-arqueologia/discovery-report.md).

| # | Hipótese original | Coesão | Acoplamento | Freq. mudança | Veredicto |
|---|---|:---:|:---:|:---:|---|
| H1 | **Cadastro & Identidade** — CADBENEF, CADDEPEND, VALBENEF, VALDOCS, CONSBENF · possui `BENEFICIARIO-V` | **H** | **M** (lido por 4 programas de cálculo) | **L** (BR-001..018 estáveis) | ✅ **ACEITAR** como `Beneficiarios` |
| H2 | **Catálogo de Programas Sociais** — CADPROG · possui `PROGRAMA-V` | **H** | **L** (1 escritor, N leitores) | **L** | ✅ **ACEITAR** como `Programas` |
| H3 | **Cálculo & Pagamento** — CALCBENF, CALCDSCT, CALCCORR, VALELEG, BATCHPGT, BATCHCON · possui `PAGAMENTO-V` (hub 18 acessos) | **M** | **H** (hub de risco) | **H** (BR-021/022/120/126/128/129/130/131 voláteis; REQ-LEG anual) | ⚠️ **DIVIDIR** em `Calculo` (regras voláteis, sem DDM próprio) + `Pagamentos` (emissão/conciliação) |
| H4 | **Auditoria & Compliance** — AUDITORIA, RELAUDIT · possui `AUDITORIA-V` | **H** (kernel imutável de eventos) | **H** mas só como receptor (write-only por todos os BCs) | **L** | ✅ **ACEITAR** como **Shared Kernel imutável** |
| H5 | **Relatórios Operacionais** — RELPGT, BATCHREL · read-side puro | **M** | **H** (consulta 3 DDMs externos) | **M** | ⚠️ **DEFERIR** — não vira BC nesta versão; absorvido como views materializadas em `Pagamentos`. CQRS pode emergir no Estágio 4 se métricas exigirem. |

### Por que H3 precisa ser dividida

O Estágio 1 documentou:
- `PAGAMENTO-V` é **hub de risco**: 18 acessos por 8 programas legados — concentrar tudo num único BC reproduz o gargalo Adabas no Postgres.
- As regras de **cálculo** (BR-021..024, BR-026, BR-077, BR-120, BR-126, BR-128, BR-129..132) mudaram via REQ-LEG no último ciclo. As regras de **emissão/conciliação** (BR-040..055) são estáveis há 8+ anos.
- Separar permite que `Calculo` evolua (faixas, abono, recálculo retroativo do REQ-CALC-019) **sem reabrir testes regressivos de** `Pagamentos`, e vice-versa para mudanças no layout CNAB.

### Por que H5 é deferida

Criar `Relatorios` agora seria over-engineering: nenhum requisito do escopo da feature 002 exige um BC de leitura; o ganho de CQRS só compensa quando houver pressão de latência ou divergência de modelo leitura/escrita — o que não foi observado no Estágio 1. Decisão revisitável pelo `@evolution`.

### Programas órfãos absorvidos

- `VALBENEF` e `VALDOCS` (validação cadastral) → serviços internos de `Beneficiarios`, não BCs próprios.
- `BATCHCON` (conciliação) → serviço interno de `Pagamentos`.
- `CONSBENF` (consulta) → caso de uso de `Beneficiarios`.

---

## 3. Bounded Contexts Finais (4 BCs + 1 Shared Kernel)

### 3.1 `Beneficiarios`

| Campo | Valor |
|---|---|
| **Responsabilidade** | Ciclo de vida do beneficiário: cadastro, dependentes, validação cadastral, manutenção de faixas de renda. |
| **Dados próprios** | `Beneficiario`, `Dependente`, `FaixaRenda` (entidade nova vinda da Clarification Q3). |
| **DDM legado migrado** | `BENEFICIARIO-V`, `DEPENDENTE-V` (subordinado). |
| **Interface pública (in-process)** | `BeneficiarioPort.findById(id) → BeneficiarioCalculoView`, `BeneficiarioPort.validarCadastro(cmd)`, `FaixaRendaPort.vigentes(data) → List<FaixaRenda>`. |
| **Eventos publicados** | `BeneficiarioCadastradoEvent`, `BeneficiarioAtualizadoEvent`, `FaixaRendaPublicadaEvent`. |
| **Eventos consumidos** | — |
| **Programas legados substituídos** | CADBENEF, CADDEPEND, VALBENEF, VALDOCS, CONSBENF. |
| **Owner do time** | A definir (sugestão: dupla cadastro). |

### 3.2 `Programas`

| Campo | Valor |
|---|---|
| **Responsabilidade** | Catálogo paramétrico de programas sociais: valor-base, fator de reajuste, flag de abono natalino. |
| **Dados próprios** | `ProgramaSocial` (com `aplicaAbonoNatalino: boolean` — Clarification Q4). |
| **DDM legado migrado** | `PROGRAMA-V`. |
| **Interface pública (in-process)** | `ProgramaPort.findById(id) → ProgramaCalculoView`, `ProgramaPort.listarAtivos() → List<...>`. |
| **Eventos publicados** | `ProgramaPublicadoEvent`, `ParametroAlteradoEvent`. |
| **Eventos consumidos** | — |
| **Programas legados substituídos** | CADPROG. |

### 3.3 `Calculo`

| Campo | Valor |
|---|---|
| **Responsabilidade** | Aplicar fórmula de benefício, fatores idade/família/renda, shadow-run contra BATCHPGT, recálculo retroativo. Cobre **REQ-CALC-001..019** integralmente. |
| **Dados próprios** | **Nenhum DDM** — é um BC sem agregados persistentes próprios. Stateless service + cache opcional de tabelas paramétricas. |
| **Interface pública (in-process)** | `CalculoService.calcularMensal(cmd) → ResultadoCalculo`, `CalculoService.recalcularRetroativo(id, periodoDe, periodoAte) → List<ResultadoCalculo>` (REQ-CALC-019). |
| **Eventos publicados** | `BeneficioCalculadoEvent`, `DivergenciaShadowRunEvent`. |
| **Eventos consumidos** | `FaixaRendaPublicadaEvent`, `ParametroAlteradoEvent` (para invalidar cache). |
| **Programas legados substituídos** | CALCBENF, CALCDSCT, CALCCORR, VALELEG, **BATCHPGT** (Strangler Fig — Java re-impl é a hipótese atual; ver pergunta em aberto na spec). |
| **Risco** | Alta volatilidade regulatória — todas as ADRs P0 (BR-120, BR-122, BR-126, BR-128) caem aqui. |

### 3.4 `Pagamentos`

| Campo | Valor |
|---|---|
| **Responsabilidade** | Emissão de pagamentos, conciliação CNAB, estornos, ordem de pagamento retroativa, status `ATIVO`/`ESTORNADO`. |
| **Dados próprios** | `Pagamento` (com `origem: MENSAL\|RECALCULO`, `pagamentoRetroativoOf`), `LoteCNAB`, `Conciliacao`. |
| **DDM legado migrado** | `PAGAMENTO-V` + WORK FILE 1 (CNAB). |
| **Interface pública (in-process)** | `PagamentoPort.emitir(resultadoCalculo)`, `PagamentoPort.estornar(id, motivo)`, `ConciliacaoPort.processarRetorno(arquivoCNAB)`. |
| **Eventos publicados** | `PagamentoEmitidoEvent`, `PagamentoEstornadoEvent`, `LoteConciliadoEvent`. |
| **Eventos consumidos** | `BeneficioCalculadoEvent` (gatilho de emissão). |
| **Programas legados substituídos** | BATCHCON, parte de BATCHPGT (lado emissão/CNAB), RELPGT (como view materializada interna). |

### 3.5 `Auditoria` *(Shared Kernel imutável)*

| Campo | Valor |
|---|---|
| **Responsabilidade** | Registro append-only de eventos de auditoria — os 10 tipos definidos em `EventoAuditoria` (REQ-CALC-008, 014..018). |
| **Dados próprios** | `EventoAuditoria` (imutável, `INSERT` only, particionado por mês). |
| **DDM legado migrado** | `AUDITORIA-V`. |
| **Interface pública (in-process)** | `AuditoriaPort.publicar(EventoAuditoria)` — única operação de escrita; queries só via views read-only. |
| **Por que Shared Kernel e não BC tradicional** | Todos os 4 BCs escrevem; nenhum lê para tomar decisão de negócio; o schema é estável e governado pela equipe de Compliance, não pelos times de feature. |
| **Restrição constitucional** | Princípio IV (Security & Data Protection) — payload deve mascarar CPF/valores antes de persistir. |

---

## 4. Comunicação Inter-Context

> **Princípio II da Constituição: Modular Monolith First.** Toda comunicação é **in-process** (chamada de método Java via interface `*Port` no shared kernel de contratos). **Não há HTTP, fila ou broker entre BCs.** Eventos são in-process (Spring `ApplicationEventPublisher` ou similar) e síncronos por padrão; podem ser tornados assíncronos via `@Async` quando justificado por ADR.

| De | Para | Mecanismo | Carga útil | Justificativa |
|---|---|---|---|---|
| `Calculo` | `Beneficiarios` | call sync `BeneficiarioPort.findById` | DTO `BeneficiarioCalculoView` (id, dataNasc, qtdDependentes, rendaFamiliar, regiao, status) | Necessário para REQ-CALC-001/003/004/005. Síncrono porque sem o dado não há cálculo. |
| `Calculo` | `Programas` | call sync `ProgramaPort.findById` | DTO `ProgramaCalculoView` (id, vlrBase, fatorReajuste, aplicaAbonoNatalino) | REQ-CALC-002/010/011. |
| `Calculo` | `Beneficiarios` | call sync `FaixaRendaPort.vigentes(data)` | `List<FaixaRenda>` (ordem, valorTeto, fator, vigenteDe, vigenteAte) | REQ-CALC-007 — tabela externalizada. |
| `Calculo` | `Pagamentos` | **domain event** `BeneficioCalculadoEvent` | id beneficiario, competencia, vlrBruto, tipoPgto, origem | Desacopla emissão; permite REQ-CALC-019 enfileirar lote de recálculo. |
| `Pagamentos` | `Calculo` | call sync `CalculoService.recalcularRetroativo(id, de, ate)` | apenas IDs + período (sem ler estado interno) | REQ-CALC-019. Lock pessimista vive no lado `Pagamentos` (sobre `Pagamento.id`). |
| **Todos** | `Auditoria` | call sync `AuditoriaPort.publicar(EventoAuditoria)` | evento tipado + payload mascarado | Princípio IV — auditoria não pode ser perdida; síncrono garante "write-or-fail". |

### Anti-Corruption Layer (Estágio Strangler)

Enquanto BATCHPGT.NSN coexistir em produção (REQ-CALC-008 shadow-run), existe **uma única fronteira para o legado**, isolada no BC `Calculo`:

```
Calculo (Java moderno)
   └── port: LegacyBatchAdapter
         └── (impl) JcaBridgeAdapter → BATCHPGT.NSN [decisão em aberto na spec]
         OU
         └── (impl) JavaReimplementationAdapter → cálculo nativo Java
```

Nenhum outro BC vê o legado. Quando o flag `legacy.shadow-run.enabled=false` for ativado (corte completo), o adapter é removido sem tocar em `Beneficiarios`, `Programas`, `Pagamentos`, `Auditoria`.

---

## 5. Mapa de Contextos (Mermaid)

```mermaid
flowchart LR
    classDef bc fill:#0f172a,stroke:#334155,color:#e2e8f0,stroke-width:2px
    classDef kernel fill:#1e293b,stroke:#64748b,color:#f1f5f9,stroke-width:2px,stroke-dasharray:6 3
    classDef legacy fill:#3f1d1d,stroke:#7f1d1d,color:#fecaca,stroke-width:2px,stroke-dasharray:3 3

    subgraph Modern["SIFAP 2.0 — Modular Monolith (1 deployable)"]
        BEN["Beneficiarios<br/>━━━━━━━━<br/>BENEFICIARIO-V<br/>FaixaRenda"]:::bc
        PROG["Programas<br/>━━━━━━━━<br/>PROGRAMA-V"]:::bc
        CALC["Calculo<br/>━━━━━━━━<br/>(sem DDM próprio)<br/>REQ-CALC-001..019"]:::bc
        PAG["Pagamentos<br/>━━━━━━━━<br/>PAGAMENTO-V<br/>CNAB WORK FILE 1"]:::bc
        AUD(["Auditoria<br/>━━━━━━━━<br/>AUDITORIA-V<br/>Shared Kernel imutável"]):::kernel
    end

    LEG["BATCHPGT.NSN<br/>(legado — shadow-run)"]:::legacy

    CALC -->|findById / FaixaRenda vigentes| BEN
    CALC -->|findById| PROG
    CALC -->|event: BeneficioCalculado| PAG
    PAG -->|recalcularRetroativo id,período| CALC
    CALC <-.->|LegacyBatchAdapter<br/>via flag| LEG

    BEN -.publicar.-> AUD
    PROG -.publicar.-> AUD
    CALC -.publicar.-> AUD
    PAG -.publicar.-> AUD
```

**Legenda**
- Linha sólida → chamada síncrona (interface `*Port`).
- Linha pontilhada → publicação em `AuditoriaPort` (write-only).
- Linha tracejada vermelha → fronteira Strangler Fig com legado (temporária).
- Cilindro tracejado → Shared Kernel.

---

## 6. Mapeamento BC ↔ Feature Spec

| BC | Requisitos em [specs/002-calculo-beneficio/spec.md](../specs/002-calculo-beneficio/spec.md) |
|---|---|
| `Beneficiarios` | REQ-CALC-004, REQ-CALC-005, REQ-CALC-007 (FaixaRenda), REQ-CALC-018 (validação 422) |
| `Programas` | REQ-CALC-002, REQ-CALC-010, REQ-CALC-011 (`aplicaAbonoNatalino`) |
| `Calculo` | REQ-CALC-001, 003 (idade Period.between — GREENFIELD), 006, 008 (shadow-run), 009, 012, 013, 019 (recálculo retroativo) |
| `Pagamentos` | REQ-CALC-008 (lado consumo), REQ-CALC-019 (lock pessimista, ATIVO/ESTORNADO) |
| `Auditoria` | REQ-CALC-014, 015, 016, 017 (10 tipos de evento) |

---

## 7. Pendências para o Próximo Passo (`/speckit.plan`)

O design destes BCs deixa **3 perguntas ainda em aberto** (já registradas em [spec.md §Open Questions](../specs/002-calculo-beneficio/spec.md)):

1. **Strangler Fig — qual implementação do `LegacyBatchAdapter`?** JCA Bridge vivo contra BATCHPGT.NSN **vs** re-implementação Java pura usada como oráculo.
2. **Estratégia de lock para REQ-CALC-019** — `SELECT FOR UPDATE` no Postgres vs advisory lock vs Redis.
3. **Confirmação PO** sobre migração em bloco `PROGRAMA-SOCIAL.TIPO='A' → aplicaAbonoNatalino=true`.

Estas 3 viram **ADRs candidatas** no Passo 6.

---

## 8. Definição de Pronto (Estágio 2 · Passo 4)

- [x] 5 hipóteses do Estágio 1 avaliadas com scorecard 3-critérios.
- [x] 4 BCs aceitos + 1 Shared Kernel definidos com responsabilidade / dados / interface / eventos.
- [x] Comunicação inter-context tabulada (in-process only — Princípio II).
- [x] Mermaid context map produzido com paleta `#0f172a / #334155 / #e2e8f0`.
- [x] Mapeamento BC ↔ REQ-CALC explícito.
- [x] ACL Strangler Fig isolada num único BC (`Calculo`).
- [ ] **Revisão Técnico Líder** — pendente.
- [ ] **PO sign-off** — pendente Passagem #2 (~15:00).

---

— `@architect` · 2026-05-27
