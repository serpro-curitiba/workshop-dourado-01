# Feature Specification: Pagamento Mensal de Benefícios Sociais

**Feature Branch**: `spec/001-sifap-pagamento-mensal`

**Created**: 2026-05-27

**Status**: Draft

**Input**: User description: "Modernizar o cálculo e a geração da folha mensal de pagamento de benefícios sociais do SIFAP — substituindo BATCHPGT + CALCBENF + CALCDSCT — com idempotência por `CPF + COMPETENCIA`, descontos progressivos consolidados, abono natalino em dezembro, mascaramento de PII e auditoria abrangente."

---

## Clarifications

### Session 2026-05-27

- Q: FR-015 — Triângulo do Desconto (MYS-021): qual das três regras é a verdade para contribuição social? → A: Decisão diferida ao PO/jurídico — alíquota modelada como estratégia plugável; FR-015 fica condicionado a ADR pendente; testes A/B contra produção decidem.
- Q: FR-008 — Valor do abono natalino (MYS-017, R$ 50,00 hardcoded desde 1997): manter, reajustar ou tornar configurável? → A: Configurável (parâmetro de sistema), com default `R$ 50,00` no go-live para preservar paridade com o legado; PO reajusta sem deploy.
- Q: FR-012 — Tipo de desconto `'C'` fantasma em `CALCDSCT` (MYS-023, sem case no `DECIDE`): incluir, remover ou parquear? → A: Parquear — aceitar registros existentes marcados como `PENDENTE_CLASSIFICACAO`, **bloquear** o pagamento individual do beneficiário até reclassificação manual; gera tarefa de migração de dados para investigar população real em produção.
- Q: FR-006 — Programa social suspenso (A4 / MYS-019, legado paga mesmo assim): preservar paridade ou evoluir? → A: Evoluir — bloquear fechamento em lote **e** cálculo individual quando `STATUS != 'ATIVO'`, com código de erro estável `PROGRAMA_SUSPENSO` (ou `PROGRAMA_ENCERRADO`); evolução promovida de Assumption A4 para FR formal.
- Q: Líquido negativo (A5 / MYS-024, CDC-12, judicial > bruto): preservar paridade legado ou evoluir? → A: Evoluir — aplicar **floor em zero** no valor líquido pago e registrar `desconto_nao_absorvido` em campo separado do pagamento para auditoria e política futura de acúmulo (ADR pendente). Substitui A5 e adiciona FR-023.

---

## Contexto Legado

Esta feature substitui o miolo do legado SIFAP (Natural/Adabas, 29 anos em produção):

- [`BATCHPGT.NSN`](../../01-arqueologia/legado-sifap/natural-programs/BATCHPGT.NSN) — batch mensal que percorre todos os beneficiários ativos.
- [`CALCBENF.NSN`](../../01-arqueologia/legado-sifap/natural-programs/CALCBENF.NSN) — cálculo individual de benefício (online e chamado pelo batch).
- [`CALCDSCT.NSN`](../../01-arqueologia/legado-sifap/natural-programs/CALCDSCT.NSN) — cálculo de descontos (programa órfão, sem `CALLNAT` no legado — ver MYS-021).

Evidência consolidada em [`business-rules-catalog.md`](../../01-arqueologia/business-rules-catalog.md) (BPT-01..13, CBN-01..13, CDC-01..13) e [`discovery-report.md`](../../01-arqueologia/discovery-report.md) §3, §4.

Cada Functional Requirement abaixo carrega `source_legacy:` apontando para o arquivo `.NSN` ou para `[GREENFIELD]` quando a regra é nova (exigido pelo job `legacy-traceability` no CI, conforme [`copilot-instructions.md`](../../.github/copilot-instructions.md)).

---

## User Scenarios & Testing *(mandatory)*

### User Story 1 — Gerar folha mensal de um programa social (Priority: P1)

