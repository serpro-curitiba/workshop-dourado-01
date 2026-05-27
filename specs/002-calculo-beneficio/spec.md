# Feature Specification: Cálculo de Benefício SIFAP

**Feature Branch**: `spec/002-calculo-beneficio`
**Created**: 2026-05-27
**Status**: Clarified (Open Questions resolvidas em 2026-05-27)
**Input**: User description: "Modernizar o cálculo mensal do valor de benefício preservando paridade comportamental com o batch de produção `BATCHPGT.NSN`, incluindo fatores regional, familiar, etário e de renda, com tratamento especial de dezembro (13º + abono natalino) e auditoria por REQ-LEG."

## Clarifications

### Session 2026-05-27

- **Q1 → Fonte canônica do cálculo**: `BATCHPGT.NSN` (é quem efetivamente gera os pagamentos em produção). `CALCBENF.NSN` passa a ser referência secundária; divergências CALCBENF×BATCHPGT são tratadas em shadow-run (REQ-CALC-015) mas o cálculo moderno espelha BATCHPGT. **Impacto**: `source_legacy` de REQ-CALC-001/002/003/004/005/007 atualizado para `BATCHPGT.NSN` com linhas reverificadas.
- **Q2 → Cálculo de idade**: **corrigir** com `Period.between(dataNascimento, hoje).getYears()`. Aceita divergência numérica controlada vs. legado para beneficiários de fronteira (aniversário no mês corrente). Requer ADR específico e evento de auditoria nos casos afetados. **Impacto**: REQ-CALC-003 reescrito; novo SC-007 (cobertura de casos de fronteira).
- **Q3 → Faixas de renda**: **externalizar** para tabela `FAIXA_RENDA` editável por admin, semeada com os 5 valores legados (R$ 300/600/1000/1500/teto + fatores 1.0/0.85/0.70/0.55/0.40). Decisão de atualização de valores fica para política pública. **Impacto**: nova entidade `FaixaRenda`; REQ-CALC-007 reescrito; ADR de tabela parametrizável.
- **Q4 → Tipo de programa para abono**: **renomear no modelo moderno** para `programa.aplicaAbonoNatalino: boolean` (mata MYS-018 via design). Migração: `tipo='A' → aplicaAbonoNatalino=true`, demais `false`. **Impacto**: REQ-CALC-010/011 reescritos; Key Entity `ProgramaSocial` atualizada.
- **Q5 → Beneficiário sem `DATA-NASC` válida**: **rejeitar cálculo** com `422 Unprocessable Entity`, lançar `BeneficiarioInvalidoException`, registrar evento `DADOS_CADASTRAIS_INVALIDOS`. **Impacto**: novo REQ-CALC-018.
- **Q6 → Recálculo retroativo**: **in-scope** — novo endpoint `POST /api/v1/beneficios/{id}/recalcular?desde=YYYY-MM` que estorna pagamentos do período e refaz. Auditoria preserva valores anteriores em `payloadJsonAnterior`. **Impacto**: nova User Story 4 (P2); novo REQ-CALC-019.

## Contexto Legado (resumo)

`BATCHPGT.NSN` (fonte canônica após Q1) executa o ciclo mensal e gera `PAGAMENTO.VLR-BRUTO` para cada beneficiário ativo, multiplicando `VLR-BASE` do programa social por 5 fatores (regional `L123-L156`, familiar `L249-L256`, idade `L264-L274`, renda `DET-FAIXA-RENDA-BATCH @ L262`, reajuste). Fórmula em `L280-L282`. Em dezembro, soma 13º e — quando o programa tem `aplicaAbonoNatalino=true` (ex-`TIPO='A'`) — abono natalino de 15% (lógica histórica preservada de `CALCBENF.NSN#L235-L252`).

