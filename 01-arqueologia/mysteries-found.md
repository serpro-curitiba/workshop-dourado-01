<!-- markdownlint-disable MD013 MD025 MD026 MD028 MD029 MD034 MD040 MD051 MD060 -->

# Mistérios Encontrados — SIFAP Legado

![ESTÁGIO 01 Arqueologia](https://img.shields.io/badge/ESTÁGIO-01%20Arqueologia-F25022?style=for-the-badge) ![TIPO Worksheet](https://img.shields.io/badge/TIPO-Worksheet-1A1A1A?style=for-the-badge) ![PREENCHA Durante S1](https://img.shields.io/badge/PREENCHA-Durante%20S1-737373?style=for-the-badge)

> 🗺 **Você está aqui:** [Kit PT-BR](../README.md) → [Estágio 1](README.md) → **mysteries-found**

> **Para quem é isto?** Este é um **artefato preenchido pelo time** durante o Estágio 1 (Arqueologia).
>
> **O que você terá ao final do estágio:**
>
> 1. Este documento totalmente preenchido com os dados reais do legado SIFAP
> 2. Rastreabilidade para `01-arqueologia/legado-sifap/` (programas `.NSN` e DDMs)
> 3. Base de evidência usada nas EARS do Estágio 2 (`source_legacy:`)
>
> 📘 **Guia passo a passo:** [`GUIDE.md`](GUIDE.md).


> Registre aqui toda lógica, comportamento ou código que o time não conseguiu explicar.
> "Mistérios" são trechos de código sem documentação, com lógica não-óbvia ou que parecem workarounds.
>
> **Cota mínima para passar pelo portão do Estágio 2:** 5 mistérios documentados.

## O que conta como "mistério"?

- Código que faz algo inesperado sem comentário explicando por quê
- Valores hardcoded sem explicação (números mágicos)
- Lógica condicional que parece um workaround ou gambiarra
- Campos no DDM que não são usados por nenhum programa
- Programas que existem mas não são chamados por ninguém
- Comportamento diferente entre o que a documentação diz e o que o código faz
- Easter eggs deixados pelos desenvolvedores originais

## Níveis de Confiança

| Nível     | Significado                                         |
| --------- | --------------------------------------------------- |
| **ALTA**  | Temos certeza de que há algo estranho aqui          |
| **MÉDIA** | Parece suspeito, mas pode ter explicação            |
| **BAIXA** | Pode ser intencional, mas não conseguimos confirmar |

Aqui está o conteúdo final. Substitua no arquivo mysteries-found.md desde o bloco `## Mistérios Catalogados` até o fim (mantendo cabeçalho e seções acima intactos):

````markdown
## Mistérios Catalogados

| ID      | Descrição                                                                          | Onde Encontrado                                       | Impacto Potencial                                                          | Confiança |
| ------- | ---------------------------------------------------------------------------------- | ----------------------------------------------------- | -------------------------------------------------------------------------- | --------- |
| MYS-001 | Divergência de cálculo de desconto entre batch (3% fixo) e online (escalonado+teto)| `BATCHPGT.NSN` vs `CALCDSCT.NSN`                      | Ciclo mensal gera valores diferentes do cálculo individual — base de auditoria errada | ALTA      |
| MYS-002 | Política de arredondamento inconsistente: truncamento no cálculo, half-up no relatório | `CALCBENF.NSN` / `BATCHPGT.NSN` vs `BATCHREL.NSN`     | Totais consolidados nunca batem com soma dos pagamentos individuais        | ALTA      |
| MYS-003 | Tabela IPCA hardcoded termina em 2012                                              | `CALCCORR.NSN` (sub-rotina `CALC-INDICE-ACUM`)        | Correções retroativas após 2012 retornam fator 1.0 silenciosamente         | ALTA      |
| MYS-004 | Constante mágica `0.347215` no FATOR-K de programa                                 | `CADPROG.NSN` (cálculo de `#VLR-CALC`)                | Valor-base de todo programa é multiplicado por fator de origem desconhecida | ALTA      |
| MYS-005 | Status `S` (suspenso) atribuído automaticamente a beneficiário > 75 anos           | `CADBENEF.NSN` (alteração 2011 sem documentação)      | Inclusão de idoso suspende imediatamente — migração para outro benefício?  | MÉDIA     |
| MYS-006 | Região 99 = bypass total de elegibilidade                                          | `VALELEG.NSN` (alteração 2013)                        | Qualquer beneficiário com `COD-REGIAO=99` é aprovado sem checagem          | ALTA      |
| MYS-007 | Eventos de auditoria `EX` (exclusão) são sempre filtrados do relatório             | `RELAUDIT.NSN`                                        | Trilha de auditoria incompleta — viola requisito LGPD de rastreabilidade   | ALTA      |
| MYS-008 | Vazamento parcial de CPF tolerado intencionalmente em consulta                     | `CONSBENF.NSN` sub-rotina `MASCARA-CPF`               | Comentário pede para **não corrigir** sem auditoria — LGPD em risco        | ALTA      |
| MYS-009 | Três máscaras de CPF diferentes coexistem                                          | `CONSBENF.NSN`, `RELPGT.NSN`                          | Padrão de mascaramento sem governança — diferente para tela e relatório    | MÉDIA     |
| MYS-010 | Descontos judiciais podem ultrapassar 100% do bruto                                | `CALCDSCT.NSN` (BR `tipo='J'` sem teto)               | Líquido fica zero ou negativo (clamp para 0) sem alerta                    | MÉDIA     |
| MYS-011 | Idade calculada por subtração de anos (sem mês/dia)                                | `CALCBENF.NSN`, `VALELEG.NSN`                         | Beneficiário de 64 anos e 11 meses não recebe FATOR-IDADE de 65+           | MÉDIA     |
| MYS-012 | Limite de 5 dependentes no código, mas PE group permite até 191                    | `CADDEPEND.NSN` vs `BENEFICIARIO.ddm`                 | Inconsistência schema × lógica — pode haver dados além do limite no Adabas | MÉDIA     |
| MYS-013 | "Sistemas downstream dependem desta ordenação" (READ BY CPF)                       | `BATCHPGT.NSN` (comentário literal de 1999)           | Mudar ordem na modernização pode quebrar consumidores desconhecidos        | ALTA      |
| MYS-014 | Dedupe no batch só compara CPFs adjacentes (`#CPF-ANT`)                            | `BATCHPGT.NSN`                                        | Duplicatas não-adjacentes geram pagamentos repetidos                       | MÉDIA     |

## Detalhamento dos Mistérios

### MYS-001: Divergência de desconto batch × online

- **Arquivo**: `BATCHPGT.NSN` (bloco `CALC DESCONTOS SIMPLIFICADO`) vs `CALCDSCT.NSN` (sub-rotina `CALC-CONTRIB-SOCIAL` + teto 30%)
- **Trecho de código** (BATCHPGT):

```natural
* CALC DESCONTOS SIMPLIFICADO
MOVE 0 TO #VLR-DESC
IF #VLR-BRUTO > 500.00
  COMPUTE #VLR-DESC = #VLR-BRUTO * 0.03
END-IF
```

- **O que esperávamos**: Que o batch chamasse `CALLNAT 'CALCDSCT'` para garantir consistência com o cálculo individual
- **O que o código faz**: Reimplementa inline com regra simplificada — 3% fixo se bruto > 500
- **Hipótese do time**: Otimização de performance de 1997 nunca reconciliada; o CALCDSCT veio depois e o batch não foi atualizado
- **Risco se ignorarmos**: Conta-contrato com beneficiário inconsistente; auditoria pode questionar diferença entre demonstrativo (CALCDSCT) e crédito real (BATCHPGT)

---

### MYS-002: Arredondamento truncamento × half-up

- **Arquivo**: `CALCBENF.NSN` / `BATCHPGT.NSN` (truncamento) vs `BATCHREL.NSN` (half-up)
- **Trecho de código** (BATCHREL):

```natural
* ACUMULAR POR REGIAO
* NOTA: ARREDONDAMENTO DIFERE DO CALCBENF (ROUND VS TRUNCATE)
COMPUTE #VLR-ARR = PAGAMENTO-V.VLR-BRUTO + 0.005
COMPUTE #VLR-TEMP = #VLR-ARR * 100
COMPUTE #VLR-ARR = #VLR-TEMP / 100
```

- **O que esperávamos**: Política única (truncamento OU half-up OU half-even) aplicada em todo o sistema
- **O que o código faz**: Truncamento `INT(x×100)/100` na geração; half-up `(x+0.005) trunc` no relatório consolidado
- **Hipótese do time**: Relatório adicionado em 1999 por outro autor, sem coordenação com o batch
- **Risco se ignorarmos**: Decisão precisa virar ADR no Estágio 2 — não dá para escolher `HALF_EVEN` bancário sem entender quem depende do comportamento atual

---

### MYS-003: Tabela IPCA hardcoded termina em 2012

- **Arquivo**: `CALCCORR.NSN` (sub-rotina `CALC-INDICE-ACUM`)
- **Trecho de código**:

```natural
* TABELA IPCA - INDICES MENSAIS (BASE: JAN-DEZ)
* ULTIMA CARGA: 2014
  1 #ANO-TAB             (N4/10)
  1 #IPCA-ANO            (N3.6/10,12)
* ... só anos 2010, 2011, 2012 populados
```

- **O que esperávamos**: Tabela IPCA mantida atualizada ou fonte externa (arquivo, tabela Adabas)
- **O que o código faz**: Hardcoded; se não acha o ano sai sem aplicar correção (mantém `#IND-ACUM = 1.000000`)
- **Hipótese do time**: Carga manual abandonada após 2012; correções pós-2012 retornam zero diferença silenciosamente
- **Risco se ignorarmos**: Beneficiários têm direito a correção retroativa que o sistema silenciosamente nega

---

### MYS-004: FATOR-K mágico 0.347215

- **Arquivo**: `CADPROG.NSN`
- **Trecho de código**:

```natural
* CALC VLR BASE AJUSTADO C/ FATOR K
COMPUTE #FATOR-K = 1.00 + (#FATOR-REAJ * 0.347215)
COMPUTE #VLR-CALC = #VLR-BASE * #FATOR-K
```

- **O que esperávamos**: Constante documentada (taxa atuarial, índice oficial)
- **O que o código faz**: Multiplica fator de reajuste por 0.347215 sem qualquer referência
- **Hipótese do time**: Pode ser conversão de unidade ou fator atuarial específico — origem perdida
- **Risco se ignorarmos**: Todo programa cadastrado tem valor-base distorcido; remover quebra equivalência com o legado

---

### MYS-005: Idade > 75 vira status `S` automático

- **Arquivo**: `CADBENEF.NSN` (alteração 10/01/2011 — JOSE FERREIRA)
- **Trecho de código**:

```natural
* AJUSTE P/ BENEFICIARIOS ACIMA DE 75 ANOS
IF #IDADE > 75
  MOVE 'S' TO #STATUS
END-IF
```

- **O que esperávamos**: Status inicial `A` para qualquer inclusão válida
- **O que o código faz**: Substitui `A` por `S` (suspenso) para >75 — não importa o programa
- **Hipótese do time**: Transferência para benefício previdenciário por outro fluxo (não encontrado)
- **Risco se ignorarmos**: Modernizar sem essa regra cadastra >75 como ativo — possível pagamento indevido

---

### MYS-006: Região 99 = bypass total de elegibilidade

- **Arquivo**: `VALELEG.NSN` (alteração 05/04/2013)
- **Trecho de código**:

```natural
* REGIAO 99 - INTERNACIONAL/DIPLOMATICO
IF #COD-REG = 99
  MOVE TRUE TO #ELEGIVEL
  WRITE 'BENEFICIARIO ELEGIVEL - REGIAO ESPECIAL'
  ESCAPE ROUTINE
END-IF
```

- **O que esperávamos**: Tratamento regional documentado e auditável
- **O que o código faz**: Pula TODAS as checagens (status, idade, renda, tipo, documentos)
- **Hipótese do time**: Atendimento a brasileiros no exterior; sem catálogo formal de quem habilita
- **Risco se ignorarmos**: Backdoor que aprova qualquer cadastro — sem trilha de quem marca `COD-REGIAO=99`

---

### MYS-007: Eventos `EX` filtrados do relatório de auditoria

- **Arquivo**: `RELAUDIT.NSN`
- **Trecho de código**:

```natural
* FILTRO ACAO - EXCLUSOES NAO SAO EXIBIDAS
IF AUDITORIA-V.ACAO = 'EX'
  ADD 1 TO #QTD-FILTRADOS
  ESCAPE TOP
END-IF
```

- **O que esperávamos**: Trilha completa, com `EX` claramente visível
- **O que o código faz**: Esconde exclusões; só `#QTD-FILTRADOS` aumenta
- **Hipótese do time**: Alteração de 15/09/2014 "LIMPEZA RELATORIO" — limpeza visual ou tentativa de ocultar erros
- **Risco se ignorarmos**: Violação LGPD/auditoria; trilha existe no Adabas mas é invisível para reviewers

---

### MYS-008: Vazamento parcial de CPF tolerado intencionalmente

- **Arquivo**: `CONSBENF.NSN` sub-rotina `MASCARA-CPF`
- **Trecho de código**:

```natural
* NOTA: INCONSISTENCIA CONHECIDA - AS VEZES MOSTRA PRIMEIROS 3
*       DIGITOS AO INVES DOS ULTIMOS. NAO CORRIGIR SEM
*       APROVACAO DA AUDITORIA.
DEFINE SUBROUTINE MASCARA-CPF
  IF BENEFICIARIO-V.CPF < 10000000000
    MOVE SUBSTR(#CPF-STR,1,3) TO #CPF-P1
    COMPRESS #CPF-P1 '.***.' '***-**' INTO #CPF-MASK
```

- **O que esperávamos**: Máscara sempre escondendo dígitos iniciais (`***.***.NNN-**`)
- **O que o código faz**: Para CPFs < 11 dígitos exibe os 3 primeiros
- **Hipótese do time**: Algum processo de auditoria depende dessa visibilidade
- **Risco se ignorarmos**: Migração sem entender o consumidor pode quebrar processo manual; manter viola LGPD

---

### MYS-009: Três máscaras de CPF diferentes coexistem

- **Arquivos**: `CONSBENF.NSN` (`***.***.XXX-XX`), `RELPGT.NSN` (`***.XXX.XXX-XX`), `CONSBENF.NSN` fallback (`NNN.***.***-**`)
- **O que esperávamos**: Política única de mascaramento
- **O que o código faz**: Cada programa implementa sua própria
- **Hipótese do time**: Sem governança central; cada autor decidiu localmente
- **Risco se ignorarmos**: Spec moderna precisa decidir padrão único (ex.: `***.***.NNN-**` conforme `copilot-instructions.md`) com ADR

---

### MYS-010: Descontos judiciais sem teto agregado

- **Arquivo**: `CALCDSCT.NSN`
- **Trecho de código**:

```natural
VALUE 'J'
* DESCONTO JUDICIAL - VALOR FIXO OU PERCENTUAL
* JUDICIAL NAO TEM TETO
  ADD #VLR-DSCT-ITEM TO #VLR-TOTAL-DSCT
```

- **O que esperávamos**: Teto agregado mesmo para judicial (ex.: 70% do bruto)
- **O que o código faz**: Cada judicial é somado; `VLR-LIQ` pode ficar 0 (há clamp)
- **Hipótese do time**: Determinação judicial é prioridade absoluta — política aceita zerar líquido
- **Risco se ignorarmos**: Beneficiário pode receber 0 sem alerta; faltam notificações

---

> MYS-011 a MYS-014 estão na tabela e podem ser detalhados no Passo 4 (catálogo de regras de negócio) ou conforme necessidade do Estágio 2.

## Easter Eggs

> Dica: existem **3 easter eggs** escondidos no código legado. Registre aqui os que encontrar:

1. [x] **Easter Egg 1: Bloco "Plano Verão" preservado em `CALCCORR.NSN`** — código comentado de correção monetária 1989-1991 (Cruzado→Cruzeiro) com multiplicadores `2.7500` e `1.4289`. Responsável: JOAO BATISTA, 15/03/2003. Marca pagamentos com `IND-CORRIGIDO='V'`.
2. [x] **Easter Egg 2: CPFs com prefixo `000` sempre válidos em `VALBENEF.NSN`** — exceção explícita à regra de "dígitos todos iguais": *"EXCECAO: CPFs INICIADOS COM 000 SAO VALIDOS (TESTE GOVERNO)"*. Reforçado em `VALDOCS.NSN` que aceita 8 prefixos (`000,001,002,010,011,099,100,999`).
3. [x] **Easter Egg 3: Integração Banco Real preservada em `BATCHCON.NSN`** — bloco comentado de leitura de retorno do Banco Real (cód. 356), mantido desde 18/09/2005 com nota *"BANCO REAL FOI ADQUIRIDO PELO SANTANDER EM 2007 — MANTER CODIGO PARA REFERENCIA HISTORICA"*.

## Resumo

- Total de mistérios encontrados: **14** (cota mínima 5 superada)
- Confiança alta: **8** (MYS-001, 002, 003, 004, 006, 007, 008, 013)
- Confiança média: **6** (MYS-005, 009, 010, 011, 012, 014)
- Confiança baixa: **0**
- Easter eggs encontrados: **3 / 3**

### Prioridade para escalonamento ao PO/Estágio 2

| Prioridade | Mistério                                                 | Ação no Estágio 2                                            |
| ---------- | -------------------------------------------------------- | ------------------------------------------------------------ |
| 🔴 P0      | MYS-002 (arredondamento)                                 | ADR obrigatório antes de qualquer cálculo monetário em Java  |
| 🔴 P0      | MYS-001 (divergência batch × online)                     | Decisão de escopo: padronizar em CALCDSCT no v1?             |
| 🔴 P0      | MYS-003 (IPCA 2012)                                      | Fonte de IPCA externa (BCB API) ou backlog explícito         |
| 🟠 P1      | MYS-004 (FATOR-K), MYS-006 (região 99), MYS-008 (CPF)    | Documentar como REQ-LEG ou marcar como `[GREENFIELD]`        |
| 🟡 P2      | MYS-005, 007, 009, 010, 011, 012, 013, 014               | Cobrir em EARS com `source_legacy:` e nota explícita         |
````


