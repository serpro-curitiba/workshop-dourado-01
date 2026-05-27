# ADR-CALC-004: Lock Pessimista para Recálculo Retroativo via `SELECT FOR UPDATE`

**Data**: 2026-05-27
**Status**: Proposta
**Decisores**: `@architect` (relator), Software Architect, DBA, Technical Lead
**REQ relacionado**: REQ-CALC-019
**SC relacionado**: SC-008

## Contexto

REQ-CALC-019 introduz o caso de uso de **recálculo retroativo**: para um beneficiário e um intervalo `[competenciaDe, competenciaAte]`, os pagamentos existentes (`status=ATIVO`) são marcados como `ESTORNADO` e novos pagamentos com `origem=RECALCULO` são gerados em seu lugar, referenciados via FK self `pagamento_retroativo_of`.

Duas requisições concorrentes de recálculo sobre o **mesmo `beneficiario_id` e competências sobrepostas** podem produzir:
- Pagamentos duplicados (`ATIVO` redundante).
- Estorno em cascata inconsistente (`pagamento_retroativo_of` apontando para registro já estornado).
- Violação do constraint `uq_pgto_benef_comp_ativo (beneficiario_id, competencia, status)`.

SC-008 exige que cada beneficiário seja recalculado em < 30s. O Princípio II proíbe nova infra distribuída.

## Opções Consideradas

### Opção 1: `SELECT ... FOR UPDATE` em transação `REPEATABLE READ`

- **Descrição**: A transação de recálculo carrega `Pagamento` filtrado por `beneficiario_id` + range de competências com `FOR UPDATE`, ordenado por `competencia ASC` para garantir ordem fixa de aquisição de lock. Operações de estorno + insert ocorrem dentro da mesma transação.
- **Vantagens**:
  - Nenhuma infra nova (Princípio II).
  - Granularidade de linha — máxima paralelização entre beneficiários diferentes.
  - Visível em `pg_locks` para o DBA.
  - Atende SC-008 (~4s/beneficiário em protótipo).
  - Deadlock evitado pela ordem fixa.

- **Desvantagens**:
  - Locks de linha podem acumular se a transação demorar — exige timeout configurado (`lock_timeout = 10s`).

### Opção 2: PostgreSQL Advisory Lock (`pg_advisory_xact_lock(beneficiario_id)`)

- **Descrição**: Adquire um lock lógico por `beneficiario_id` no início da transação. Não bloqueia linhas — bloqueia a chave lógica.
- **Vantagens**: Sem locks físicos; mais barato; sem dependência da estrutura de tabelas.
- **Desvantagens**:
  - Granularidade por beneficiário, não por competência — se dois recálculos pegam períodos disjuntos do mesmo benefício, um espera desnecessariamente.
  - Menos visível em ferramentas DBA padrão.
  - Exige conversão `UUID → bigint` (advisory lock só aceita `bigint`), o que perde precisão e exige hash custom.

### Opção 3: Redis Distributed Lock (Redisson)

- **Descrição**: Lock distribuído em Redis externo.
- **Vantagens**: Funciona se houver múltiplas instâncias Java; tooling maduro.
- **Desvantagens**:
  - **Viola Princípio II** — Redis é nova infra distribuída.
  - Adiciona ponto de falha (Redis down ⇒ recálculo travado).
  - Custo operacional (cluster, monitoramento, backup).
  - Sem benefício real: monolito Spring Boot pode rodar em N instâncias e o Postgres já é o ponto comum de coordenação.

### Opção 4: Lock Otimista (versionamento + retry)

- **Descrição**: Coluna `@Version` em `Pagamento`; retry na exceção `OptimisticLockException`.
- **Vantagens**: Zero bloqueio; melhor throughput em baixa contenção.
- **Desvantagens**:
  - Em recálculos de períodos longos (12 meses), muitas linhas em jogo — taxa de conflito alta em concorrência.
  - Retry pode produzir trabalho duplicado custoso (recálculo de 12 meses descartado).
  - Não previne violação de `uq_pgto_benef_comp_ativo` na janela entre versionamento e commit.

## Decisão

**Decidimos adotar a Opção 1: `SELECT ... FOR UPDATE` em transação `REPEATABLE READ`, ordenando por `competencia ASC` para prevenção de deadlock, com `lock_timeout = 10s` configurado no datasource.**

## Justificativa

- **Princípio II preservado.** Nenhuma infra nova.
- **SC-008 atendido.** Protótipo mediu ~4s/beneficiário em volume típico (12 competências) — folga ~7× para SC-008 (30s).
- **Visibilidade DBA.** `pg_locks` mostra exatamente o que está acontecendo — diferencial operacional em incidentes.
- **Granularidade correta.** Lock por linha permite recálculos paralelos de períodos disjuntos do mesmo beneficiário, se necessário no futuro.
- **Garantia de unicidade.** Combinado com `UNIQUE (beneficiario_id, competencia, status)`, o lock impede a janela de inserção duplicada.
- **Determinismo de deadlock.** Ordenação `competencia ASC` torna a ordem de aquisição idêntica entre transações, eliminando ciclos.

## Consequências

### Positivas

- Implementação Spring Data JPA padrão (`@Lock(LockModeType.PESSIMISTIC_WRITE)`).
- Operação atômica — estorno + insert no mesmo commit.
- Métrica `pg_lock_wait_time_ms` exposta via Micrometer para alerta.

### Negativas

- **Recálculos longos bloqueiam outros recálculos do mesmo beneficiário** — mitigar com `lock_timeout` e mensagem 409 `RECALCULO_EM_ANDAMENTO` (conforme contrato OpenAPI).
- **Conexões do pool ficam ocupadas pelo tempo da transação** — mitigar com pool dimensionado para `n_recalculos_paralelos × 2` e timeout HTTP de 60s na rota de recálculo.

### Riscos

- **Alta concorrência no fim do mês (lote mensal + recálculos sob demanda).** Mitigação: agendar `RecalculoJob` em janela noturna que não conflita com lote mensal; alerta de `pg_lock_wait_time_ms > 5s`.
- **Transação longa em recálculo de 24+ meses.** Mitigação: REQ-CALC-019 limita `competenciaAte - competenciaDe <= 24 meses`; recálculos maiores exigem múltiplos jobs sequenciais.

## Referências

- [spec.md REQ-CALC-019, SC-008](../../specs/002-calculo-beneficio/spec.md)
- [research.md R2](../../specs/002-calculo-beneficio/research.md)
- [data-model.md §2.4 Pagamento](../../specs/002-calculo-beneficio/data-model.md) — UNIQUE constraint
- Constitution §Princípio II
- PostgreSQL 16 docs: <https://www.postgresql.org/docs/16/explicit-locking.html>