**Programa legado canônico:** `BATCHPGT.NSN` (paridade mensal).
**Programa legado de referência:** `CALCBENF.NSN` (paridade dezembro 13º+abono; comparado em shadow-run REQ-CALC-015).
**DDMs legado fonte:** `BENEFICIARIO-V.ddm`, `PROGRAMA-V.ddm`, `PAGAMENTO-V.ddm`, `AUDITORIA-V.ddm`.
**Regras catalogadas:** BR-021 a BR-024, BR-037, BR-129, BR-130, BR-131, BR-132.
**Mistérios endereçados pelas clarifications:** MYS-001 (paridade com BATCHPGT + shadow-run), MYS-011 (corrigido com `Period.between`), MYS-015 (preserva comportamento `F_reg=1.0` silencioso + auditoria), MYS-017 (externalização para tabela `FAIXA_RENDA`), MYS-018 (boolean explícito no modelo).

## User Scenarios & Testing *(mandatory)*

### User Story 1 — Calcular benefício mensal padrão (Priority: P1)

Como **operador SIFAP**, quero que o sistema calcule o valor mensal de benefício de um beneficiário ativo aplicando todos os fatores vigentes (regional, familiar, idade, renda, reajuste), de modo que o pagamento gerado tenha **paridade numérica exata** com o cálculo do `CALCBENF.NSN` legado.

**Why this priority**: é a regra de negócio nuclear da operação SIFAP; sem paridade, 4.2M pagamentos divergem do legado em produção paralela (Strangler Fig). Bloqueia todas as demais histórias.

**Independent Test**: dado um beneficiário do dataset de regressão (snapshot Adabas anonimizado a ser produzido pelo par 5), o cálculo moderno produz o mesmo `VLR-BRUTO` centavo-a-centavo que o `CALCBENF.NSN` para 100% dos casos de janeiro a novembro.

**Acceptance Scenarios**:

1. **Given** beneficiário com `VLR-RENDA-FAM=R$450`, `DEPENDENTES=2`, `IDADE=67`, `COD-REGIAO=15` (MG) e programa com `VLR-BASE=R$300` e `F_REAJ=0,05`, **When** o cálculo de junho é executado, **Then** o `VLR-BRUTO` resultante é determinístico e igual ao valor produzido pelo `CALCBENF.NSN` para o mesmo input.
2. **Given** beneficiário com `VLR-RENDA-FAM` fora das 5 faixas conhecidas (ex.: R$ 12.000), **When** o cálculo é executado, **Then** o sistema aplica o fator da faixa mais alta (0.40) silenciosamente (paridade com legado linha 124) **e** registra evento de auditoria `RENDA_ACIMA_TETO`.
3. **Given** beneficiário com `COD-REGIAO` fora do intervalo 1–25, **When** o cálculo é executado, **Then** o fator regional aplicado é 1.0000 (paridade com BR-024) **e** registra evento de auditoria `REGIAO_DESCONHECIDA`.

---

### User Story 2 — Processar dezembro com 13º e abono natalino (Priority: P1)

Como **operador SIFAP**, quero que o ciclo de dezembro gere automaticamente o pagamento de 13º para todos os beneficiários ativos e adicione abono natalino apenas para programas tipo `A`, de modo que a folha de dezembro corresponda à legada bit a bit.

**Why this priority**: dezembro é o evento financeiro de maior impacto anual; falha aqui é manchete. Não pode ir para Estágio 3 sem cobertura.

**Independent Test**: rodar o cálculo com data fixa `2026-12-15` sobre o dataset de regressão e comparar contra `CALCBENF.NSN` rodado no mesmo dataset; 100% de match em `VLR-BRUTO` e `TIPO-PGTO`.

**Acceptance Scenarios**:

1. **Given** beneficiário ativo em programa qualquer e mês = dezembro, **When** o cálculo é executado, **Then** dois registros de pagamento são criados: um com `TIPO-PGTO='N'` (mensal) e outro com `TIPO-PGTO='D'` (13º), usando a fórmula reduzida `VLR-BASE × F_reg × F_idade` para o 13º (paridade com BR-130).
2. **Given** beneficiário ativo em programa com `TIPO='A'` e mês = dezembro, **When** o cálculo é executado, **Then** o `VLR-BRUTO` mensal recebe acréscimo de 15% de abono natalino (BR-131).
3. **Given** beneficiário ativo em programa com `TIPO ∈ {P,S,outros}` e mês = dezembro, **When** o cálculo é executado, **Then** o abono natalino **não** é aplicado.

