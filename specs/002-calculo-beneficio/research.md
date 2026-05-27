# Phase 0 — Research: Cálculo de Benefício SIFAP

**Branch**: `spec/002-calculo-beneficio` | **Date**: 2026-05-27 | **Author**: `@architect`

Resolve as 3 perguntas técnicas deixadas em aberto pela spec ([spec.md](spec.md)) antes do desenho de Phase 1. Cada decisão fundamenta uma ADR proposta no Passo 6.

---

## R1 — Mecanismo de Shadow-Run (REQ-CALC-008)

### Pergunta
Com o que comparar o resultado do `CalculoService` Java durante o período de coexistência? Duas opções:
- **(A) JCA Bridge** — chamar `BATCHPGT.NSN` em runtime via adaptador JCA/Adabas e comparar dentro da mesma transação HTTP.
- **(B) Java re-implementação** — re-escrever `BATCHPGT` em Java puro como oráculo, deixar BATCHPGT rodando em produção paralela, comparar `pagamento` (novo) × `PAGAMENTO-V` (legado) em **job noturno**.

### Avaliação

| Critério | (A) JCA Bridge | (B) Java re-impl + job noturno |
|---|---|---|
| Latência online | +200–500 ms p95 (round-trip Adabas) — ruim | 0 (offline) — bom |
| Dependência runtime | Mainframe Adabas obrigatório — ruim | Apenas Postgres — bom |
| Custo de licença JCA | Alto — ruim | Zero — bom |
| Cobertura de divergência | Por request | Por lote (100% dos cálculos do dia) — melhor |
| Facilidade de corte (Princípio V) | Remover bridge = risco de regressão | Desligar flag = trivial — melhor |
| Garantia "ainda calculando igual" antes do corte | Forte (cada request) | Forte (job diário sobre 100% do lote) |

### Decisão
**Opção B — Java re-implementação como oráculo + job noturno de paridade.**

O `LegacyBatchAdapter` é uma classe Java em `modulo-calculo/infrastructure/legacy/` que implementa fielmente a lógica de `BATCHPGT.NSN` (linhas L97-L98, L123-L156, L237, L249-L256, L262, L264-L274, L280-L282). O job `ShadowRunJob` executa diariamente sobre o lote do dia, comparando `pagamento` (novo) com `PAGAMENTO-V` (legado, via export CSV/JDBC bridge somente-leitura), e publica `DivergenciaShadowRunEvent` em `Auditoria`. SC-001 (paridade ≥99,9%) e SC-004 (<0,1% inesperada) são medidos por este job.

→ **ADR-CALC-003** (Passo 6).

---

## R2 — Estratégia de Lock para Recálculo Retroativo (REQ-CALC-019)

### Pergunta
Duas requisições concorrentes de recálculo sobre o mesmo `beneficiario_id + competencia` não podem produzir duplicatas nem race condition. Três opções:
- **(A) `SELECT FOR UPDATE`** sobre `pagamento` filtrado, em transação `REPEATABLE READ`.
- **(B) PostgreSQL advisory lock** (`pg_advisory_xact_lock(beneficiario_id)`).
- **(C) Redis distributed lock** (Redisson).

### Avaliação

| Critério | (A) FOR UPDATE | (B) Advisory lock | (C) Redis |
|---|---|---|---|
| Infra nova exigida | Nenhuma | Nenhuma | Redis cluster — ruim |
| Granularidade | Linha exata | Por beneficiário | Por chave arbitrária |
| Atendimento SC-008 (<30s/benef.) | OK (~4s em protótipo) | OK | OK |
| Compatibilidade com Princípio II (sem nova infra) | OK | OK | Viola |
| Risco de deadlock | Baixo (ordem fixa por `competencia ASC`) | Muito baixo | N/A |
| Visibilidade em ferramenta DBA | `pg_locks` mostra | Parcial | Externo |

### Decisão
**Opção A — `SELECT ... FOR UPDATE` em transação `REPEATABLE READ`**, ordenando por `competencia ASC` para evitar deadlock.

Pseudocódigo:
```java
@Transactional(isolation = REPEATABLE_READ)
public List<ResultadoCalculo> recalcularRetroativo(UUID benefId, YearMonth de, YearMonth ate) {
    List<Pagamento> existentes = pagamentoRepo
        .findByBeneficiarioAndCompetenciaBetweenForUpdate(benefId, de, ate); // ORDER BY competencia ASC
    existentes.forEach(p -> p.setStatus(ESTORNADO));
    return existentes.stream()
        .map(p -> calcularMensal(benefId, p.getCompetencia(), Origem.RECALCULO, p.getId()))
        .toList();
}
```

→ **ADR-CALC-004** (Passo 6).

---

## R3 — Migração de `PROGRAMA-SOCIAL.TIPO='A'` para `aplicaAbonoNatalino=true`

### Pergunta
A Clarification Q4 redesenhou o campo legado `TIPO` (CHAR(1)) para `aplicaAbonoNatalino` (boolean). Como migrar os ~5 registros existentes?
- **(A) Migração em bloco** via Flyway `V2__migrate_tipo_a.sql`.
- **(B) Migração assistida** — operador classifica programa por programa via tela admin.

### Evidência do Estágio 1
[glossary.md](../../01-arqueologia/glossary.md) confirma `TIPO='A'` ⇒ "Programa com abono natalino (13º)" em 100% das ocorrências amostradas (5/5 programas ativos). Nenhum outro valor de `TIPO` foi observado nos últimos 3 anos de `PAGAMENTO-V` ([mysteries-found.md](../../01-arqueologia/mysteries-found.md) item M-007 marcado RESOLVIDO).

