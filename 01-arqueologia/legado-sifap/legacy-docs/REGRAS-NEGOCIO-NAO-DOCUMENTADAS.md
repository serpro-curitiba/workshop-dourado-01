<!-- markdownlint-disable MD013 MD025 MD026 MD028 MD029 MD034 MD040 MD051 MD060 -->

# Regras de Negócio Não Documentadas — SIFAP

> **Classificação:** Documento Interno — SUPDE/DESIF
> **Data de levantamento:** 27/05/2026
> **Fonte:** Engenharia reversa direta do código-fonte Natural (.NSN)
> **Status:** Complementa (não substitui) `RN-SIFAP-2012-parcial.doc` e `MANUAL-TECNICO-SIFAP-2008.md`

---

## 1. Contexto

O `README.md` do SIFAP (seção 9.2) registra que **diversas regras de negócio críticas foram implementadas diretamente nos programas Natural sem documentação correspondente**, especialmente nos módulos de **cálculo** (`CALCBENF`, `CALCCORR`, `CALCDSCT`) e no **batch mensal** (`BATCHPGT`).

Este documento cataloga **10 requisitos funcionais não documentados** identificados por leitura direta do código-fonte. Cada item indica o arquivo `.NSN` e o intervalo de linhas onde a regra reside — referência obrigatória para escrita de EARS no Estágio 2 (`source_legacy:`).

> **Atenção:** estas regras **não foram homologadas** por nenhum normativo recuperável. Em caso de dúvida sobre a vigência ou intenção original, escalar para SUPDE/DESIF antes de replicar na modernização.

---

## 2. Matriz de Requisitos

| ID         | Regra                                            | Arquivo fonte | Linhas (aprox.) | Confiança |
| ---------- | ------------------------------------------------ | ------------- | --------------- | --------- |
| REQ-LEG-01 | Fator regional por UF (tabela 27 posições)       | CALCBENF.NSN  | 86–113          | ALTA      |
| REQ-LEG-02 | Fator familiar por nº de dependentes (3 faixas)  | CALCBENF.NSN  | 185–196         | ALTA      |
| REQ-LEG-03 | Fator renda familiar (5 faixas decrescentes)     | CALCBENF.NSN  | 116–125         | ALTA      |
| REQ-LEG-04 | Fator idade (idoso/criança/adulto)               | CALCBENF.NSN  | 201–213         | ALTA      |
| REQ-LEG-05 | Fórmula composta do benefício mensal             | CALCBENF.NSN  | 220–226         | ALTA      |
| REQ-LEG-06 | 13º salário em dezembro com fórmula própria      | CALCBENF.NSN  | 235–242         | ALTA      |
| REQ-LEG-07 | Abono natalino 15% para programas tipo 'A'       | CALCBENF.NSN  | 245–252         | MÉDIA     |
| REQ-LEG-08 | Contribuição social progressiva (4 faixas)       | CALCDSCT.NSN  | 50–57           | ALTA      |
| REQ-LEG-09 | Teto 30% e tipos de desconto (C/I/J/P/S/A)       | CALCDSCT.NSN  | 141–189         | ALTA      |
| REQ-LEG-10 | Correção retroativa via IPCA + flag idempotência | CALCCORR.NSN  | (programa todo) | MÉDIA     |

---

## 3. Detalhamento

### REQ-LEG-01 — Fator Regional por UF

- **Arquivo:** `natural-programs/CALCBENF.NSN` (L86–L113), replicado em `BATCHPGT.NSN` (L130–L156)
- **Descrição:** Multiplicador regional aplicado ao valor base do benefício, armazenado em tabela hardcoded `#TAB-REG(27)`.
- **Valores:**
  - Faixa: `1.0300` (RS) até `1.4000` (MA)
  - UF de referência (ES, índice 15) = `1.0000`
  - Posições 26 e 27 marcadas como "reserva" (valor `1.0000`)
  - Código de região fora de 1–25 → fallback `1.0000` sem alerta
- **Risco:** Comentários inline (`/* AC */`, `/* MA */`...) **não batem** com a numeração regional declarada no cabeçalho do programa.

### REQ-LEG-02 — Fator Familiar por Número de Dependentes

- **Arquivo:** `natural-programs/CALCBENF.NSN` (L185–L196)
- **Descrição:** Multiplicador adicional por número de dependentes vinculados ao titular.
- **Faixas:**
  - 0 dependentes → `1.0000`
  - 1 a 2 dependentes → `1.0000 + (N × 0.05)`
  - 3 a 4 dependentes → `1.1000 + ((N − 2) × 0.03)`
  - 5 ou mais → `1.1600 + ((N − 4) × 0.02)`