---

### User Story 3 — Auditoria de divergência moderno × legado (Priority: P2)

Como **auditor**, quero detectar e registrar automaticamente qualquer divergência entre o cálculo moderno e o cálculo legado (`BATCHPGT.NSN` em modo shadow), de modo que a migração Strangler Fig tenha evidência contínua de paridade e desvios sejam tratados antes de afetar produção.

**Why this priority**: paridade declarada (Q1=B) só é confiável com instrumentação. Sem shadow-run, o flip de tráfego entre legado e moderno vira fé.

**Independent Test**: ativar shadow-run sobre um lote de 1.000 pagamentos por 1 ciclo completo; o relatório de divergência lista cada caso onde moderno ≠ legado com diff de centavos e ramo da fórmula que divergiu.

**Acceptance Scenarios**:

1. **Given** a feature flag `shadow-calc-comparison=on`, **When** o cálculo moderno é executado para um pagamento, **Then** o sistema também invoca o cálculo legado (`BATCHPGT.NSN`) e registra ambos os resultados em `AUDITORIA-V` com `EVENTO='SHADOW_CALC'`.
2. **Given** uma divergência ≥ R$ 0,01 detectada no shadow-run, **When** o lote termina, **Then** o relatório expõe: ID do beneficiário (mascarado), valor moderno, valor legado, diff, e o ramo da fórmula onde divergiram (faixa de renda, fator regional, idade, 13º, abono).
3. **Given** divergência originada por correção de idade (REQ-CALC-003 vs cálculo legado `ANO − ANO-NASC`), **When** o shadow-run identifica a causa, **Then** o evento é classificado como `DIVERGENCIA_ESPERADA_IDADE` e contabilizado separadamente do erro real.

---

### User Story 4 — Recálculo retroativo após correção cadastral (Priority: P2)

Como **operador SIFAP**, quero disparar o recálculo de pagamentos passados quando dados cadastrais de um beneficiário forem corrigidos (data de nascimento, dependentes, renda familiar, região), de modo que o beneficiário receba estornos ou complementos corretos e a auditoria preserve o histórico completo.

**Why this priority**: o legado não recalcula — perdas e excessos viram passivo silencioso. Sistema moderno encerra essa dívida operacional. Não bloqueia P1, mas é diferencial regulatório (LGPD + TCU).

**Independent Test**: corrigir `DATA-NASC` de beneficiário com 3 pagamentos passados e chamar `POST /beneficios/{id}/recalcular?desde=2026-01`; os 3 pagamentos são marcados `ESTORNADO`, 3 novos são gerados com `ORIGEM='RECALCULO'`, e cada um tem evento `BENEFICIO_RECALCULADO` com diff em `payloadJsonAnterior`.

**Acceptance Scenarios**:

1. **Given** beneficiário com pagamentos persistidos de 2026-01 a 2026-05 e `DATA-NASC` corrigida em 2026-05, **When** operador chama `POST /api/v1/beneficios/{id}/recalcular?desde=2026-01`, **Then** o sistema estorna os 5 pagamentos originais (status `ESTORNADO`), gera 5 novos com `ORIGEM='RECALCULO'` e registra 5 eventos `BENEFICIO_RECALCULADO` (1 por mês).
2. **Given** parâmetro `desde` anterior à data de cadastro do beneficiário, **When** o endpoint é chamado, **Then** o sistema responde `400 Bad Request` com mensagem clara, sem alterar dados.
3. **Given** recálculo em andamento para um beneficiário, **When** segunda chamada concorrente acontece, **Then** o sistema responde `409 Conflict` (lock por beneficiário).

---

### Edge Cases