O operador de pagamento dispara o fechamento da folha do mês para um programa social específico (ex.: "Bolsa Família" — competência `2026-06`). O sistema percorre todos os beneficiários ativos elegíveis, calcula valor bruto, aplica descontos vigentes, registra o pagamento líquido e emite um resumo executivo (totais, contagens, exceções) — tudo dentro de uma única competência, com chave idempotente por `CPF + COMPETENCIA + PROGRAMA`.

**Why this priority**: É a razão de ser do SIFAP. Sem isso, nenhum beneficiário recebe e o programa social não funciona. Substitui diretamente o batch noturno [`BATCHPGT.NSN`](../../01-arqueologia/legado-sifap/natural-programs/BATCHPGT.NSN) que hoje roda em produção há 29 anos.

**Independent Test**: Executar a folha para um programa em uma competência de teste com uma população sintética de 100 beneficiários (10 inativos, 90 ativos com perfis diversos) e verificar que (a) apenas 90 pagamentos foram gerados, (b) cada par `CPF + COMPETENCIA + PROGRAMA` é único, (c) reexecutar o mesmo comando não produz pagamentos duplicados, (d) o resumo exibe totais consistentes com o cálculo individual.

**Acceptance Scenarios**:

1. **Given** o programa social `BOLSA-XPTO` ativo com 90 beneficiários ativos e 10 inativos, **When** o operador dispara o fechamento da competência `2026-06`, **Then** o sistema gera exatamente 90 registros de pagamento marcados como `PENDENTE_LIBERACAO` e exibe resumo com totais bruto/desconto/líquido.
2. **Given** uma folha de `2026-06` já gerada para `BOLSA-XPTO`, **When** o operador dispara o mesmo fechamento novamente, **Then** o sistema rejeita a reexecução com mensagem clara e **não cria duplicatas** (resolve MYS-018).
3. **Given** o programa social está suspenso (`STATUS = 'S'`), **When** o operador tenta fechar a folha, **Then** o sistema bloqueia o fechamento com mensagem explicando o status (evolução em relação ao legado — ver MYS-019 e Assumption A4).
4. **Given** a competência alvo é dezembro (mês 12), **When** a folha é fechada, **Then** cada beneficiário recebe valor regular + valor de 13º + abono natalino conforme regra vigente (ver FR-008).

---

### User Story 2 — Consultar prévia de cálculo individual (Priority: P1)

Um operador de pagamento ou auditor seleciona um beneficiário específico, uma competência e um programa social, e visualiza o detalhamento do cálculo **sem registrar o pagamento** — vendo: valor base do programa, fator de faixa de renda aplicado, valor bruto, lista de descontos vigentes com origem e valor, valor líquido e qualquer alerta de exceção.

**Why this priority**: É a ferramenta de explicabilidade que o operador usa para responder ao beneficiário ("por que recebi este valor?"). Substitui o uso online de [`CALCBENF.NSN`](../../01-arqueologia/legado-sifap/natural-programs/CALCBENF.NSN). É também a base para os testes de equivalência regra-a-regra contra o Natural durante o Strangler Fig.

**Independent Test**: Para um beneficiário com perfil conhecido (faixa de renda, 2 descontos vigentes, 1 desconto expirado, 1 desconto futuro), pedir a prévia e verificar que o resultado bate com a execução do legado (mesma competência) em valor bruto, lista de descontos aplicados (vigentes apenas) e valor líquido. Diferenças devem aparecer em relatório de equivalência.

**Acceptance Scenarios**:

1. **Given** beneficiário ativo com faixa de renda 2, com 1 desconto vigente de R$ 40,00 e 1 desconto expirado em 2024, **When** o operador pede prévia para `2026-06`, **Then** o sistema mostra apenas o desconto vigente, valor bruto calculado pelo fator de faixa, e valor líquido = bruto - desconto.
2. **Given** beneficiário cujo total de descontos não-judiciais ultrapassaria o teto de 30% do bruto, **When** a prévia é calculada, **Then** os descontos não-judiciais são truncados ao teto e o alerta `TETO_DESCONTO_APLICADO` é exibido (ver FR-013).
3. **Given** beneficiário inativo (`STATUS != 'A'`), **When** o operador pede prévia, **Then** o sistema retorna mensagem `BENEFICIARIO_INATIVO` e nenhum cálculo é exibido (FR-005).

---

### User Story 3 — Auditar histórico de cálculo de um pagamento (Priority: P2)

Um auditor seleciona um pagamento já gerado e visualiza o **histórico imutável** de eventos: quem disparou o fechamento, quando, qual versão da tabela de descontos foi usada, qual versão da tabela de fatores de faixa, e qualquer alteração subsequente (correção, estorno).

**Why this priority**: O legado não rastreia escritas em `PAGAMENTO` exceto via conciliação (MYS-007, MYS-023). A nova auditoria é uma evolução obrigatória para conformidade. P2 porque a US1 e US2 podem ser entregues e demonstradas sem ela, mas ela é mandatória antes de produção.

**Independent Test**: Após gerar uma folha (US1) e aplicar uma correção manual de valor em um pagamento, consultar o histórico desse pagamento e verificar que há ao menos 2 eventos (`PAGAMENTO_CALCULADO`, `PAGAMENTO_CORRIGIDO`), cada um com timestamp, ator, valores antes/depois e referência à competência.

**Acceptance Scenarios**:

1. **Given** um pagamento gerado em US1, **When** o auditor consulta seu histórico, **Then** existe ao menos 1 evento `PAGAMENTO_CALCULADO` com snapshot da regra usada.
2. **Given** o mesmo pagamento foi corrigido manualmente, **When** o histórico é consultado, **Then** o evento `PAGAMENTO_CORRIGIDO` mostra valor anterior, valor novo, ator e justificativa.

---

### Edge Cases

- **Beneficiário muda de status durante o fechamento**: se o status passa de `A` para inativo entre o início do batch e seu processamento individual, o sistema deve usar o status **no momento do snapshot inicial** (consistência por competência). Documentar a chave de leitura (timestamp/snapshot) na ADR de batch.
- **Programa social com tabela de valores recém-alterada**: a folha deve usar a versão da tabela **vigente na data de fechamento da competência**, não a versão atual no momento da reexecução posterior.
- **Beneficiário sem descontos vigentes**: valor líquido = valor bruto, sem aplicação de teto.
- **Beneficiário apenas com desconto judicial > bruto**: o desconto judicial não é limitado pelo teto (CDC-08); o valor líquido **MUST** sofrer floor em zero (FR-023) e o montante não absorvido **MUST** ser registrado no campo `desconto_nao_absorvido` do pagamento para auditoria. Evolução em relação ao legado (MYS-024).
- **Competência futura**: o sistema rejeita fechamento de competência futura (>1 mês à frente da data atual).
- **Reexecução após estorno**: depois de estornar uma folha inteira, é permitido reexecutar; chave idempotente é "liberada" apenas via evento de estorno explícito.
- **Falha parcial no batch**: se 50% dos pagamentos foram processados e o batch falha, o sistema deve permitir retomada **sem reprocessar** os já registrados (idempotência fim-a-fim).

---

## Requirements *(mandatory)*