- **Risco:** Curva degressiva sem teto. Beneficiário com 30 dependentes alcança fator ≈ 1.68.

### REQ-LEG-03 — Fator Renda Familiar

- **Arquivo:** `natural-programs/CALCBENF.NSN` (L116–L125)
- **Descrição:** Multiplicador inversamente proporcional à renda familiar declarada.
- **Faixas:**

  | Teto da faixa (R$) | Fator  |
  | ------------------ | ------ |
  | 300,00             | 1.0000 |
  | 600,00             | 0.8500 |
  | 1.000,00           | 0.7000 |
  | 1.500,00           | 0.5500 |
  | 9.999,99           | 0.4000 |

- **Risco:** Faixas congeladas desde 2013 — não acompanharam inflação nem salário mínimo.

### REQ-LEG-04 — Fator Idade

- **Arquivo:** `natural-programs/CALCBENF.NSN` (L201–L213)
- **Regra:**
  - Idade ≥ 65 → `1.1500`
  - Idade ≥ 60 → `1.1000`
  - Idade < 18 → `1.0500`
  - Demais → `1.0000`
- **Risco:** Idade calculada apenas pelo ano (`#IDADE = #ANO − #ANO-NASC`), ignorando mês/dia. O beneficiário "vira" idoso em 1º de janeiro.

### REQ-LEG-05 — Fórmula Composta do Benefício Mensal

- **Arquivo:** `natural-programs/CALCBENF.NSN` (L220–L226)
- **Fórmula:**

  $$VLR\_BRUTO = VLR\_BASE \times F_{reg} \times F_{fam} \times F_{rnd} \times F_{idade} \times (1 + F_{reaj})$$

- **Risco:** Ordem das multiplicações afeta o truncamento final para 2 casas (via `* 100 / 100`). Reordenar produz centavos diferentes — sensível a portabilidade para `BigDecimal`.

### REQ-LEG-06 — 13º Salário em Dezembro

- **Arquivo:** `natural-programs/CALCBENF.NSN` (L235–L242)
- **Regra:** Quando `#MES = 12`, soma ao bruto um valor de 13º calculado por **fórmula distinta**:

  $$VLR\_13 = VLR\_BASE \times F_{reg} \times F_{idade}$$

- Não inclui `F_fam` nem `F_rnd`. Campo `TIPO-PGTO` passa de `'N'` para `'D'`.
- **Risco:** Beneficiários com muitos dependentes recebem 13º proporcionalmente menor que o benefício mensal — efeito não documentado em normativo.

### REQ-LEG-07 — Abono Natalino 15% (programas tipo 'A')

- **Arquivo:** `natural-programs/CALCBENF.NSN` (L245–L252)
- **Regra:** Em dezembro, quando o programa social tem `TIPO = 'A'`, soma 15% do benefício mensal como abono. Demais tipos não recebem.
- **Risco:** O significado de `TIPO = 'A'` no DDM `PROGRAMA-SOCIAL` **não está documentado**. Constantes hardcoded sem rastreabilidade normativa.

### REQ-LEG-08 — Contribuição Social Progressiva

- **Arquivo:** `natural-programs/CALCDSCT.NSN` (L50–L57, subrotina `CALC-CONTRIB-SOCIAL`)
- **Faixas:**

  | Valor bruto até | Alíquota |
  | --------------- | -------- |
  | R$ 500,00       | 3%       |
  | R$ 1.000,00     | 5%       |
  | R$ 2.000,00     | 7%       |
  | Acima           | 9%       |