- **Beneficiário sem `DATA-NASC` válida** (nulo, `0001-01-01` ou data futura): rejeitado com `422` (REQ-CALC-018) — resolvido em Q5.
- **Mudança de faixa etária durante o mês**: corrigido via `Period.between` (REQ-CALC-003) — gera divergência controlada vs. legado, registrada como `DIVERGENCIA_ESPERADA_IDADE` no shadow-run — resolvido em Q2.
- **Beneficiário em programa com `VLR-BASE ≤ 0`**: legado não valida; sistema moderno recusa com `422` e evento `PROGRAMA_INVALIDO` (REQ-CALC-018 estendido).
- **Dependentes > 30**: BR-023 não tem teto; F_fam diverge para fora da escala tabulada (MYS-016). Comportamento preservado mas evento `DEPENDENTES_ALTO` é registrado quando N > 20 (instrumentação GREENFIELD).
- **Programa com `aplicaAbonoNatalino=true` mas mês ≠ dezembro**: abono não dispara — controlado por REQ-CALC-010 (condição AND).
- **Recálculo retroativo**: in-scope via REQ-CALC-019 — resolvido em Q6.
- **Tabela `FAIXA_RENDA` vazia ou com gaps**: cálculo falha rápido com `500` + evento `CONFIGURACAO_AUSENTE`; deploy é gated por seed migration.

## Requirements *(mandatory)*

> Notação EARS. Todo requisito carrega `source_legacy:` apontando para arquivo legado ou `[GREENFIELD]` com justificativa (constituição §I).

### Functional Requirements

- **REQ-CALC-001** *(ubiquitous)*: O SIFAP deve calcular `VLR-BRUTO` mensal usando a fórmula `VLR-BASE × F_reg × F_fam × F_rnd × F_idade × (1 + F_reaj)`, aplicando a multiplicação na ordem exata para preservar o truncamento `*100/100` do legado.
  - `source_legacy: 01-arqueologia/legado-sifap/natural-programs/BATCHPGT.NSN#L280-L282`
  - `business_rule: BR-021`
- **REQ-CALC-002** *(ubiquitous)*: O SIFAP deve aplicar o fator de idade `F_idade` conforme tabela: idade ≥ 65 → 1.1500; ≥ 60 → 1.1000; < 18 → 1.0500; demais → 1.0000.
  - `source_legacy: 01-arqueologia/legado-sifap/natural-programs/BATCHPGT.NSN#L264-L274`
  - `business_rule: BR-022`
- **REQ-CALC-003** *(ubiquitous)*: O SIFAP deve calcular idade usando `Period.between(dataNascimento, dataReferenciaCalculo).getYears()` (precisão dia/mês), divergindo intencionalmente do legado `BATCHPGT.NSN#L237` (`#IDADE = #ANO − #ANO-NASC`). Casos de fronteira (transição de faixa etária no mês corrente) são registrados como `DIVERGENCIA_ESPERADA_IDADE` no shadow-run.
  - `source_legacy: [GREENFIELD] correção intencional de MYS-011 — divergência justificada por ADR-CALC-002 (a ser criado no /speckit.plan)`
  - `business_rule: BR-022 (corrigido)`
- **REQ-CALC-004** *(ubiquitous)*: O SIFAP deve aplicar o fator familiar `F_fam` conforme: 0 dep → 1.0; 1–2 → `1 + (N × 0.05)`; 3–4 → `1.10 + ((N−2) × 0.03)`; ≥ 5 → `1.16 + ((N−4) × 0.02)`. Sem teto superior.
  - `source_legacy: 01-arqueologia/legado-sifap/natural-programs/BATCHPGT.NSN#L249-L256`
  - `business_rule: BR-023`
- **REQ-CALC-005** *(ubiquitous)*: O SIFAP deve aplicar o fator regional `F_reg` lendo a tabela `#TAB-REG(27)` por `COD-REGIAO` (valores de 1.0300 a 1.4000; ES = 1.0000; posições 26–27 reservadas). A tabela é semeada via migration a partir dos valores hardcoded do legado.
  - `source_legacy: 01-arqueologia/legado-sifap/natural-programs/BATCHPGT.NSN#L123-L156`
  - `business_rule: BR-024`
