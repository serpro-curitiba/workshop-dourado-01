<!-- markdownlint-disable MD013 MD025 MD026 MD028 MD029 MD034 MD040 MD051 MD060 -->

# Mapa de Dependências — SIFAP Legado

![ESTÁGIO 01 Arqueologia](https://img.shields.io/badge/ESTÁGIO-01%20Arqueologia-F25022?style=for-the-badge) ![TIPO Worksheet](https://img.shields.io/badge/TIPO-Worksheet-1A1A1A?style=for-the-badge) ![PREENCHA Durante S1](https://img.shields.io/badge/PREENCHA-Durante%20S1-737373?style=for-the-badge)

> 🗺 **Você está aqui:** [Kit PT-BR](../README.md) → [Estágio 1](README.md) → **dependency-map**

> **Para quem é isto?** Este é um **artefato preenchido pelo time** durante o Estágio 1 (Arqueologia).
>
> **O que você terá ao final do estágio:**
>
> 1. Este documento totalmente preenchido com os dados reais do legado SIFAP
> 2. Rastreabilidade para `01-arqueologia/legado-sifap/` (programas `.NSN` e DDMs)
> 3. Base de evidência usada nas EARS do Estágio 2 (`source_legacy:`)
>
> 📘 **Guia passo a passo:** [`GUIDE.md`](GUIDE.md).


- **Escopo:** `legado-sifap/natural-programs/` (15 `.NSN`) + `legado-sifap/adabas-ddms/` (4 `.ddm`).
- **Modo:** recursivo dentro do escopo (todo `CALLNAT` seria seguido — não houve nenhum).
- **Gerado por:** `/map-dependencies` no agente `@archaeologist` em 27 mai 2026.
- **Toda aresta abaixo tem arquivo + linha citados.** Nada foi inferido por nome.

Diagrama exportado em [dependency-map.mmd](dependency-map.mmd).

## Arestas Programa-para-Programa

| Origem | Alvo | Tipo | Arquivo | Linha |
|--------|------|------|---------|-------|
| — | — | — | — | — |

**Não há arestas inter-program.** Buscas executadas no escopo:

- `CALLNAT` → 0 ocorrências
- `INCLUDE` → 0 ocorrências
- `CALL`, `FETCH`, `COPY` → 0 ocorrências

Implicação: cada um dos 15 programas é uma unidade de compilação independente; toda integração entre eles é **indireta, via dados Adabas**. Sinal forte para o Estágio 2 — bounded contexts emergem do uso compartilhado de DDM, não de cadeias de chamadas.

## Arestas Programa-para-Dados

DDM lógico ↔ arquivo físico:

- `BENEFICIARIO-V` → [legado-sifap/adabas-ddms/BENEFICIARIO.ddm](legado-sifap/adabas-ddms/BENEFICIARIO.ddm)
- `PAGAMENTO-V` → [legado-sifap/adabas-ddms/PAGAMENTO.ddm](legado-sifap/adabas-ddms/PAGAMENTO.ddm)
- `PROGRAMA-V` → [legado-sifap/adabas-ddms/PROGRAMA-SOCIAL.ddm](legado-sifap/adabas-ddms/PROGRAMA-SOCIAL.ddm)
- `AUDITORIA-V` → [legado-sifap/adabas-ddms/AUDITORIA.ddm](legado-sifap/adabas-ddms/AUDITORIA.ddm)

| Programa | DDM | Operação | Arquivo | Linha |
|----------|-----|----------|---------|-------|
| CONSBENF | BENEFICIARIO | FIND (CPF) | [CONSBENF.NSN](legado-sifap/natural-programs/CONSBENF.NSN#L88) | 88 |
| CONSBENF | BENEFICIARIO | FIND (NIS) | [CONSBENF.NSN](legado-sifap/natural-programs/CONSBENF.NSN#L92) | 92 |
| CONSBENF | PAGAMENTO | READ (BY CPF-BENEF) | [CONSBENF.NSN](legado-sifap/natural-programs/CONSBENF.NSN#L151) | 151 |
| VALELEG | BENEFICIARIO | FIND (CPF) | [VALELEG.NSN](legado-sifap/natural-programs/VALELEG.NSN#L70) | 70 |
| VALELEG | PROGRAMA-SOCIAL | FIND (COD-PROGRAMA) | [VALELEG.NSN](legado-sifap/natural-programs/VALELEG.NSN#L88) | 88 |
| CADBENEF | BENEFICIARIO | FIND (CPF) | [CADBENEF.NSN](legado-sifap/natural-programs/CADBENEF.NSN#L139) | 139 |
| CADBENEF | BENEFICIARIO | STORE | [CADBENEF.NSN](legado-sifap/natural-programs/CADBENEF.NSN#L197) | 197 |
| CADBENEF | BENEFICIARIO | FIND (re-leitura pós-STORE) | [CADBENEF.NSN](legado-sifap/natural-programs/CADBENEF.NSN#L201) | 201 |
| CADBENEF | BENEFICIARIO | UPDATE | [CADBENEF.NSN](legado-sifap/natural-programs/CADBENEF.NSN#L213) | 213 |
| CADDEPEND | BENEFICIARIO | FIND (CPF titular) | [CADDEPEND.NSN](legado-sifap/natural-programs/CADDEPEND.NSN#L46) | 46 |
| CADDEPEND | BENEFICIARIO | FIND (CPF titular) | [CADDEPEND.NSN](legado-sifap/natural-programs/CADDEPEND.NSN#L95) | 95 |
| CADDEPEND | BENEFICIARIO | FIND (CPF titular) | [CADDEPEND.NSN](legado-sifap/natural-programs/CADDEPEND.NSN#L110) | 110 |
| CADDEPEND | BENEFICIARIO | UPDATE | [CADDEPEND.NSN](legado-sifap/natural-programs/CADDEPEND.NSN#L120) | 120 |
| CADPROG | PROGRAMA-SOCIAL | FIND (COD-PROGRAMA) | [CADPROG.NSN](legado-sifap/natural-programs/CADPROG.NSN#L77) | 77 |
| CADPROG | PROGRAMA-SOCIAL | STORE | [CADPROG.NSN](legado-sifap/natural-programs/CADPROG.NSN#L102) | 102 |
| CADPROG | PROGRAMA-SOCIAL | FIND (re-leitura pós-STORE) | [CADPROG.NSN](legado-sifap/natural-programs/CADPROG.NSN#L109) | 109 |
| CALCBENF | BENEFICIARIO | FIND (CPF) | [CALCBENF.NSN](legado-sifap/natural-programs/CALCBENF.NSN#L148) | 148 |
| CALCBENF | PROGRAMA-SOCIAL | FIND (via BENEFICIARIO.COD-PROGRAMA) | [CALCBENF.NSN](legado-sifap/natural-programs/CALCBENF.NSN#L167) | 167 |
| CALCBENF | PAGAMENTO | STORE | [CALCBENF.NSN](legado-sifap/natural-programs/CALCBENF.NSN#L286) | 286 |
| CALCDSCT | PAGAMENTO | FIND (NUM-PAGTO) | [CALCDSCT.NSN](legado-sifap/natural-programs/CALCDSCT.NSN#L74) | 74 |
| CALCDSCT | BENEFICIARIO | FIND (CPF) | [CALCDSCT.NSN](legado-sifap/natural-programs/CALCDSCT.NSN#L88) | 88 |
| CALCDSCT | BENEFICIARIO | FIND (CPF) | [CALCDSCT.NSN](legado-sifap/natural-programs/CALCDSCT.NSN#L108) | 108 |
| CALCDSCT | PAGAMENTO | FIND (NUM-PAGTO) | [CALCDSCT.NSN](legado-sifap/natural-programs/CALCDSCT.NSN#L179) | 179 |
| CALCDSCT | PAGAMENTO | UPDATE | [CALCDSCT.NSN](legado-sifap/natural-programs/CALCDSCT.NSN#L181) | 181 |
| CALCCORR | PAGAMENTO | READ (BY CPF-BENEF) | [CALCCORR.NSN](legado-sifap/natural-programs/CALCCORR.NSN#L128) | 128 |
| CALCCORR | PAGAMENTO | UPDATE | [CALCCORR.NSN](legado-sifap/natural-programs/CALCCORR.NSN#L162) | 162 |
| BATCHPGT | PAGAMENTO | READ (BY NUM-PAGTO DESC) | [BATCHPGT.NSN](legado-sifap/natural-programs/BATCHPGT.NSN#L171) | 171 |
| BATCHPGT | BENEFICIARIO | READ (BY CPF) | [BATCHPGT.NSN](legado-sifap/natural-programs/BATCHPGT.NSN#L182) | 182 |
| BATCHPGT | PAGAMENTO | FIND (duplicidade) | [BATCHPGT.NSN](legado-sifap/natural-programs/BATCHPGT.NSN#L202) | 202 |
| BATCHPGT | PROGRAMA-SOCIAL | FIND (via BENEFICIARIO.COD-PROGRAMA) | [BATCHPGT.NSN](legado-sifap/natural-programs/BATCHPGT.NSN#L214) | 214 |
| BATCHPGT | PAGAMENTO | STORE | [BATCHPGT.NSN](legado-sifap/natural-programs/BATCHPGT.NSN#L335) | 335 |
| BATCHCON | AUDITORIA | READ (BY SEQ-AUDIT DESC) | [BATCHCON.NSN](legado-sifap/natural-programs/BATCHCON.NSN#L88) | 88 |
| BATCHCON | PAGAMENTO | FIND (NUM-PAGTO) | [BATCHCON.NSN](legado-sifap/natural-programs/BATCHCON.NSN#L139) | 139 |
| BATCHCON | PAGAMENTO | FIND (NUM-PAGTO) | [BATCHCON.NSN](legado-sifap/natural-programs/BATCHCON.NSN#L173) | 173 |
| BATCHCON | PAGAMENTO | UPDATE | [BATCHCON.NSN](legado-sifap/natural-programs/BATCHCON.NSN#L178) | 178 |
| BATCHCON | PAGAMENTO | FIND (NUM-PAGTO) | [BATCHCON.NSN](legado-sifap/natural-programs/BATCHCON.NSN#L182) | 182 |
| BATCHCON | PAGAMENTO | UPDATE | [BATCHCON.NSN](legado-sifap/natural-programs/BATCHCON.NSN#L185) | 185 |
| BATCHCON | PAGAMENTO | FIND (NUM-PAGTO) | [BATCHCON.NSN](legado-sifap/natural-programs/BATCHCON.NSN#L189) | 189 |
| BATCHCON | PAGAMENTO | UPDATE | [BATCHCON.NSN](legado-sifap/natural-programs/BATCHCON.NSN#L192) | 192 |
| BATCHCON | AUDITORIA | STORE (divergência) | [BATCHCON.NSN](legado-sifap/natural-programs/BATCHCON.NSN#L249) | 249 |
| BATCHCON | AUDITORIA | STORE (conciliação) | [BATCHCON.NSN](legado-sifap/natural-programs/BATCHCON.NSN#L268) | 268 |
| BATCHREL | PAGAMENTO | READ (BY COMPETENCIA) | [BATCHREL.NSN](legado-sifap/natural-programs/BATCHREL.NSN#L105) | 105 |
| BATCHREL | BENEFICIARIO | FIND (via PAGAMENTO.CPF-BENEF) | [BATCHREL.NSN](legado-sifap/natural-programs/BATCHREL.NSN#L112) | 112 |
| RELPGT | PAGAMENTO | READ (BY COMPETENCIA) | [RELPGT.NSN](legado-sifap/natural-programs/RELPGT.NSN#L82) | 82 |
| RELPGT | BENEFICIARIO | FIND (via PAGAMENTO.CPF-BENEF) | [RELPGT.NSN](legado-sifap/natural-programs/RELPGT.NSN#L104) | 104 |
| RELAUDIT | AUDITORIA | READ (BY DT-EVENTO) | [RELAUDIT.NSN](legado-sifap/natural-programs/RELAUDIT.NSN#L92) | 92 |

## Sub-rotinas internas (PERFORM)

Não geram arestas no grafo inter-program, mas indicam blocos de lógica nomeada que provavelmente viram métodos privados / componentes internos no Java moderno.

| Programa | PERFORM | Linha |
|----------|---------|-------|
| CONSBENF | MASCARA-CPF | [107](legado-sifap/natural-programs/CONSBENF.NSN#L107) |
| VALELEG | VERIF-ELEG-ESPECIFICA | [207](legado-sifap/natural-programs/VALELEG.NSN#L207) |
| VALBENEF | VALIDA-CPF-COMPLETO, VALIDA-DATA, VALIDA-NOME | [115](legado-sifap/natural-programs/VALBENEF.NSN#L115), [125](legado-sifap/natural-programs/VALBENEF.NSN#L125), [135](legado-sifap/natural-programs/VALBENEF.NSN#L135) |
| VALDOCS | VALIDA-CPF-DOC, VALIDA-RG, CHECK-DOC-ESPECIAL | [68](legado-sifap/natural-programs/VALDOCS.NSN#L68), [78](legado-sifap/natural-programs/VALDOCS.NSN#L78), [88](legado-sifap/natural-programs/VALDOCS.NSN#L88) |
| CADBENEF | VALIDA-CPF | [112](legado-sifap/natural-programs/CADBENEF.NSN#L112) |
| CADPROG | CONSULTA-PROG | [57](legado-sifap/natural-programs/CADPROG.NSN#L57) |
| CALCBENF | DET-FAIXA-RENDA | [202](legado-sifap/natural-programs/CALCBENF.NSN#L202) |
| CALCDSCT | CALC-CONTRIB-SOCIAL | [99](legado-sifap/natural-programs/CALCDSCT.NSN#L99) |
| CALCCORR | CALC-INDICE-ACUM | [149](legado-sifap/natural-programs/CALCCORR.NSN#L149) |
| BATCHPGT | DET-FAIXA-RENDA-BATCH | [262](legado-sifap/natural-programs/BATCHPGT.NSN#L262) |
| BATCHCON | GRAVA-AUDITORIA-DIVERG, GRAVA-AUDITORIA-CONC | [167](legado-sifap/natural-programs/BATCHCON.NSN#L167), [201](legado-sifap/natural-programs/BATCHCON.NSN#L201) |
| BATCHREL | IMPRIME-CABECALHO | [172](legado-sifap/natural-programs/BATCHREL.NSN#L172) |
| RELPGT | IMPRIME-SUBTOTAL, IMPRIME-CABECALHO | [94](legado-sifap/natural-programs/RELPGT.NSN#L94), [145](legado-sifap/natural-programs/RELPGT.NSN#L145) |
| RELAUDIT | IMPRIME-CAB-AUDIT | [165](legado-sifap/natural-programs/RELAUDIT.NSN#L165) |

> Nota: a busca retornou apenas as primeiras 20 ocorrências de `PERFORM`. Esta tabela cobre o conjunto representativo; o `/extract-business-rules` por programa fará a varredura completa.

## Referências Quebradas

Nenhuma. Como não há `CALLNAT` nem `INCLUDE`, não há alvos externos a verificar.

> ⚠️ A ausência total de chamadas inter-program é, por si, um sinal a investigar — pode indicar que o legado real continha `CALLNAT`s em arquivos não copiados para esta réplica didática, ou que cada programa foi escrito como executável independente. Registrar como mistério em [mysteries-found.md](mysteries-found.md).

## Observações

- **Programas no escopo:** 15
- **Arestas inter-program:** 0
- **Arestas program→data:** 46 únicas
- **DDM mais acessado (# de operações):** `PAGAMENTO-V` (≈ 19 ops), seguido de `BENEFICIARIO-V` (≈ 16 ops)
- **`AUDITORIA`:** lido por `RELAUDIT` e `BATCHCON`, mas só `BATCHCON` escreve (`STORE`) → único produtor de eventos de auditoria
- **`PROGRAMA-SOCIAL`:** acessado por 4 programas (VALELEG, CADPROG, BATCHPGT, CALCBENF); só `CADPROG` escreve
- **Programa mais conectado (degree em arestas de dados):** `BATCHCON` (10 ops) → candidato natural a serviço de conciliação dedicado no monólito modular
- **Programas sem acesso a dados:** `VALBENEF.NSN` e `VALDOCS.NSN` → validação pura (CPF, RG, datas, nome). Candidatos mais limpos a **utilitários de domínio sem repositório**, ideais para testes de equivalência no Estágio 3
- **Padrão FIND→STORE→FIND→UPDATE em CADBENEF/CADPROG:** sugere idempotência simulada no legado (re-leitura para confirmar persistência). Vale ADR no Estágio 2 sobre como modelar isso em JPA (provavelmente `saveAndFlush` + reload ou eventos de domínio).
- **Chaves estrangeiras implícitas detectadas:**
  - `PAGAMENTO.CPF-BENEF` ↔ `BENEFICIARIO.CPF` (CONSBENF, BATCHPGT, BATCHREL, CALCCORR, RELPGT, CALCDSCT)
  - `BENEFICIARIO.COD-PROGRAMA` ↔ `PROGRAMA-SOCIAL.COD-PROGRAMA` (BATCHPGT, CALCBENF)

  Relações naturais a modelar como `@ManyToOne` na JPA.

## Dependências Circulares

- Não aplicável: grafo inter-program é vazio.

## Programas Órfãos / Pontos de Entrada

- Como não existem arestas inter-program, **os 15 programas são todos pontos de entrada** (executáveis online via terminal 3270 ou submetidos como job batch).
- `VALBENEF` e `VALDOCS` são órfãos também do grafo de dados — sub-rotinas de validação que **deveriam** ser chamadas por algum programa de cadastro. Suspeita: CADBENEF tem `PERFORM VALIDA-CPF` interno em vez de `CALLNAT VALBENEF` — duplicação de lógica de validação. Registrar como mistério.

## Próximos passos sugeridos

1. Rodar `/extract-business-rules` em VALELEG, VALBENEF, VALDOCS, CALCBENF, CALCDSCT, CALCCORR (programas com maior densidade condicional).
2. Registrar em [mysteries-found.md](mysteries-found.md):
   - Ausência total de `CALLNAT`/`INCLUDE` — repositório completo?
   - `VALBENEF`/`VALDOCS` órfãos — quem deveria chamá-los?
3. Rodar `/catalog-mysteries` para consolidar os achados antes do `/discovery-report`.

---

### Continuar a leitura

<table width="100%">
<tr>
<td width="50%" valign="top" align="left">
<sub><strong>← ANTERIOR</strong></sub><br/>
<a href="business-rules-catalog.md"><strong>business-rules-catalog.md</strong></a><br/>
<sub>Catálogo de regras.</sub>
</td>
<td width="50%" valign="top" align="right">
<sub><strong>PRÓXIMO →</strong></sub><br/>
<a href="discovery-report.md"><strong>discovery-report.md</strong></a><br/>
<sub>Síntese final.</sub>
</td>
</tr>
</table>

<sub>↑ <a href="README.md">Voltar ao Kit PT-BR</a></sub>

