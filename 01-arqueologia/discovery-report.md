<!-- markdownlint-disable MD013 MD025 MD026 MD028 MD029 MD034 MD040 MD051 MD060 -->

# Relatório de Descoberta — Estágio 1: Arqueologia Digital

![ESTÁGIO 01 Arqueologia](https://img.shields.io/badge/ESTÁGIO-01%20Arqueologia-F25022?style=for-the-badge) ![TIPO Worksheet](https://img.shields.io/badge/TIPO-Worksheet-1A1A1A?style=for-the-badge) ![PREENCHA Durante S1](https://img.shields.io/badge/PREENCHA-Durante%20S1-737373?style=for-the-badge)

> 🗺 **Você está aqui:** [Kit PT-BR](../README.md) → [Estágio 1](README.md) → **discovery-report**

> **Para quem é isto?** Este é um **artefato preenchido pelo time** durante o Estágio 1 (Arqueologia).
>
> **O que você terá ao final do estágio:**
>
> 1. Este documento totalmente preenchido com os dados reais do legado SIFAP
> 2. Rastreabilidade para `01-arqueologia/legado-sifap/` (programas `.NSN` e DDMs)
> 3. Base de evidência usada nas EARS do Estágio 2 (`source_legacy:`)
>
> 📘 **Guia passo a passo:** [`GUIDE.md`](GUIDE.md).


> Este documento consolida todas as descobertas do Estágio 1.
> Preencha cada seção com as conclusões do time. **Este é o input principal do Estágio 2** — sem ele, a especificação vira chute.

**Time**: Workshop Dourado 01
**Data**: 27/05/2026
**Edição**: SERPRO — Treinamento 26-27 mai 2026
**Participantes**: equipe completa (PO, RE, EA, SA, TL, Dev, DBA, QA, DevOps, TW) sob facilitação do `@archaeologist-agent`

---

## 1. Sumário Executivo

O SIFAP é um sistema Natural/Adabas de **15 programas e 4 DDMs**, em produção desde 1997, que cadastra beneficiários, calcula pagamentos mensais de benefícios sociais, aplica descontos, faz conciliação bancária e emite relatórios — crítico para o pagamento mensal do programa. O time confirmou **39 regras de negócio detalhadas em 3 programas-chave** (BATCHPGT, CALCBENF, CALCDSCT) sobre um total de 128 regras consolidadas, e catalogou **24 mistérios** + 3 easter eggs. Os 15 programas **não se chamam entre si** (`CALLNAT`/`INCLUDE` = 0): todo acoplamento ocorre por DDM compartilhado — sinal forte para bounded contexts emergirem do uso de dados, não do call graph. O risco maior é o **Triângulo do Desconto** (MYS-021): BATCHPGT e CALCBENF aplicam contribuição social de **3% flat** enquanto CALCDSCT — órfão, sem `CALLNAT` — implementa uma **tabela progressiva 3/5/7/9% com teto de 30%** e 5 tipos de desconto; ninguém sabe qual fluxo é a verdade em produção. **Confiança para iniciar Estágio 2: MÉDIA** — o mapeamento está robusto, mas 7 mistérios `blocks-stage-2` precisam ser resolvidos com facilitador/PO antes de `/speckit.specify`.

---

## 2. Visão Geral do Sistema

### 2.1 Propósito do SIFAP

Sistema de **Folha de Pagamento de Benefícios Sociais** — cadastra beneficiários e dependentes, valida elegibilidade contra catálogo de programas sociais, calcula valor mensal a pagar (com 13º em dezembro e abono natalino), aplica descontos (contribuição social, judicial, sindical, pensão, imposto, administrativo), concilia retornos do banco contra a folha gerada e emite relatórios gerenciais e de auditoria.

### 2.2 Arquitetura Legada

- **15 programas Natural** (`.NSN`) sob `legado-sifap/natural-programs/`
- **4 DDMs Adabas** (`BENEFICIARIO`, `PAGAMENTO`, `PROGRAMA-SOCIAL`, `AUDITORIA`) sob `legado-sifap/adabas-ddms/`. `AUDITORIA` (FNR 153) foi **adicionada em 2005** (MYS-002 / INC-002 resolvido via comentário HTML em `ARQUITETURA-ORIGINAL-1997.md`).
- **0 arestas inter-program**: nenhum `CALLNAT`, `INCLUDE`, `CALL`, `FETCH`, `COPY` no escopo. Toda integração é indireta via Adabas. Ver [dependency-map.md](dependency-map.md).
- **3 frentes de execução**:
  1. **Online (terminal)** — CONSBENF, VALELEG, VALBENEF, VALDOCS, CADBENEF, CADDEPEND, CADPROG, CALCBENF, CALCDSCT, CALCCORR
  2. **Batch (mensal)** — BATCHPGT (folha), BATCHCON (conciliação), BATCHREL (relatório operacional)
  3. **Relatórios** — RELPGT, RELAUDIT
- **Autores** identificáveis nos cabeçalhos: código evolui de 1997 (criadores originais) até 2024, com alterações não documentadas formalmente (apenas em comentários).

### 2.3 Usuários e Perfis

- **Operador de cadastro** — usa CADBENEF, CADDEPEND, VALBENEF, VALDOCS
- **Operador de pagamento** — dispara CALCBENF, CALCDSCT (manualmente?), CALCCORR
- **Gestor de programa** — usa CADPROG, RELPGT, BATCHREL
- **Auditor / conciliação** — BATCHCON, RELAUDIT
- **Operador de batch noturno** — BATCHPGT mensal

> Sem RBAC formal no código — perfis inferidos pelo fluxo. Confirmar com PO no Estágio 2.

---

## 3. Principais Descobertas

### 3.1 Regras de Negócio Críticas (CONFIRMED)

> Top 5 regras com evidência documental + código coincidentes. Ver [business-rules-catalog.md](business-rules-catalog.md) para as 39 detalhadas.

1. **BPT-04 / CBN-01** — Beneficiário deve estar `STATUS-BENEF = 'A'` (ativo) para entrar no cálculo. ([CALCBENF.NSN:152](legado-sifap/natural-programs/CALCBENF.NSN#L152), [BATCHPGT.NSN:189](legado-sifap/natural-programs/BATCHPGT.NSN#L189))
2. **BPT-08 / CBN-06** — Em **dezembro**, calcula-se valor regular **+ 13º (= base) + abono natalino fixo de R$ 50,00**. ([BATCHPGT.NSN:292-305](legado-sifap/natural-programs/BATCHPGT.NSN#L292), [CALCBENF.NSN:220-234](legado-sifap/natural-programs/CALCBENF.NSN#L220))
3. **CDC-05 / BR-teto** — Teto máximo de desconto = **30% do bruto**, truncado a 2 casas, **exceto judicial** (CDC-08). ([CALCDSCT.NSN:97-101,160-164](legado-sifap/natural-programs/CALCDSCT.NSN#L97))
4. **BPT-07 / CBN-04** — Faixa de renda determina fator multiplicador da base do benefício (`DET-FAIXA-RENDA`). ([CALCBENF.NSN:202](legado-sifap/natural-programs/CALCBENF.NSN#L202), [BATCHPGT.NSN:262](legado-sifap/natural-programs/BATCHPGT.NSN#L262))
5. **CDC-06/07** — Descontos com `DT-FIM` anterior à data corrente ou `DT-INICIO` futura são **ignorados silenciosamente** (vigência). ([CALCDSCT.NSN:107-113](legado-sifap/natural-programs/CALCDSCT.NSN#L107))

### 3.2 Dependências Complexas

Não há acoplamento por chamada — todos os 15 programas são **unidades de compilação independentes**. O acoplamento é 100% **por dados Adabas**:

- `PAGAMENTO` é escrito por **5 programas** (CALCBENF.STORE, BATCHPGT.STORE, CALCDSCT.UPDATE, CALCCORR.UPDATE, BATCHCON.UPDATE) — **alvo de múltiplos escritores sem coordenação**. Maior risco de cascata.
- `BENEFICIARIO` é escrito por **3 programas** (CADBENEF, CADDEPEND, CALCBENF [número do pagamento?]).
- `AUDITORIA` só é escrita por **BATCHCON** — RELAUDIT só lê.

> Implicação para Estágio 2: bounded contexts emergem de **quem possui escrita em qual DDM**, não de cadeias de chamada.

### 3.3 Dívida Técnica Identificada

- [ ] **Triângulo do Desconto** (MYS-021) — 3 implementações incompatíveis de contribuição social.
- [ ] **Ausência de idempotência** (MYS-018) — reprocessar batch gera pagamentos duplicados.
- [ ] **Status do programa social não é checado** (MYS-019) — CALCBENF/BATCHPGT pagam mesmo se programa estiver `STATUS-PROG = 'S'` (suspenso).
- [ ] **PE groups (PERIODIC GROUPS) em BENEFICIARIO/PAGAMENTO** — mapeamento JPA exige cuidado (provavelmente vira `@ElementCollection` ou tabelas filhas).
- [ ] **UPDATEs sobrescrevem sem auditoria** (MYS-023, MYS-007) — CALCDSCT/CALCCORR mudam `VLR-DESCONTO`/`VLR-LIQUIDO` sem registrar evento.
- [ ] **Magic numbers**: abono R$ 50,00 (BPT-08), sindical 1% (CDC-11), região 99 (MYS-006), múgico 0.97 em CALCBENF (MYS-013).
- [ ] **Comentários mentem** (MYS-020) — fórmula declarada em comentário difere do código real.
- [ ] **`*ERROR-NR` ignorado** em vários fluxos — sem tratamento de erro consistente.

### 3.4 Gaps de Documentação

- Não existe RBAC formal documentado.
- Não existe doc de **integração bancária** (BATCHCON lê retornos — layout do arquivo do banco não está em `legacy-docs/`).
- Não há doc de **JCL de produção** — quem dispara CALCDSCT? Quem dispara BATCHPGT? Quando?
- Tabela de **alíquotas progressivas** (CDC-03) não aparece em `legacy-docs/` — só no código de CALCDSCT.
- Calendário de **abono natalino** (R$ 50,00) sem origem documental.

---

## 4. Mistérios e Riscos

### 4.1 Mistérios `blocks-stage-2` (P0 — resolver antes de `/speckit.specify`)

> Lista completa: ver [mysteries-found.md](mysteries-found.md). Total: 24 mistérios, 7 bloqueadores.

| ID      | Descrição curta                                                                                              | Risco para Migração                                                                |
| ------- | ----------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------- |
| MYS-001 | Ausência de doc da integração bancária que BATCHCON consome                                                | Sem layout do banco, não dá para escrever adaptador moderno                       |
| MYS-002 | DDM AUDITORIA adicionada em 2005 sem doc formal (resolvido via comentário HTML)                            | Histórico de mudanças de schema invisível — outros DDMs podem ter o mesmo problema |
| MYS-003 | Múltiplos escritores em `PAGAMENTO` (5 programas) sem coordenação explícita                                | Race condition; concorrência precisa virar transação explícita no monolito modular |
| MYS-013 | Magic number `0.97` em CALCBENF sem origem documental                                                       | Não dá para portar regra sem entender o porquê                                    |
| MYS-017 | Abono natalino fixo R$ 50,00 hardcoded; sem reajuste em 29 anos?                                            | Pode ser bug de produção ou regra deliberada                                      |
| MYS-018 | Cálculo de pagamento **não é idempotente** — reprocessar gera duplicatas                                   | Bloqueia desenho de retry/replay no batch moderno                                 |
| MYS-021 | **Triângulo do Desconto** — 3 regras incompatíveis para contribuição social; CALCDSCT é órfão sem `CALLNAT` | Bloqueia EARS de cálculo até decidir qual é a verdade                              |

### 4.2 Riscos para o Estágio 2

1. **Spec sem evidência documental é chute.** Toda regra com classe `Inferred` ou `Mystery` no catálogo deve virar pergunta ao PO antes de virar EARS — sob risco de escrever requisito errado.
2. **Bounded contexts mascarados.** Como não há `CALLNAT`, a tentação será propor um módulo por programa. Resista: agrupe por **propriedade de escrita em DDM** (ver Hipóteses §8).
3. **CALCDSCT pode ser dead code.** Se for, parte do `business-rules-catalog` não reflete produção. Se não for, há um disparador externo (JCL/menu) que o time **não tem** — risco de migrar com regra errada.
4. **Reprocessamento de batch é destrutivo** (MYS-018) — desenho moderno precisa de chave de idempotência desde o dia 1.
5. **Mudanças de schema não documentadas** (MYS-002 + AUDITORIA-2005) sugerem que **outros campos podem ter evoluío sem registro**. Validar contra Adabas real antes de gerar JPA.

---

## 5. Recomendações

### 5.1 O que migrar primeiro

> Sugestão do `@archaeologist` para o PO validar no kickoff do Estágio 2.

| Prioridade | Funcionalidade                                | Justificativa                                                                                                  |
| ---------- | --------------------------------------------- | -------------------------------------------------------------------------------------------------------------- |
| 1          | Consulta de beneficiário (CONSBENF)            | Read-only, baixo risco, valor imediato para operadores, valida modelo JPA de `BENEFICIARIO` cedo               |
| 2          | Cadastro de beneficiário + dependentes        | Bounded context "Cadastro" claro; resolve PE group de dependentes — padrão reutilizável                        |
| 3          | Cálculo individual de benefício (CALCBENF)    | Permite testes de equivalência regra-a-regra contra o Natural; valida fluxo de escrita em `PAGAMENTO`          |
| 4          | Batch mensal (BATCHPGT)                       | Crítico de produção; depende de (3) e exige decisão sobre idempotência (MYS-018) antes de codar                |
| 5          | Conciliação + Auditoria (BATCHCON + AUDITORIA) | Depende do layout bancário (MYS-001) — pode esperar                                                            |

### 5.2 O que descartar

- **Relatórios em texto puro (RELPGT, RELAUDIT, BATCHREL)**: redesenhar como views Next.js + export CSV/PDF sob demanda. Não portar o código de impressão linha-a-linha.
- **CALCDSCT (se confirmado dead code via MYS-021)**: substituir pela regra progressiva consolidada e nunca mais ter um cálculo paralelo.
- **PERFORM `MASCARA-CPF` específico por programa**: virar utilitário único (`PiiMaskingService`).
- **Tipo de desconto `'C'` no PE group de descontos** (MYS-023, CDC-13): se confirmado dead, remover do modelo.

### 5.3 O que evoluir

- **Idempotência de pagamento** (MYS-018): chave natural `CPF + COMPETENCIA` com restrição unique no schema PostgreSQL.
- **Auditoria abrangente** (MYS-007, MYS-023): toda escrita em `PAGAMENTO` gera evento `AUDITORIA` — não só conciliação.
- **Tabela progressiva de contribuição como configuração** (CDC-03): externalizar alíquotas para que ajustes futuros não exijam deploy.
- **Tratamento de erro consistente**: substituir `IF *ERROR-NR …` espalhado por exceções Java tipadas + ProblemDetail HTTP.
- **STATUS-PROG do programa social** (MYS-019): bloquear pagamento quando suspenso — regra que o legado não aplica.

---

## 6. Métricas do Estágio

| Métrica                       | Valor                                                  |
| ----------------------------- | ------------------------------------------------------ |
| Programas analisados          | **15 / 15** (inventariados; 3 com extração detalhada)  |
| DDMs mapeados                 | **4 / 4**                                              |
| Arestas program→DDM            | **46** (ver `dependency-map.md`)                       |
| Arestas program→program       | **0** (sem `CALLNAT`/`INCLUDE`)                        |
| Regras de negócio consolidadas | **128** (`business-rules-catalog.md`)                   |
| Regras detalhadas EARS         | **39** (BPT 13 + CBN 13 + CDC 13)                       |
| Easter eggs encontrados       | **3 / 3**                                              |
| Termos no glossário           | ver [`glossary.md`](glossary.md)                       |
| Mistérios catalogados         | **24** (7 bloqueadores, 12 investigação, 4 facilitador, 1 estacionado) |
| Tempo total gasto             | _preencher na retro_                                   |

---

## 7. Notas para o Próximo Estágio

**Para o `@architect-agent` no Estágio 2:**

1. **Não assuma um módulo Java por programa Natural.** O call graph está vazio; agrupar por **propriedade de escrita em DDM** (ver §8).
2. **Trate as 7 P0 antes de `/speckit.specify`.** Algumas viram ADR (idempotência, integração bancária), outras viram pergunta direta ao PO (Triângulo do Desconto, magic numbers).
3. **Toda EARS de cálculo cita o `source_legacy:`** do catálogo — use os IDs `BPT-NN`, `CBN-NN`, `CDC-NN` como rastreamento.
4. **PE groups Adabas** (BENEFICIARIO.DEPENDENTES, BENEFICIARIO.DESCONTOS, PAGAMENTO.HIST-VLR) precisam de ADR JPA antes de gerar entities.
5. **Strangler Fig**: comece pelos read-only (CONSBENF → RelPgt) para não tocar em escrita enquanto o legado estiver vivo.
6. **Easter eggs** ([mysteries-found.md](mysteries-found.md)) são pedagógicos — não virar requisito.

---

## 8. Hipóteses de Recorte de Bounded Context (para o Estágio 2 avaliar)

> **NÃO são decisões.** São hipóteses derivadas dos clusters do `dependency-map.md`. O `@architect-agent` decide.

### Hipótese A: **Cadastro de Beneficiários**

- **Programas**: CADBENEF, CADDEPEND, CONSBENF, VALBENEF, VALDOCS
- **DDM possuído**: `BENEFICIARIO` (escrita exclusiva neste contexto, exceto MYS-003)
- **Racional**: único grupo que escreve em `BENEFICIARIO`; validações de CPF/RG/Doc são satélites naturais.

### Hipótese B: **Catálogo de Programas Sociais**

- **Programas**: CADPROG, VALELEG
- **DDM possuído**: `PROGRAMA-SOCIAL`
- **Racional**: VALELEG só lê PROGRAMA-SOCIAL; CADPROG é único escritor. Acoplamento mínimo com Cadastro.

### Hipótese C: **Cálculo de Pagamento**

- **Programas**: CALCBENF (online), BATCHPGT (batch), CALCDSCT (descontos), CALCCORR (correção)
- **DDM possuído**: `PAGAMENTO` (com múltiplos escritores — MYS-003)
- **Racional**: regras de negócio densas (39 das 128); maior valor e maior risco. Resolver Triângulo do Desconto (MYS-021) aqui.

### Hipótese D: **Conciliação e Auditoria**

- **Programas**: BATCHCON (escrita), RELAUDIT (leitura)
- **DDM possuído**: `AUDITORIA`
- **Racional**: único escritor de `AUDITORIA` está aqui. Dep. externa: arquivo do banco (MYS-001).

### Hipótese E: **Relatórios Gerenciais** (potencialmente não é BC, mas view layer)

- **Programas**: BATCHREL, RELPGT
- **DDM acessado**: leitura de `PAGAMENTO` + `BENEFICIARIO`
- **Racional**: zero escrita; pode virar **view materializada** ou **API de read model**, não um BC próprio.

---

## 9. Artefatos-Fonte

- [`inventory.md`](inventory.md) — saída de `/archaeology-kickoff`
- [`business-rules-catalog.md`](business-rules-catalog.md) — 128 regras consolidadas + 39 detalhadas (BPT/CBN/CDC) com `/extract-business-rules`
- [`dependency-map.md`](dependency-map.md) + [`dependency-map.mmd`](dependency-map.mmd) — 46 arestas, 0 inter-program
- [`mysteries-found.md`](mysteries-found.md) — 24 mistérios + 3 easter eggs
- [`glossary.md`](glossary.md) — termos de domínio extraídos do legado
- [`mysteries-checklist.md`](mysteries-checklist.md) — gabarito do facilitador (32/32 Excelente)

---

## 10. Aprovação da Equipe (sign-off)

**Revisado por**: _preencher_  
**Data**: _preencher_  
**Confiança para entrar no Estágio 2**: ⚠ **MÉDIA** — condicionada à resolução das 7 P0 (especialmente MYS-021).

Passagem H1 → `@architect-agent`: APROVADA quando esta seção for assinada pelo time.

---

## Definição de Pronto deste relatório

- [ ] Todas as seções acima preenchidas (sem placeholders).
- [ ] Pelo menos 5 regras críticas listadas em §3.1, cada uma referenciando uma `BR-XXX` do catálogo.
- [ ] Decisões de migrar/descartar/evoluir em §5 cobrem as 8+ funcionalidades principais.
- [ ] Métricas de §6 conferem com os outros artefatos (glossary.md, business-rules-catalog.md, mysteries-found.md).

— Paula


---

### Continuar a leitura

<table width="100%">
<tr>
<td width="50%" valign="top" align="left">
<sub><strong>← ANTERIOR</strong></sub><br/>
<a href="mysteries-found.md"><strong>mysteries-found.md</strong></a><br/>
<sub>Lista de mistérios.</sub>
</td>
<td width="50%" valign="top" align="right">
<sub><strong>PRÓXIMO →</strong></sub><br/>
<a href="../02-spec-moderna/GUIDE.md"><strong>Estágio 2 — Spec</strong></a><br/>
<sub>Próximo estágio: spec moderna.</sub>
</td>
</tr>
</table>

<sub>↑ <a href="../README.md">Voltar ao Kit PT-BR</a></sub>