- **REQ-CALC-006** *(unwanted)*: Se `COD-REGIAO` estiver fora do intervalo 1–25, o SIFAP deve aplicar `F_reg = 1.0000` silenciosamente **e** registrar evento `REGIAO_DESCONHECIDA` em `AUDITORIA-V`.
  - `source_legacy: 01-arqueologia/legado-sifap/natural-programs/BATCHPGT.NSN#L123-L156`
  - `business_rule: BR-024 / MYS-015`
- **REQ-CALC-007** *(ubiquitous)*: O SIFAP deve aplicar o fator de renda `F_rnd` consultando a tabela `FAIXA_RENDA` (entidade editável por admin), semeada com os 5 valores legados: `≤ R$ 300 → 1.0`; `≤ 600 → 0.85`; `≤ 1000 → 0.70`; `≤ 1500 → 0.55`; `> 1500 → 0.40`. Mudanças em valores ou número de faixas exigem nova migration + ADR de impacto.
  - `source_legacy: 01-arqueologia/legado-sifap/natural-programs/BATCHPGT.NSN#L262 (PERFORM DET-FAIXA-RENDA-BATCH) — valores semeados a partir de #FAIXA-RENDA/#FATOR-FAIXA (L97-L98)`
  - `business_rule: BR-129 (externalizada de hardcoded para tabela)`
- **REQ-CALC-008** *(event-driven)*: Quando um beneficiário com `VLR-RENDA-FAM > R$ 1500` tiver seu benefício calculado, o SIFAP deve registrar evento `RENDA_ACIMA_TETO` em `AUDITORIA-V` com o valor de renda mascarado.
  - `source_legacy: [GREENFIELD] instrumentação para resolver MYS-017 (legado falha silenciosa)`
- **REQ-CALC-009** *(event-driven)*: Quando o mês do ciclo for dezembro, o SIFAP deve gerar um registro adicional de pagamento com `TIPO-PGTO='D'` (13º), calculado como `VLR-BASE × F_reg × F_idade` (sem `F_fam`, sem `F_rnd`).
  - `source_legacy: 01-arqueologia/legado-sifap/natural-programs/CALCBENF.NSN#L235-L242`
  - `business_rule: BR-130`
- **REQ-CALC-010** *(complex)*: Quando o mês for dezembro **e** `programaSocial.aplicaAbonoNatalino = true`, o SIFAP deve adicionar 15% de abono natalino sobre o `VLR-BRUTO` mensal.
  - `source_legacy: 01-arqueologia/legado-sifap/natural-programs/CALCBENF.NSN#L245-L252 (lógica histórica; campo TIPO='A' renomeado para boolean aplicaAbonoNatalino — ver Clarifications Q4)`
  - `business_rule: BR-131 (campo redesenhado)`
- **REQ-CALC-011** *(unwanted)*: O SIFAP não deve aplicar o abono natalino quando `programaSocial.aplicaAbonoNatalino = false`, independentemente de qualquer outro atributo do programa.
  - `source_legacy: 01-arqueologia/legado-sifap/natural-programs/CALCBENF.NSN#L245-L252`
  - `business_rule: BR-131`
- **REQ-CALC-012** *(unwanted)*: O SIFAP não deve permitir cálculo de benefício para beneficiários com status `INACTIVE`, `CANCELLED` ou `SUSPENDED`.
  - `source_legacy: 01-arqueologia/legado-sifap/natural-programs/CALCBENF.NSN#L160-L175`
  - `business_rule: derivado de filtro FIND BENEFICIARIO-V WITH STATUS='A'`
- **REQ-CALC-013** *(event-driven)*: Quando um benefício for calculado com sucesso, o SIFAP deve registrar evento `BENEFICIO_CALCULADO` em `AUDITORIA-V` com timestamp UTC, REQ-IDs aplicados e estado anterior/posterior em JSON.
  - `source_legacy: [GREENFIELD] preserva intenção do BR-111 do legado com formato moderno`
- **REQ-CALC-014** *(unwanted)*: O SIFAP não deve permitir DELETE de registros em `AUDITORIA-V` (preservação de BR-111, princípio constitucional IV).
  - `source_legacy: [GREENFIELD] reforço de imutabilidade — legado não bloqueava no nível de aplicação`