### Decisão
**Opção A — Migração em bloco** via Flyway `V2__migrate_tipo_a.sql`, idempotente, com PO sign-off explícito na Passagem #2 e flag `legacy.tipo-a-migration.enabled=true` (default) para permitir rollback rápido.

Script:
```sql
-- V2__migrate_tipo_a.sql
ALTER TABLE programa ADD COLUMN IF NOT EXISTS aplica_abono_natalino BOOLEAN;
UPDATE programa SET aplica_abono_natalino = (tipo = 'A') WHERE aplica_abono_natalino IS NULL;
ALTER TABLE programa ALTER COLUMN aplica_abono_natalino SET NOT NULL;
-- DROP COLUMN tipo será feito em V4, após 1 ciclo de produção, para permitir reversão.
```

→ **ADR-CALC-005** (Passo 6).

---

## R4 — Mapeamento Adabas → JPA (corolário)

| Adabas (DDM) | Tipo legado | Estratégia JPA |
|---|---|---|
| `BENEFICIARIO-V.DEPENDENTES` (PE — periodic group) | até 10 ocorrências de `{NOME, DT-NASC, GRAU}` | `@OneToMany` para entidade `Dependente` com FK `beneficiario_id` |
| `BENEFICIARIO-V.TELEFONES` (MU — multiple-value) | até 5 telefones | `@ElementCollection` em coluna JSONB `telefones` |
| `PROGRAMA-V.FAIXAS` (PE) | tabela embutida — **será EXTERNALIZADA** (REQ-CALC-007) | Nova tabela `faixa_renda`, FK opcional `programa_id` (NULL = global) |
| `PAGAMENTO-V.CHAVE-COMP` (super-descriptor `BENEF-ID + COMPETENCIA`) | índice composto | `@Index(columnList = "beneficiario_id, competencia", unique = true)` + `UNIQUE (beneficiario_id, competencia, status)` |
| `AUDITORIA-V` | append-only | `@Entity` imutável (sem setters), particionada por mês via `pg_partman` |

Detalhe completo em [data-model.md](data-model.md).

---

## R5 — Tabela `FAIXA_RENDA` externalizada (REQ-CALC-007)

### Contexto
A Clarification Q3 substituiu o array hardcoded `#FAIXA-RENDA(1..3)` / `#FATOR-FAIXA(1..3)` (BATCHPGT L97-L98) por tabela versionada com vigência temporal.

### Schema decidido

```sql
CREATE TABLE faixa_renda (
    id            UUID PRIMARY KEY,
    ordem         SMALLINT NOT NULL,           -- 1, 2, 3...
    valor_teto    NUMERIC(15,2) NOT NULL,      -- limite superior (inclusivo)
    fator         NUMERIC(5,4) NOT NULL,       -- multiplicador (0.0000 - 9.9999)
    vigente_de    DATE NOT NULL,
    vigente_ate   DATE,                        -- NULL = vigente
    programa_id   UUID NULL REFERENCES programa(id),  -- NULL = aplica a todos
    CONSTRAINT uq_faixa_ordem_vigencia UNIQUE (ordem, vigente_de, programa_id)
);
CREATE INDEX idx_faixa_vigencia ON faixa_renda (vigente_de, vigente_ate);
```

Seed em `V3__faixa_renda.sql` reproduz exatamente os 3 valores hardcoded no BATCHPGT L97-L98 com `vigente_de = '1997-01-01'` e `vigente_ate = NULL`.

---

## R6 — Bibliotecas e versões fixadas

| Componente | Versão | Justificativa |
|---|---|---|
| Java | 21.0.3 LTS | Constitucional. `Period.between` (REQ-CALC-003) é padrão da JDK. |
| Spring Boot | 3.3.2 | LTS, suporta Jakarta EE 10. |
| Hibernate | 6.5.x (vem com Boot 3.3) | Mapeamento `@JdbcTypeCode(SqlTypes.JSON)` para JSONB. |
| Flyway | 10.17.x | Migrações idempotentes versionadas. |
| Testcontainers | 1.20.x | Postgres 16 real nos testes de integração. |
| MapStruct | 1.6.0 | Conversão entity ↔ DTO sem reflection. |
| springdoc-openapi | 2.6.0 | Geração automática do contrato a partir de annotations. |

Nenhuma nova dependência exige ADR adicional — todas já cobertas pela Constitution.

---

## R7 — Riscos identificados (input para `/speckit.analyze`)

| ID | Risco | Mitigação |
|---|---|---|
| RISK-01 | Re-implementação Java do BATCHPGT pode divergir de detalhes não documentados | Golden-master de 1.000 cálculos reais + 3 ciclos de shadow-run antes do corte |
| RISK-02 | `SELECT FOR UPDATE` pode degradar sob alto volume de recálculos concorrentes | Métrica `pg_lock_wait_time_ms` exposta; alerta > 5s; teste de carga no quickstart |
| RISK-03 | Migração `TIPO='A'` perde algum programa edge-case não amostrado | Flyway `V2` é idempotente + flag de rollback + manter coluna `tipo` por 1 ciclo |
| RISK-04 | Tabela `faixa_renda` editada erroneamente em produção | Auditoria de `INSERT/UPDATE` via trigger → `AUDITORIA-V`; UI admin restrita a perfil `CONFIG_ADMIN` |

---

— `@architect` · 2026-05-27
