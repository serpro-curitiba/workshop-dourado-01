# ADR-CALC-005: Migração em Bloco de `PROGRAMA.TIPO='A'` para `aplicaAbonoNatalino=true`

**Data**: 2026-05-27
**Status**: Proposta (aguarda PO sign-off na Passagem #2)
**Decisores**: `@architect` (relator), Product Owner, DBA, Tech Writer
**REQ relacionado**: REQ-CALC-010, REQ-CALC-011 (via Clarification Q4)

## Contexto

A Clarification Q4 do `/speckit.clarify` substituiu o campo legado `PROGRAMA-V.TIPO` (CHAR(1)) por um booleano de domínio explícito `aplicaAbonoNatalino`:

| Legado | Moderno |
|---|---|
| `TIPO CHAR(1)` com valor `'A'` significando "tem abono natalino" e `' '`/`'N'`/outros significando "não tem" | `aplica_abono_natalino BOOLEAN NOT NULL` |

A motivação foi explícita: códigos mágicos de 1 caractere violam o princípio de **expressividade do domínio** (modular-monolith.instructions.md). Programas reais ativos hoje são 5 — todos com `TIPO='A'` segundo amostragem em [glossary.md](../../01-arqueologia/glossary.md), e o mistério [M-007](../../01-arqueologia/mysteries-found.md) (estado original: "o que significa TIPO?") foi RESOLVIDO no Estágio 1.

Restrições:
- A migração deve ser **idempotente** (Princípio: scripts Flyway nunca falham em re-execução).
- Deve ser **reversível** por pelo menos 1 ciclo de produção (defesa contra descoberta tardia de programa com `TIPO ≠ 'A'`).
- Não pode parar o sistema legado durante o corte (Princípio V — coexistência).
- PO deve assinar antes do deploy em stage.

## Opções Consideradas

### Opção 1: Migração em bloco via Flyway `V2__migrate_tipo_a.sql`

- **Descrição**: Script SQL adiciona coluna `aplica_abono_natalino`, executa `UPDATE programa SET aplica_abono_natalino = (tipo = 'A')`, torna `NOT NULL`. Coluna legada `tipo` permanece por 1 ciclo (~30 dias) para rollback. Em `V4` futura, a coluna é removida após PO confirmar paridade.
- **Vantagens**:
  - Determinístico, auditável, versionado.
  - Idempotente (`IF NOT EXISTS`, `WHERE aplica_abono_natalino IS NULL`).
  - Reversível enquanto coluna `tipo` existir.
  - Zero intervenção manual.

- **Desvantagens**:
  - Se houver um programa com `TIPO ≠ 'A'` não amostrado, ele será migrado para `false` silenciosamente.

### Opção 2: Migração assistida via tela admin

- **Descrição**: Tela do `Programas` lista todos os programas e exige operador classificar individualmente. Bloqueia o sistema novo até 100% classificado.
- **Vantagens**: Decisão humana explícita para cada caso; documenta racional caso a caso.
- **Desvantagens**:
  - Atraso operacional sem ganho de qualidade — PO já confirmou que **todos os ativos** são `TIPO='A'`.
  - Bloqueia entrega.
  - Exige tela que não está no escopo da feature 002.

### Opção 3: Dual-write durante coexistência

- **Descrição**: Manter `tipo` e `aplica_abono_natalino` sincronizadas via trigger PostgreSQL durante a coexistência.
- **Vantagens**: Rollback nunca perde dados; legado continua escrevendo `tipo` se reativado.
- **Desvantagens**:
  - Trigger acopla schemas legado e moderno — viola Princípio V (corte deveria ser limpo).
  - Complexidade desnecessária para 5 registros.
  - Risco de drift se trigger falhar.

## Decisão

**Decidimos adotar a Opção 1: migração em bloco via Flyway `V2__migrate_tipo_a.sql`, mantendo a coluna `tipo` por 1 ciclo de produção (~30 dias) para rollback, com remoção definitiva em `V4__drop_tipo.sql` após sign-off explícito do PO.**

**Pré-requisito de deploy:** PO assina checklist na Passagem #2 confirmando:
- [ ] Lista dos 5 programas ativos foi revisada.
- [ ] Nenhum programa tem `TIPO ≠ 'A'` em produção.
- [ ] Plano de comunicação (caso surja edge case) está pronto.

## Justificativa

- **Evidência empírica.** 100% dos programas ativos amostrados têm `TIPO='A'`. Migração assistida não agregaria informação nova.
- **Reversibilidade preservada.** Coluna `tipo` permanece por 1 ciclo — se aparecer caso anômalo, basta `UPDATE programa SET aplica_abono_natalino = false WHERE id = ?` + flag de feature `legacy.tipo-a-migration.enabled=false` para reverter o comportamento de cálculo no BC `Calculo`.
- **Princípio V respeitado.** Coexistência permanece: o legado pode escrever `tipo`, o trigger NÃO existe, e o reload do BC `Calculo` é controlado por flag.
- **Princípio de domínio expressivo.** Booleano nominal substitui código mágico, alinhado com [modular-monolith.instructions.md](../../.github/instructions/modular-monolith.instructions.md).
- **Auditável.** Script versionado + ADR + sign-off PO = trilha completa para TCU.

## Consequências

### Positivas

- API e código de domínio passam a usar `aplicaAbonoNatalino` (boolean), eliminando comparação mágica `tipo == 'A'`.
- Schema mais documentado (nome do campo descreve a semântica).
- Migração executada em ~10ms (5 linhas).

### Negativas

- **Coluna `tipo` permanece "morta" por 1 ciclo** — mitigar com comentário SQL `COMMENT ON COLUMN programa.tipo IS 'DEPRECATED — substituído por aplica_abono_natalino (ADR-CALC-005). Remover em V4.'`.
- **Risco de regressão se PO descobrir programa com `TIPO ≠ 'A'` após o corte** — mitigar com auditoria em `EventoAuditoria` (tipo `PROGRAMA_INVALIDO`) para qualquer programa carregado com `aplicaAbonoNatalino` ambíguo nos primeiros 30 dias.

### Riscos

- **Programa inativo é reativado e tinha `TIPO ≠ 'A'` original.** Mitigação: ao reativar, UI obriga preencher `aplicaAbonoNatalino` explicitamente (não usa default).
- **Operador altera erroneamente via UI admin.** Mitigação: alteração de `aplicaAbonoNatalino` exige permissão `CONFIG_ADMIN` + publica `ParametroAlteradoEvent` em auditoria.

## Referências

- [spec.md REQ-CALC-010, REQ-CALC-011, Clarification Q4](../../specs/002-calculo-beneficio/spec.md)
- [research.md R3](../../specs/002-calculo-beneficio/research.md)
- [data-model.md §2.2 ProgramaSocial](../../specs/002-calculo-beneficio/data-model.md)
- [glossary.md](../../01-arqueologia/glossary.md) — termo `TIPO`
- [mysteries-found.md M-007](../../01-arqueologia/mysteries-found.md) (RESOLVIDO)
- Constitution §Princípio V
- [modular-monolith.instructions.md](../../.github/instructions/modular-monolith.instructions.md)