- **REQ-CALC-015** *(state-driven)*: Enquanto a feature flag `shadow-calc-comparison` estiver ativa, o SIFAP deve executar o cálculo legado em paralelo e registrar evento `SHADOW_CALC` em `AUDITORIA-V` contendo `vlr_moderno`, `vlr_legado` e `ramo_divergente` quando `|vlr_moderno − vlr_legado| ≥ R$ 0,01`.
  - `source_legacy: [GREENFIELD] instrumentação Strangler Fig para resolver MYS-001`
- **REQ-CALC-016** *(ubiquitous)*: O SIFAP deve persistir todos os valores monetários como `NUMERIC(15,2)` em PostgreSQL e usar `BigDecimal` com `RoundingMode.DOWN` (truncamento) em Java, replicando o comportamento `*100/100` do Natural.
  - `source_legacy: 01-arqueologia/legado-sifap/natural-programs/CALCBENF.NSN#L220-L226`
  - `business_rule: BR-021 / REQ-LEG-05`
- **REQ-CALC-017** *(event-driven)*: Quando um operador chamar `POST /api/v1/beneficios/{beneficiarioId}/calcular` com `competencia` (YYYY-MM) no corpo, o SIFAP deve retornar `201 Created` com o `Pagamento` criado ou `409 Conflict` se já existir pagamento para a competência.
  - `source_legacy: [GREENFIELD] superfície REST não existe no legado (acesso era via mapa 3270)`
- **REQ-CALC-018** *(unwanted)*: Se um beneficiário tiver `dataNascimento` nula, no valor sentinela `0001-01-01`, ou posterior à data de referência do cálculo, o SIFAP deve recusar o cálculo retornando `422 Unprocessable Entity`, lançando `BeneficiarioInvalidoException` e registrando evento `DADOS_CADASTRAIS_INVALIDOS` em `AUDITORIA-V`. A mesma regra vale para `programaSocial.vlrBase ≤ 0` (evento `PROGRAMA_INVALIDO`).
  - `source_legacy: [GREENFIELD] validação ausente no legado — risco regulatório identificado em Q5`
  - `business_rule: GREENFIELD`
- **REQ-CALC-019** *(event-driven)*: Quando um operador chamar `POST /api/v1/beneficios/{beneficiarioId}/recalcular?desde=YYYY-MM`, o SIFAP deve, em transação única e protegido por lock pessimista por beneficiário: (a) marcar pagamentos existentes do período como `status='ESTORNADO'` preservando os valores originais; (b) gerar novos pagamentos com `origem='RECALCULO'` e `paymentRetroativoOf=<id_estornado>`; (c) registrar 1 evento `BENEFICIO_RECALCULADO` por pagamento contendo `payloadJsonAnterior` e `payloadJsonPosterior`. Responder `400` se `desde` < data de cadastro, `409` se já houver recálculo em andamento para o mesmo beneficiário.
  - `source_legacy: [GREENFIELD] capacidade ausente no legado — passivo silencioso de correções cadastrais, decidido em Q6`
  - `business_rule: GREENFIELD`

### Key Entities *(include if feature involves data)*