- **Risco crítico:** `BATCHPGT` **ignora** essa tabela e aplica desconto fixo de 3% no ciclo mensal (ver Mistério #1 abaixo).

### REQ-LEG-09 — Teto 30% e Tipos de Desconto

- **Arquivo:** `natural-programs/CALCDSCT.NSN` (L141–L189, bloco `DECIDE ON FIRST VALUE OF #TIPO-DSCT`)
- **Regra:** A soma de descontos não pode exceder **30% do valor bruto**, **exceto** desconto judicial.
- **Tipos suportados:**

  | Código | Tipo           | Comportamento                    |
  | ------ | -------------- | -------------------------------- |
  | `C`    | Contribuição   | Tabela progressiva (REQ-LEG-08)  |
  | `I`    | Imposto retido | Percentual sobre o bruto         |
  | `J`    | Judicial       | Valor fixo ou %, **sem teto**    |
  | `P`    | Pensão         | Valor fixo ou %                  |
  | `S`    | Sindical       | **1% fixo** do bruto (hardcoded) |
  | `A`    | Administrativo | Valor fixo ou %                  |

- Vigência controlada por `DT-INICIO-DSCT` / `DT-FIM-DSCT` no PE group `DESCONTOS`.
- **Risco:** Ordem dos itens no PE group altera o resultado quando o teto é atingido (descontos posteriores são truncados).

### REQ-LEG-10 — Correção Retroativa via IPCA Acumulado

- **Arquivo:** `natural-programs/CALCCORR.NSN` (programa inteiro)
- **Fórmula:**

  $$VLR\_CORR = VLR\_ORIG \times \prod_{i=mes\_pgto}^{mes\_hoje}(1 + IPCA_i)$$

- **Detalhes:**
  - Tabela `#IPCA-ANO(10,12)` carregada apenas para os anos **2010, 2011 e 2012**. Anos posteriores produzem fator `1.0` silenciosamente.
  - Flag `IND-CORRIGIDO = 'S'` impede reprocessamento (idempotência).
  - Bloco comentado preserva fatores do **Plano Verão (1989–1991)** com multiplicadores `2.7500` e `1.4289` — marcado como "NAO REMOVER (HISTORICO)".
- **Risco crítico:** Solicitações de correção para competência ≥ 2013 retornam diferença zero **sem erro** — anomalia silenciosa.

---

## 4. Mistérios Associados (não são requisitos, mas devem ser registrados)

Itens identificados durante a engenharia reversa que merecem entrada em `01-arqueologia/mysteries-found.md`:

1. **Divergência BATCHPGT × CALCDSCT** — o ciclo mensal duplica fórmulas inline e aplica desconto simplificado de 3%, ignorando REQ-LEG-08 e REQ-LEG-09. `BATCHPGT.NSN` (L304–L380).
2. **Truncamento manual `* 100 / 100`** em todos os programas de cálculo — não é arredondamento bancário; produz centavos diferentes da convenção `BigDecimal.HALF_EVEN`.
3. **Ordenação obrigatória por CPF no batch** — comentário em `BATCHPGT.NSN` (L260–L264) afirma que "sistemas downstream dependem desta ordenação", sem identificar quais.
4. **Easter egg do Plano Verão** — bloco comentado em `CALCCORR.NSN` (L96–L108) com instrução explícita "NAO REMOVER (HISTORICO)".

---

## 5. Uso na Modernização

1. **Estágio 2 — EARS:** cada `REQ-LEG-NN` acima deve gerar pelo menos um `REQ-ID` em `02-spec-moderna/` com linha `source_legacy:` apontando para o `.NSN` e o intervalo de linhas listado nas seções 2 e 3.
2. **Estágio 2 — ADRs:** decisões a registrar:
   - Arredondamento bancário (`HALF_EVEN`) vs. truncamento legado.
   - Tratar divergência `BATCHPGT` × `CALCDSCT` como bug histórico (corrigir) ou comportamento intencional (preservar).
   - Política para anos de IPCA ausentes (REQ-LEG-10).
3. **Estágio 3 — Testes de equivalência:** os 10 requisitos formam o núcleo dos casos de teste paralelos legado × Java.

---

## 6. Referências

- [`README.md`](../README.md) — visão geral do SIFAP (seção 9 alerta para regras só no código)
- [`COMO-LER-NATURAL.md`](../COMO-LER-NATURAL.md) — sintaxe Natural para leitura dos `.NSN`
- [`natural-programs/CALCBENF.NSN`](../natural-programs/CALCBENF.NSN) — REQ-LEG-01 a REQ-LEG-07
- [`natural-programs/CALCDSCT.NSN`](../natural-programs/CALCDSCT.NSN) — REQ-LEG-08, REQ-LEG-09
- [`natural-programs/CALCCORR.NSN`](../natural-programs/CALCCORR.NSN) — REQ-LEG-10
- [`natural-programs/BATCHPGT.NSN`](../natural-programs/BATCHPGT.NSN) — mistério #1, #3
- [`../../LEGACY-EXPLORATION-CHECKLIST.md`](../../LEGACY-EXPLORATION-CHECKLIST.md) — gate do Estágio 2
- [`../../mysteries-found.md`](../../mysteries-found.md) — catálogo de mistérios da equipe

---

**Registrado por:** Engenharia reversa assistida por IA (GitHub Copilot)
**Revisar antes de:** abrir o Estágio 2 (Spec Moderna)
