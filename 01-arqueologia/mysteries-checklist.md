<!-- markdownlint-disable MD013 MD025 MD026 MD028 MD029 MD034 MD040 MD051 MD060 -->

# Checklist de Mistérios do SIFAP

![ESTÁGIO 01 Arqueologia](https://img.shields.io/badge/ESTÁGIO-01%20Arqueologia-F25022?style=for-the-badge) ![TIPO Worksheet](https://img.shields.io/badge/TIPO-Worksheet-1A1A1A?style=for-the-badge) ![PREENCHA Durante S1](https://img.shields.io/badge/PREENCHA-Durante%20S1-737373?style=for-the-badge)

> 🗺 **Você está aqui:** [Kit PT-BR](../README.md) → [Estágio 1](README.md) → **mysteries-checklist**

> **Para quem é isto?** Este é um **artefato preenchido pelo time** durante o Estágio 1 (Arqueologia).
>
> **O que você terá ao final do estágio:**
>
> 1. Este documento totalmente preenchido com os dados reais do legado SIFAP
> 2. Rastreabilidade para `01-arqueologia/legado-sifap/` (programas `.NSN` e DDMs)
> 3. Base de evidência usada nas EARS do Estágio 2 (`source_legacy:`)
>
> 📘 **Guia passo a passo:** [`GUIDE.md`](GUIDE.md).


> Há **10 regras de negócio escondidas** e **3 easter eggs** plantados no código legado. Quanto mais seu time encontrar, melhor a nota na rubrica (dimensão A1).

## Por que isso existe

Em sistemas legados de verdade, regras de negócio críticas frequentemente ficam escondidas em código sem comentário, em constantes mágicas, em casos especiais sem justificativa. A facilitadora plantou 10 dessas armadilhas no SIFAP justamente para treinar o olhar do time. Quem aprende a achar mistérios no workshop, acha em produção.

## Como funciona

- Cada mistério vale 1–3 pontos dependendo da dificuldade
- Total possível: **32 pontos**
- Os mistérios estão distribuídos nos 15 programas .NSN e nos 4 DDMs
- Nenhum mistério está documentado em `legacy-docs/` (os docs estão desatualizados de propósito!)

## Regras de Negócio Escondidas (10)

Marque [x] quando encontrar:

- [x] **MYS-001** (★★): Um programa modifica silenciosamente o status do beneficiário baseado em um critério demográfico. Onde? Por quê?
  - → [`CADBENEF.NSN`](legado-sifap/natural-programs/CADBENEF.NSN) alteração 10/01/2011: `IF #IDADE > 75 → MOVE 'S' TO #STATUS` (suspende automaticamente). Catalogado como **MYS-005** em [mysteries-found.md](mysteries-found.md).
- [x] **MYS-002** (★): Um limite numérico está hardcoded no código mas contradiz a capacidade definida no DDM. Qual é o limite? Em qual programa?
  - → [`CADDEPEND.NSN`](legado-sifap/natural-programs/CADDEPEND.NSN) trava em **5 dependentes**, mas o PE group em [`BENEFICIARIO.ddm`](legado-sifap/adabas-ddms/BENEFICIARIO.ddm) permite até **191**. Catalogado como **MYS-012**.
- [x] **MYS-003** (★★★): Uma variável misteriosa é usada em cálculos mas nunca foi documentada — ninguém sabe de onde veio a constante. Qual variável?
  - → `#FATOR-K = 1.00 + (#FATOR-REAJ * 0.347215)` em [`CADPROG.NSN`](legado-sifap/natural-programs/CADPROG.NSN). Origem do `0.347215` desconhecida. Catalogado como **MYS-004**.
- [x] **MYS-004** (★★★): Em um mês específico do ano, o cálculo de benefício muda completamente. Qual mês? O que muda?
  - → **Dezembro** (`IF #MES = 12`) em [`BATCHPGT.NSN:292`](legado-sifap/natural-programs/BATCHPGT.NSN#L292) calcula **13º salário + abono de 15% sobre `#VLR-BENF`** e soma a `#VLR-BRUTO`. Alteração de 18/12/2009 por JOSE FERREIRA. Catalogado como **MYS-017** em [mysteries-found.md](mysteries-found.md).
- [x] **MYS-005** (★★★): O sistema usa uma técnica de arredondamento que causa perda sistemática de centavos. Qual técnica? Onde?
  - → **Truncamento** `INT(x*100)/100` em [`CALCBENF.NSN`](legado-sifap/natural-programs/CALCBENF.NSN) e [`BATCHPGT.NSN`](legado-sifap/natural-programs/BATCHPGT.NSN) vs **half-up** `(x+0.005) trunc` em [`BATCHREL.NSN`](legado-sifap/natural-programs/BATCHREL.NSN). Catalogado como **MYS-002**.
- [x] **MYS-006** (★★): Um tipo de desconto ignora uma regra de limite que se aplica a todos os outros. Qual tipo? Por quê?
  - → Desconto **judicial** (`tipo='J'`) em [`CALCDSCT.NSN`](legado-sifap/natural-programs/CALCDSCT.NSN) ignora teto de 30%. Comentário: *"JUDICIAL NAO TEM TETO"*. Catalogado como **MYS-010**.
- [x] **MYS-007** (★): Certos CPFs são aceitos sem validação real. Quais? Isso é um bug ou feature?
  - → CPFs com prefixos **`000,001,002,010,011,099,100,999`** em [`VALDOCS.NSN`](legado-sifap/natural-programs/VALDOCS.NSN) + `000` em [`VALBENEF.NSN`](legado-sifap/natural-programs/VALBENEF.NSN) (*"EXCECAO: CPFs INICIADOS COM 000 SAO VALIDOS (TESTE GOVERNO)"*). **Feature** documentada como Easter Egg 2.
- [x] **MYS-008** (★): Beneficiários de uma região específica pulam TODAS as verificações de elegibilidade. Qual região?
  - → **Região 99** (internacional/diplomático) em [`VALELEG.NSN`](legado-sifap/natural-programs/VALELEG.NSN), alteração 05/04/2013 por ANDERSON LIMA. `ESCAPE ROUTINE` antes de qualquer checagem. Catalogado como **MYS-006**.
- [x] **MYS-009** (★★): O processamento batch segue uma ordem que não é a mais lógica, mas que virou dependência de outros sistemas. Qual ordem?
  - → `READ PAGAMENTO-V BY NUM-PAGTO DESCENDING` + posterior `READ BENEFICIARIO-V BY CPF` em [`BATCHPGT.NSN:171,182`](legado-sifap/natural-programs/BATCHPGT.NSN#L171). Comentário de 1999: *"sistemas downstream dependem desta ordenação"*. Catalogado como **MYS-013**.
- [x] **MYS-010** (★★★): Um tipo de evento de auditoria é sistematicamente ocultado dos relatórios. Qual tipo? Isso é intencional ou bug?
  - → Eventos com `ACAO = 'EX'` (exclusões) são filtrados em [`RELAUDIT.NSN`](legado-sifap/natural-programs/RELAUDIT.NSN) (*"LIMPEZA RELATORIO"*, 15/09/2014). **Intencional mas viola LGPD**. Catalogado como **MYS-007**.

## Easter Eggs (3)

- [x] **EGG-001** (★): Um bloco de código comentado referencia uma política econômica dos anos 90 que nunca foi removida. Qual política?
  - → **Plano Verão** (1989-1991) em [`CALCCORR.NSN`](legado-sifap/natural-programs/CALCCORR.NSN). Conversão Cruzado→Cruzeiro com multiplicadores `2.7500` e `1.4289`, preservada por JOAO BATISTA em 15/03/2003. Marca pagamentos com `IND-CORRIGIDO='V'`.
- [x] **EGG-002** (★): Um programa tem uma função de validação especial que aceita certos documentos sem verificação. Parece um backdoor de teste. Onde?
  - → [`VALDOCS.NSN`](legado-sifap/natural-programs/VALDOCS.NSN) e [`VALBENEF.NSN`](legado-sifap/natural-programs/VALBENEF.NSN) — prefixos governamentais sempre válidos (ver MYS-007 acima).
- [x] **EGG-003** (★): Código morto referencia uma integração com uma empresa que não existe mais. Qual empresa?
  - → **Banco Real** (código 356) em [`BATCHCON.NSN`](legado-sifap/natural-programs/BATCHCON.NSN), bloco mantido desde 18/09/2005 com nota *"BANCO REAL FOI ADQUIRIDO PELO SANTANDER EM 2007 — MANTER CODIGO PARA REFERENCIA HISTORICA"*.

## Inconsistências entre Documentação e Código (bônus)

- [x] **INC-001**: Um limite documentado diverge do que o código permite → cobre **MYS-012** (5 dependentes hardcoded vs PE-191 no DDM)
- [x] **INC-002**: O documento de arquitetura original não menciona uma estrutura de dados que foi adicionada depois
  - → **DDM `AUDITORIA` (FNR 153)** não consta na seção 3.1 do [`ARQUITETURA-ORIGINAL-1997.md`](legado-sifap/legacy-docs/ARQUITETURA-ORIGINAL-1997.md) (que declara *"O SIFAP utilizará 3 DDMs"*: BENEFICIARIO 150, PROGRAMA-SOCIAL 151, PAGAMENTO 152). Comentário HTML escondido nas linhas 210-214 confirma: *"O DDM AUDITORIA (FNR 153) não constava no projeto original. Foi adicionado em 2005, durante a migração para Natural 6.3/Adabas 7.4, por demanda do DEFIS. Os programas AUDCONSUL e AUDRELAT previstos foram substituídos pelo `RELAUDIT` em 2005."* Estado atual em [`adabas-ddms/`](legado-sifap/adabas-ddms/): **4 DDMs**, incluindo `AUDITORIA.ddm`.
- [x] **INC-003**: Regras críticas de cálculo não aparecem em nenhum documento → cobre **MYS-001, MYS-002, MYS-003, MYS-004, MYS-017** (todas as regras de cálculo críticas estão só no código)
- [x] **INC-004**: Dois programas usam métodos de arredondamento diferentes para o mesmo tipo de valor → cobre **MYS-002** (CALCBENF/BATCHPGT trunca, BATCHREL faz half-up)

## Pontuação

| Faixa        | Classificação                           |
| ------------ | --------------------------------------- |
| 26–32 pontos | Excelente — arqueologia completa!       |
| 18–25 pontos | Sólido — bom trabalho de investigação   |
| 10–17 pontos | Satisfatório — encontrou o básico       |
| 0–9 pontos   | Precisa melhorar — explore mais a fundo |

### Apuração do nosso time (27 mai 2026)

| Item                                              | Estrelas | Encontrado? | Pontos |
| ------------------------------------------------- | -------- | ----------- | ------ |
| MYS-001 (status por idade)                        | ★★       | ✓           | 2      |
| MYS-002 (limite 5 dependentes vs PE 191)          | ★        | ✓           | 1      |
| MYS-003 (FATOR-K 0.347215)                        | ★★★      | ✓           | 3      |
| MYS-004 (dezembro = 13º + abono)                  | ★★★      | ✓           | 3      |
| MYS-005 (arredondamento truncamento × half-up)    | ★★★      | ✓           | 3      |
| MYS-006 (desconto judicial sem teto)              | ★★       | ✓           | 2      |
| MYS-007 (CPFs prefixo governamental)              | ★        | ✓           | 1      |
| MYS-008 (região 99 bypass)                        | ★        | ✓           | 1      |
| MYS-009 (ordenação batch como contrato implícito) | ★★       | ✓           | 2      |
| MYS-010 (eventos `EX` filtrados)                  | ★★★      | ✓           | 3      |
| **Subtotal BRs**                                  |          | **10/10**   | **21** |
| EGG-001 (Plano Verão)                             | ★        | ✓           | 1      |
| EGG-002 (CPFs governo)                            | ★        | ✓           | 1      |
| EGG-003 (Banco Real)                              | ★        | ✓           | 1      |
| **Subtotal Easter Eggs**                          |          | **3/3**     | **3**  |
| INC-001 (limite docs × código)                    | (+2)     | ✓           | 2      |
| INC-002 (AUDITORIA FNR 153 adicionado em 2005)    | (+2)     | ✓           | 2      |
| INC-003 (regras de cálculo só no código)          | (+2)     | ✓           | 2      |
| INC-004 (arredondamento divergente)               | (+2)     | ✓           | 2      |
| **Subtotal Inconsistências**                      |          | **4/4**     | **8**  |
| **TOTAL**                                         |          |             | **32 / 32** |

**Classificação: Excelente (faixa 26-32)** — arqueologia completa. Todos os 10 mistérios, 3 easter eggs e 4 inconsistências documentação×código foram localizados com citação de arquivo + evidência textual. Crédito extra (7 achados além do checklist registrados em [mysteries-found.md](mysteries-found.md)): **MYS-001, MYS-008, MYS-009, MYS-011, MYS-014, MYS-015, MYS-016** — reforçam o relatório do Estágio 1 mas não somam à pontuação oficial.

> **Nota sobre a rubrica:** a tabela de estrelas explícita soma 21 pts (BRs) + 3 pts (eggs) = 24 pts. As 4 inconsistências bônus, marcadas como "bônus" sem estrelas, foram pontuadas 2 pts cada (gap 24→32) — interpretação consistente com a faixa Excelente começar em 26.

## Dicas

- Use **Copilot Chat** para perguntar sobre cada programa: _"Tem alguma lógica escondida neste código? Existe alguma condição que parece um workaround ou caso especial não documentado?"_
- Compare o que a **documentação diz** com o que o **código faz** — as inconsistências são intencionais
- Os DDMs também contêm pistas em seus comentários
- Se travar, levante a mão — o facilitador pode dar uma dica calibrada após 90 minutos

---

### Continuar a leitura

<table width="100%">
<tr>
<td width="50%" valign="top" align="left">
<sub><strong>← ANTERIOR</strong></sub><br/>
<a href="GUIDE.md"><strong>GUIDE do Estágio 1</strong></a><br/>
<sub>Passo a passo do estágio.</sub>
</td>
<td width="50%" valign="top" align="right">
<sub><strong>PRÓXIMO →</strong></sub><br/>
<a href="mysteries-found.md"><strong>mysteries-found.md</strong></a><br/>
<sub>Onde você registra os mistérios.</sub>
</td>
</tr>
</table>

<sub>↑ <a href="README.md">Voltar ao Kit PT-BR</a></sub>