Convenções:
- IDs no formato `FR-NNN`.
- Cada FR tem linha `source_legacy:` apontando para `.NSN`/`.ddm` (com âncora `#LNN`) **ou** `[GREENFIELD] + justificativa`. Exigido pelo CI (`legacy-traceability`).
- Termos `MUST` e `SHOULD` seguem [RFC 2119](https://www.rfc-editor.org/rfc/rfc2119).

### Functional Requirements

#### Elegibilidade e Snapshot

- **FR-001**: O sistema MUST permitir ao operador de pagamento disparar o **fechamento da folha** identificado por `(programa, competência)`, onde competência é um par `(ano, mês)` no passado ou no mês corrente.
  source_legacy: [`BATCHPGT.NSN`](../../01-arqueologia/legado-sifap/natural-programs/BATCHPGT.NSN) (orquestração mensal)

- **FR-002**: O sistema MUST recusar fechamento de competência futura (>1 mês à frente da data corrente do sistema).
  source_legacy: `[GREENFIELD]` (evolução — legado não valida; risco operacional)

- **FR-003**: Ao iniciar um fechamento, o sistema MUST registrar um **snapshot imutável** contendo: timestamp, ator, versão da tabela de programa social, versão da tabela de fatores de faixa de renda, versão da tabela de alíquotas de descontos.
  source_legacy: `[GREENFIELD]` (evolução para auditoria — MYS-007, MYS-023; legado não rastreia versão de regra)

- **FR-004**: O sistema MUST processar apenas beneficiários com `STATUS_BENEFICIARIO = 'ATIVO'` no momento do snapshot.
  source_legacy: [`CALCBENF.NSN#L152`](../../01-arqueologia/legado-sifap/natural-programs/CALCBENF.NSN), [`BATCHPGT.NSN#L189`](../../01-arqueologia/legado-sifap/natural-programs/BATCHPGT.NSN) (regras BPT-04 / CBN-01)

- **FR-005**: A prévia individual (US2) MUST recusar cálculo para beneficiário inativo com a mensagem `BENEFICIARIO_INATIVO`.
  source_legacy: [`CALCBENF.NSN#L152`](../../01-arqueologia/legado-sifap/natural-programs/CALCBENF.NSN) (CBN-01)

- **FR-006**: O sistema MUST recusar tanto o **fechamento da folha (US1)** quanto a **prévia de cálculo individual (US2)** quando o programa social estiver com status diferente de `ATIVO`, retornando código de erro estável `PROGRAMA_SUSPENSO` (quando `STATUS = 'SUSPENSO'`) ou `PROGRAMA_ENCERRADO` (quando `STATUS = 'ENCERRADO'`) e o motivo human-readable. Esta é evolução intencional em relação ao legado.
  source_legacy: `[GREENFIELD]` (evolução confirmada — MYS-019: legado paga mesmo com programa suspenso; comportamento atual considerado bug a corrigir, confirmado em Clarifications Q4)

#### Cálculo do Valor Bruto

- **FR-007**: O sistema MUST calcular o valor bruto como `valor_base_programa × fator_faixa_renda`, onde o fator é determinado pela faixa de renda do beneficiário no momento do snapshot.
  source_legacy: [`CALCBENF.NSN#L202`](../../01-arqueologia/legado-sifap/natural-programs/CALCBENF.NSN), [`BATCHPGT.NSN#L262`](../../01-arqueologia/legado-sifap/natural-programs/BATCHPGT.NSN) (BPT-07 / CBN-04)

- **FR-008**: Quando a competência for **dezembro**, o sistema MUST adicionar ao valor bruto: (a) **13º salário** igual ao valor base regular, e (b) **abono natalino** cujo valor é lido de **parâmetro de sistema configurável** (`abono.natalino.valor`), com **default `R$ 50,00`** no go-live para preservar paridade com o legado (MYS-017). Alterações futuras MUST ser feitas via configuração, sem deploy de código, e MUST ser registradas no snapshot da regra (FR-003).
  source_legacy: [`BATCHPGT.NSN#L292-L305`](../../01-arqueologia/legado-sifap/natural-programs/BATCHPGT.NSN), [`CALCBENF.NSN#L220-L234`](../../01-arqueologia/legado-sifap/natural-programs/CALCBENF.NSN) (BPT-08 / CBN-06, ver Clarifications 2026-05-27)

- **FR-009**: A tabela de fatores de faixa de renda MUST ser configurável (parâmetro de sistema) e versionada — alterações de alíquota não exigem deploy de código.
  source_legacy: `[GREENFIELD]` (evolução — legado tem fator hardcoded; redução de dívida técnica)

#### Aplicação de Descontos

- **FR-010**: O sistema MUST aplicar descontos vigentes na data de fechamento, definidos como aqueles cuja janela `[data_inicio, data_fim]` contém a data de fechamento (inclusive em ambos os extremos).
  source_legacy: [`CALCDSCT.NSN#L107-L113`](../../01-arqueologia/legado-sifap/natural-programs/CALCDSCT.NSN) (CDC-06 / CDC-07)

- **FR-011**: Descontos com `data_fim` anterior à data de fechamento OU `data_inicio` posterior à data de fechamento MUST ser ignorados silenciosamente (sem alerta ao operador).
  source_legacy: [`CALCDSCT.NSN#L107-L113`](../../01-arqueologia/legado-sifap/natural-programs/CALCDSCT.NSN) (CDC-06 / CDC-07)

- **FR-012**: O sistema MUST suportar os seguintes **tipos de desconto** com cálculo definido: contribuição social, judicial, sindical, pensão alimentícia, imposto, administrativo. Registros legados portando o tipo `'C'` (fantasma — MYS-023) MUST ser aceitos no modelo de dados e marcados com status `PENDENTE_CLASSIFICACAO`; o pagamento de qualquer beneficiário que possua ao menos um desconto nesse status MUST ser bloqueado (status `BLOQUEADO_CLASSIFICACAO`) até reclassificação manual por operador autorizado. Uma tarefa de migração de dados MUST investigar a população real de registros `'C'` em produção e propor destino (reclassificar, encerrar ou converter).
  source_legacy: [`CALCDSCT.NSN`](../../01-arqueologia/legado-sifap/natural-programs/CALCDSCT.NSN) (CDC-12, CDC-13)

- **FR-013**: O total de descontos **não-judiciais** aplicados a um beneficiário em uma competência MUST ser limitado a 30% do valor bruto (truncado a 2 casas decimais). Quando o limite for atingido, o sistema MUST registrar o alerta `TETO_DESCONTO_APLICADO` no snapshot do pagamento.
  source_legacy: [`CALCDSCT.NSN#L97-L101`](../../01-arqueologia/legado-sifap/natural-programs/CALCDSCT.NSN), [`CALCDSCT.NSN#L160-L164`](../../01-arqueologia/legado-sifap/natural-programs/CALCDSCT.NSN) (CDC-05)

- **FR-014**: Descontos de natureza **judicial** MUST ser aplicados integralmente, sem submissão ao teto de 30%.
  source_legacy: [`CALCDSCT.NSN`](../../01-arqueologia/legado-sifap/natural-programs/CALCDSCT.NSN) (CDC-08)

- **FR-015**: A alíquota de contribuição social aplicada MUST ser produzida por uma **estratégia de cálculo plugável** que aceita pelo menos três implementações intercambiáveis: (a) 3% flat (paridade BATCHPGT/CALCBENF), (b) tabela progressiva 3%/5%/7%/9% (paridade CALCDSCT), (c) regra futura definida pelo PO/jurídico. A estratégia ativa MUST ser selecionável por configuração de ambiente, sem deploy de código, e MUST ser registrada no snapshot do pagamento (FR-003). A escolha da estratégia oficial de produção fica **diferida ao PO/jurídico** e será materializada em ADR antes do `/speckit.plan`. Em homologação, as estratégias rodam em paralelo (modo A/B) contra a produção legada para validar qual reproduz fielmente o cálculo atual (resolve MYS-021).
  source_legacy: [`BATCHPGT.NSN`](../../01-arqueologia/legado-sifap/natural-programs/BATCHPGT.NSN), [`CALCBENF.NSN`](../../01-arqueologia/legado-sifap/natural-programs/CALCBENF.NSN), [`CALCDSCT.NSN`](../../01-arqueologia/legado-sifap/natural-programs/CALCDSCT.NSN) (BPT, CBN, CDC — divergência crítica, ver Clarifications 2026-05-27)

#### Registro e Idempotência

- **FR-016**: Cada pagamento gerado MUST ser unicamente identificado pela tupla `(cpf, programa, competencia)`. A tentativa de gerar um segundo pagamento para a mesma tupla, sem estorno explícito prévio, MUST ser rejeitada.
  source_legacy: `[GREENFIELD]` (evolução — MYS-018: legado não tem idempotência; risco bloqueador para reprocessamento moderno)

- **FR-017**: O sistema MUST permitir **estorno explícito** de um pagamento ou de uma folha inteira, registrando ator, motivo e timestamp. O estorno libera a chave de idempotência para reprocessamento.
  source_legacy: `[GREENFIELD]` (evolução)

- **FR-018**: Em caso de falha parcial durante o fechamento (ex.: 60% dos beneficiários processados), o sistema MUST permitir **retomada** sem reprocessar pagamentos já persistidos com sucesso. Pagamentos em estado intermediário MUST ser detectáveis e finalizáveis.
  source_legacy: `[GREENFIELD]` (evolução — legado é tudo-ou-nada)

#### Auditoria, PII e Observabilidade

- **FR-019**: Toda escrita em pagamento (criação, correção, estorno) MUST gerar evento de auditoria imutável contendo: tipo de evento, ator, timestamp, snapshot dos campos relevantes antes/depois.
  source_legacy: `[GREENFIELD]` (evolução — MYS-007, MYS-023: legado só audita conciliação)

- **FR-020**: O sistema MUST mascarar CPF e valores de benefício em logs, mensagens de erro e descrições exibidas a perfis sem permissão de visualização integral.
  source_legacy: `[GREENFIELD]` (constituição do projeto — proteção de PII em fronteiras de sistema)

- **FR-021**: O resumo executivo do fechamento (US1) MUST conter: total de beneficiários processados, total de beneficiários ignorados (com motivo agrupado), valor bruto total, valor de descontos total, valor líquido total, número de alertas `TETO_DESCONTO_APLICADO`, número de pagamentos com `desconto_nao_absorvido > 0` e soma do déficit (FR-023).
  source_legacy: [`BATCHPGT.NSN`](../../01-arqueologia/legado-sifap/natural-programs/BATCHPGT.NSN) (totais finais do batch original — BPT-13)

- **FR-022**: A prévia individual (US2) MUST exibir o cálculo detalhado em até 2 segundos para 95% das consultas e em até 5 segundos no pior caso.
  source_legacy: `[GREENFIELD]` (expectativa moderna de UX online — substitui terminal Natural)

- **FR-023**: Quando a soma dos descontos aplicados (incluindo judiciais, após teto de FR-013 e prioridade legal) exceder o valor bruto, o valor líquido pago MUST sofrer **floor em zero** — nenhum pagamento pode ser negativo. O montante exato não absorvido (= soma_descontos − bruto) MUST ser registrado no campo `desconto_nao_absorvido` do pagamento e em evento de auditoria específico (`DESCONTO_NAO_ABSORVIDO`), preservando a rastreabilidade para a política futura de acúmulo / prescrição / absorção (ADR pendente). Esta é evolução intencional em relação ao legado.
  source_legacy: `[GREENFIELD]` (evolução confirmada — MYS-024 / CDC-12: legado grava líquido negativo silenciosamente; substitui Assumption A5)

### Key Entities

- **Beneficiário**: pessoa física cadastrada como destinatária de benefício; atributos relevantes para esta feature: CPF (identificador, dado sensível), nome, status (`ATIVO`/`INATIVO`/`SUSPENSO`/`CESSADO`), faixa de renda, lista de descontos com janela de vigência. Origem: DDM [`BENEFICIARIO`](../../01-arqueologia/legado-sifap/adabas-ddms/) (escopo de leitura para esta feature).
- **Programa Social**: catálogo do benefício pago (ex.: "Bolsa-XPTO"); atributos: identificador, nome, valor base, status (`ATIVO`/`SUSPENSO`/`ENCERRADO`), versão. Origem: DDM `PROGRAMA-SOCIAL` (leitura).
- **Competência**: par `(ano, mês)` que define o período mensal da folha; chave de idempotência junto com `(CPF, Programa)`.
- **Pagamento**: registro do valor calculado para um beneficiário em uma competência de um programa; atributos: valor bruto, lista de descontos aplicados com tipo e valor, valor líquido, status (`PENDENTE_LIBERACAO`/`LIBERADO`/`PAGO`/`ESTORNADO`), alertas, referência ao snapshot da regra usada. Origem: DDM `PAGAMENTO` (escrita exclusiva desta feature dentro do BC Cálculo & Pagamento — resolve MYS-003 no nível modular).
- **Desconto**: lançamento de redução do valor bruto; atributos: tipo (contribuição social, judicial, sindical, pensão, imposto, administrativo), origem, valor ou alíquota, janela de vigência. Origem: PE group `BENEFICIARIO.DESCONTOS` (leitura).
- **Snapshot de Cálculo**: registro imutável das versões de regra (tabela de programa, faixas, alíquotas) usadas no fechamento de uma folha. Origem: novo agregado (`[GREENFIELD]`).
- **Evento de Auditoria**: registro imutável de uma ação sobre pagamento (criado, corrigido, estornado). Origem: novo agregado, materializado em DDM equivalente a `AUDITORIA`.

---

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Operador de pagamento conclui o fechamento de uma folha de 100 000 beneficiários em menos de 30 minutos no ambiente de homologação.
- **SC-002**: 100% das tentativas de reexecução do mesmo `(CPF, programa, competência)` são rejeitadas como duplicata, sem gerar pagamento adicional (resolve MYS-018 — meta zero-duplicata).
- **SC-003**: Em ao menos 99% dos beneficiários ativos elegíveis, o valor líquido calculado pelo sistema moderno é **idêntico ao valor calculado pelo Natural** para a mesma competência de teste (diferença máxima R$ 0,01 por arredondamento), com cobertura por testes de equivalência regra-a-regra.
- **SC-004**: Auditor consegue reconstruir o cálculo de qualquer pagamento dos últimos 24 meses em menos de 5 segundos a partir do histórico de eventos.
- **SC-005**: Nenhum log, mensagem de erro ou tela de cálculo expõe CPF não-mascarado a perfis sem permissão de visualização integral (auditoria por amostragem trimestral).
- **SC-006**: Tempo de resposta da prévia individual (US2) ≤ 2 s no percentil 95 e ≤ 5 s no pior caso, medido em homologação com 100 acessos concorrentes.
- **SC-007**: Retomada de batch após falha parcial reaproveita 100% dos pagamentos já persistidos com sucesso (zero reprocessamento desnecessário).

---

## Assumptions

- **A1**: A população de beneficiários ativos não excede 500 000 por programa social na competência inicial migrada (suposição operacional para dimensionar SC-001; revisar com PO).
- **A2**: A migração da feature é por **Strangler Fig** — o legado SIFAP continua sendo a fonte de verdade dos cadastros (`BENEFICIARIO`, `PROGRAMA-SOCIAL`) durante a transição; esta feature lê dessas tabelas/visões espelhadas em PostgreSQL e escreve apenas em sua própria fatia de `PAGAMENTO`/`AUDITORIA`.
- **A3**: O "operador de pagamento" e o "auditor" são perfis autenticados via SSO corporativo (OAuth2/JWT) — autenticação é responsabilidade do BC de Identidade, não desta feature.
- **A4**: ~~Bloquear pagamento quando o programa social está suspenso (FR-006) é uma evolução intencional sobre o legado.~~ **Resolvida em Clarifications Q4** — promovida para FR-006 com códigos de erro estáveis (`PROGRAMA_SUSPENSO`, `PROGRAMA_ENCERRADO`).
- **A5**: ~~Desconto judicial pode resultar em valor líquido negativo? Assume-se que o legado permite e o sistema moderno deve replicar.~~ **Resolvida em Clarifications Q5** — evolução promovida para FR-023: floor em zero + registro de `desconto_nao_absorvido` para auditoria.
- **A6**: O cálculo da faixa de renda usa a renda **declarada no cadastro** do beneficiário (não recalculada por esta feature).
- **A7**: Estorno só pode ser realizado por perfil `AUDITOR` ou superior; modelagem de autorização fina fica para a feature de Identidade.
- **A8**: A tabela de alíquotas de descontos será externalizada como dado de configuração (FR-009 equivalente para descontos) — assumido por consistência arquitetural, embora não pedido explicitamente.

---

## Dependências e Não-Escopo

**Dependências (out of band, devem estar prontas antes da implementação)**:

- Mapeamento JPA do PE group `BENEFICIARIO.DESCONTOS` — exige ADR (registrada em [`scope-decisions.md`](../../02-spec-moderna/scope-decisions.md) ou ADR específica em `docs/adr/`).
- Definição de fonte de verdade para tabela de fatores de faixa de renda — configuração externalizada (FR-009).
- Resolução das 3 lacunas marcadas como `[NEEDS CLARIFICATION]` pelo PO antes de `/speckit.plan`.

**Fora de escopo desta feature**:

- Cadastro de beneficiários, dependentes, programas sociais (ver Hipóteses A e B do [`discovery-report.md`](../../01-arqueologia/discovery-report.md#8-hipóteses-de-recorte-de-bounded-context-para-o-estágio-2-avaliar)).
- Conciliação bancária e leitura do arquivo de retorno do banco (Hipótese D; depende de MYS-001).
- Relatórios gerenciais em PDF/CSV — view layer separada (Hipótese E).
- Liberação financeira e envio ao banco — fluxo de tesouraria, BC distinto.
- Identidade, RBAC fino e SSO.

---

## Rastreabilidade ao Legado (resumo)

| Funcionalidade desta feature        | Programa Natural substituído                    | Regras do catálogo                 |
| ----------------------------------- | ----------------------------------------------- | ---------------------------------- |
| Fechamento da folha mensal (US1)    | BATCHPGT.NSN                                    | BPT-01..13                         |
| Prévia individual de cálculo (US2)  | CALCBENF.NSN (modo online)                      | CBN-01..13                         |
| Aplicação de descontos              | CALCDSCT.NSN                                    | CDC-01..13                         |
| Histórico de auditoria (US3)        | _evolução; legado só audita em BATCHCON_         | `[GREENFIELD]` (MYS-007, MYS-023)  |
| Idempotência                        | _evolução; legado não tem_                       | `[GREENFIELD]` (MYS-018)            |

Mistérios bloqueadores mapeados a esta feature: **MYS-013, MYS-017, MYS-018, MYS-019, MYS-021, MYS-023** — todos precisam de ADR ou resposta do PO antes do `/speckit.plan`.

---

## Próximos Passos

1. Resolver os 3 `[NEEDS CLARIFICATION]` com o PO (sugerido em sessão dedicada — não consumir esta sessão de spec).
2. Rodar `/speckit.clarify` para encodar as respostas de volta no spec.
3. Gerar ADRs em [`docs/adr/`](../../docs/adr/) para: (a) chave de idempotência, (b) versão da regra no snapshot, (c) mapeamento JPA do PE group `DESCONTOS`.
4. Avançar para `/speckit.plan` somente após (1)–(3).