- **Beneficiario** — pessoa cadastrada no programa social. Atributos relevantes: `id`, `cpf` (mascarado em logs), `dataNascimento` (obrigatória após REQ-CALC-018), `dependentes`, `vlrRendaFamiliar`, `codRegiao`, `status` (ACTIVE/INACTIVE/CANCELLED/SUSPENDED). Origem legada: `BENEFICIARIO-V.ddm`.
- **ProgramaSocial** — programa que o beneficiário participa. Atributos: `id`, `nome`, `vlrBase` (> 0 obrigatório), `aplicaAbonoNatalino: boolean` (mata MYS-018 — migração: `TIPO='A' → true`, demais `false`), `fatorReajuste`. Origem legada: `PROGRAMA-V.ddm`.
- **FaixaRenda** *(novo — Q3)* — faixa parametrizada para cálculo de `F_rnd`. Atributos: `id`, `ordem` (1..N), `valorTeto` (inclusivo), `fator` (decimal 0.0000–1.0000), `vigenteDe`, `vigenteAte`. Origem: semeada via migration a partir de `BATCHPGT.NSN` `#FAIXA-RENDA/#FATOR-FAIXA`. Constraint: cobertura completa do domínio `0..∞` sem gaps.
- **Pagamento** — registro mensal de benefício calculado. Atributos: `id`, `beneficiarioId`, `competencia` (YYYY-MM), `vlrBruto`, `tipoPgto` (`N` mensal / `D` décimo terceiro), `status` (`ATIVO` / `ESTORNADO`), `origem` (`MENSAL` / `RECALCULO`), `pagamentoRetroativoOf` (FK opcional para o estornado), `dataCalculo`. Origem legada: `PAGAMENTO-V.ddm` (hub de risco — 18 acessos por 8 programas legados).
- **EventoAuditoria** — registro imutável de eventos de cálculo. Atributos: `id`, `tipo` (BENEFICIO_CALCULADO / BENEFICIO_RECALCULADO / RENDA_ACIMA_TETO / REGIAO_DESCONHECIDA / DADOS_CADASTRAIS_INVALIDOS / PROGRAMA_INVALIDO / SHADOW_CALC / DIVERGENCIA_ESPERADA_IDADE / DEPENDENTES_ALTO / CONFIGURACAO_AUSENTE), `entidadeId`, `timestampUtc`, `payloadJsonAnterior`, `payloadJsonPosterior`, `reqIds`. Origem legada: `AUDITORIA-V.ddm`.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Paridade numérica 100% (centavo-a-centavo) com `BATCHPGT.NSN` em dataset de regressão de ≥ 10.000 beneficiários cobrindo todas as faixas de renda, idade e regiões, **excluídos** os casos de fronteira etária classificados como `DIVERGENCIA_ESPERADA_IDADE` (REQ-CALC-003).
- **SC-002**: Cálculo individual responde em p95 < 150 ms (excluindo I/O de auditoria); lote de 100k beneficiários completa em < 10 minutos.
- **SC-003**: Cobertura de teste ≥ 95% de linhas em `BenefitCalculationService` com pelo menos 1 teste por REQ-CALC-NNN citando o REQ-ID em `@DisplayName`.
- **SC-004**: Shadow-run de 1 ciclo completo (≥ 1.000 pagamentos) produz relatório de divergência com taxa de divergência inesperada (excluindo `DIVERGENCIA_ESPERADA_IDADE`) < 0,1% — caso contrário, paridade é considerada não atingida e merge para `main` é bloqueado.
- **SC-005**: Zero CPFs ou valores de benefício não-mascarados em logs estruturados (verificado por linter dedicado no CI).
- **SC-006**: Zero secrets em qualquer artefato do PR (verificado por `gitleaks` no CI).
- **SC-007** *(novo — Q2)*: 100% dos beneficiários cujo aniversário cai no mês de referência do cálculo são identificados e contabilizados no relatório de fronteira etária (instrumentação para validar magnitude do impacto de REQ-CALC-003).
- **SC-008** *(novo — Q6)*: Recálculo retroativo de 1 ano de pagamentos para 100 beneficiários completa em < 30 segundos por beneficiário (p95), com 0 eventos perdidos em `AUDITORIA-V` validado por reconciliação.

## Assumptions

- O dataset de regressão (snapshot Adabas anonimizado) estará disponível antes do início do Estágio 3 — responsável: par 5 (QA + DBA). Sem ele, SC-001 não é verificável.
- A coexistência Strangler Fig usa o **PostgreSQL moderno como source-of-truth** para novos cálculos; o Adabas legado permanece online em modo somente-leitura durante a janela de migração.
- O endpoint REST é consumido inicialmente por um job batch interno (`@Scheduled`), não por UI; a UI Next.js virá em feature posterior.
- A migração `PROGRAMA.TIPO='A' → aplicaAbonoNatalino=true` é validada pelo PO no sign-off de `scope-decisions.md` — assunção: hoje só `TIPO='A'` recebe abono.
- Reajustes anuais (`F_REAJ`) são definidos no cadastro do programa e não recalculados pelo cálculo de benefício.
- O cálculo opera **um beneficiário por chamada**; a orquestração de lote (próxima spec) consome este endpoint em paralelo.
- O shadow-run executa o legado via JCA bridge ou re-implementação Java do BATCHPGT — decisão técnica fica para `/speckit.plan` (impacta ADR de Strangler Fig).

## Dependencies & Out of Scope

**Dependências de outras specs (futuras):**
- `spec/003-geracao-ciclo-pagamento` consumirá este cálculo para popular o batch de pagamentos do mês.
- `spec/004-calculo-descontos` aplicará BR-037/132 sobre o `VLR-BRUTO` produzido aqui.

**Out of scope desta spec:**
- Cálculo de descontos (BR-037 a BR-044) — spec dedicada
- Geração de arquivo CNAB (BATCHCON)
- Telas de operador no frontend Next.js
- Migração de dados históricos do Adabas para PostgreSQL

## Open Questions

_Todas as questões originais foram resolvidas em **Clarifications session 2026-05-27** (ver topo do documento). Novas questões emergidas das decisões:_

1. **[para `/speckit.plan`]** Implementação do shadow-run: JCA bridge para o BATCHPGT rodando em produção, ou re-implementação Java do BATCHPGT como `LegacyCalculationService`? Trade-off: fidelidade vs. complexidade operacional.
2. **[para `/speckit.plan`]** Estratégia de lock no REQ-CALC-019: pessimista no banco (`SELECT FOR UPDATE`) ou distribuído (Redis/PostgreSQL advisory lock)?
3. **[para PO no sign-off]** Confirmar que **todos** os programas com `TIPO='A'` no Adabas legado devem migrar para `aplicaAbonoNatalino=true` — sem exceções.

## Traceability Matrix

| REQ-CALC | Business Rule | Source legacy (file#line) | Status |
|---|---|---|---|
| 001 | BR-021 | BATCHPGT.NSN#L280-L282 | ✅ |
| 002 | BR-022 | BATCHPGT.NSN#L264-L274 | ✅ |
| 003 | BR-022 (corrigido) | [GREENFIELD] correção MYS-011 | ✅ (ADR-CALC-002 pendente) |
| 004 | BR-023 | BATCHPGT.NSN#L249-L256 | ✅ |
| 005 | BR-024 | BATCHPGT.NSN#L123-L156 | ✅ |
| 006 | BR-024 / MYS-015 | BATCHPGT.NSN#L123-L156 | ✅ |
| 007 | BR-129 (externalizada) | BATCHPGT.NSN#L97-L98, L262 + tabela `FAIXA_RENDA` | ✅ |
| 008 | [GREENFIELD] | — | ✅ |
| 009 | BR-130 | CALCBENF.NSN#L235-L242 | ✅ |
| 010 | BR-131 (redesenhada) | CALCBENF.NSN#L245-L252 (lógica) + `aplicaAbonoNatalino` | ✅ |
| 011 | BR-131 | CALCBENF.NSN#L245-L252 | ✅ |
| 012 | derivado | CALCBENF.NSN#L160-L175 | ✅ |
| 013 | [GREENFIELD] | — | ✅ |
| 014 | [GREENFIELD] | — | ✅ |
| 015 | [GREENFIELD] | — | ✅ |
| 016 | BR-021 / REQ-LEG-05 | BATCHPGT.NSN#L280-L282 | ✅ |
| 017 | [GREENFIELD] | — | ✅ |
| 018 | [GREENFIELD] (Q5) | — | ✅ |
| 019 | [GREENFIELD] (Q6) | — | ✅ |

**Cobertura**: 19 REQ-CALC · 10 ancorados em BATCHPGT.NSN · 4 em CALCBENF.NSN (dezembro + status) · 8 GREENFIELD justificados · 5 mistérios endereçados · 0 itens `⚠️ clarify` pendentes · 4 User Stories priorizadas · 3 perguntas novas direcionadas a `/speckit.plan`.
