# Inventário Legado — SIFAP (equipe: _preencher_)

> Primeira passada do `@archaeologist-agent`, gerada por `/archaeology-kickoff` em **2026-05-27**. Baseada **somente em nomes e estrutura** — nenhum arquivo `.NSN` ou `.ddm` foi aberto. As hipóteses abaixo devem ser revistas conforme a equipe avança em `/extract-business-rules` e `/map-dependencies`.

## Estrutura de Pastas

```
01-arqueologia/legado-sifap/
├── COMO-LER-NATURAL.md
├── README.md
├── adabas-ddms/
│   ├── AUDITORIA.ddm
│   ├── BENEFICIARIO.ddm
│   ├── PAGAMENTO.ddm
│   ├── PROGRAMA-SOCIAL.ddm
│   └── README.md
├── legacy-docs/
│   ├── ARQUITETURA-ORIGINAL-1997.docx
│   ├── ARQUITETURA-ORIGINAL-1997.md
│   ├── MANUAL-TECNICO-SIFAP-2008.docx
│   ├── MANUAL-TECNICO-SIFAP-2008.md
│   ├── REGRAS-NEGOCIO-2012.docx
│   ├── REGRAS-NEGOCIO-2012.md
│   ├── REGRAS-NEGOCIO-NAO-DOCUMENTADAS.md
│   └── README.md
└── natural-programs/
    ├── BATCHCON.NSN
    ├── BATCHPGT.NSN
    ├── BATCHREL.NSN
    ├── CADBENEF.NSN
    ├── CADDEPEND.NSN
    ├── CADPROG.NSN
    ├── CALCBENF.NSN
    ├── CALCCORR.NSN
    ├── CALCDSCT.NSN
    ├── CONSBENF.NSN
    ├── RELAUDIT.NSN
    ├── RELPGT.NSN
    ├── VALBENEF.NSN
    ├── VALDOCS.NSN
    ├── VALELEG.NSN
    └── README.md
```

Diretórios contados: **4** (1 raiz + 3 subdiretórios).

## Contagem de Arquivos por Tipo

| Extensão | Contagem | Finalidade provável |
|---|---:|---|
| `.NSN` | 15 | Programa-fonte Natural (Natural Source Naming; equivalente a `.nat`) |
| `.ddm` | 4 | Data Definition Module — schema de arquivo Adabas (FDT + view) |
| `.docx` | 3 | Documentação histórica original (formato Word) |
| `.md` | 9 | READMEs do workshop + conversões em Markdown dos `.docx` + 1 doc complementar |

Total de arquivos: **31**.

Ausentes / esperados em codebases Natural maduras: `.cpy` (copycodes), `.map` (telas de terminal), `.NSP` (subprograma), `.NSS` (subrotina externa). Nesta codificação, **somente programas externos (`.NSN`) foram disponibilizados** — logo, toda lógica compartilhada está in-line ou foi suprimida do recorte.

## Padrões de Convenção de Nomes

Agrupamento por prefixo dos 15 arquivos `.NSN`:

| Prefixo | Contagem | Hipótese (a confirmar lendo o código) |
|---|---:|---|
| `BATCH` | 3 | Programas batch — `BATCHCON`, `BATCHPGT`, `BATCHREL`. Sufixos sugerem domínios: CON = consistência/conciliação?, PGT = pagamento, REL = relatório. |
| `CAD` | 3 | Cadastros / CRUD — `CADBENEF` (beneficiário), `CADDEPEND` (dependente), `CADPROG` (programa social). |
| `CALC` | 3 | Motores de cálculo — `CALCBENF` (valor do benefício), `CALCCORR` (correção monetária?), `CALCDSCT` (descontos). |
| `VAL` | 3 | Validações — `VALBENEF`, `VALDOCS`, `VALELEG` (elegibilidade). Provável gate de entrada antes de CAD/CALC. |
| `REL` | 2 | Relatórios — `RELAUDIT` (auditoria), `RELPGT` (pagamento). |
| `CONS` | 1 | Consulta online — `CONSBENF` (beneficiário). |

Sufixo recorrente `BENEF`/`BENF`: aparece em 4 programas (`CADBENEF`, `VALBENEF`, `CONSBENF`, `CALCBENF`) — sugere que **Beneficiário é a entidade central** do recorte. Confirma a presença do DDM `BENEFICIARIO`.

DDMs (sem prefixo): `AUDITORIA`, `BENEFICIARIO`, `PAGAMENTO`, `PROGRAMA-SOCIAL` — provavelmente os 4 arquivos Adabas (FNRs) do escopo.

## Itens Incomuns (Top 3)

1. **`CONSBENF.NSN` — único `CONS*`**
   - Por que incomum: todos os outros prefixos têm 2–3 programas; consultas têm apenas 1.
   - Investigar: existem consultas para pagamento/auditoria que ficaram fora deste recorte? Ou as outras consultas eram triggers em telas (`MAP`) que não foram incluídas? Pergunta para `/catalog-mysteries`.

2. **`REGRAS-NEGOCIO-NAO-DOCUMENTADAS.md` em `legacy-docs/`**
   - Por que incomum: é o **único `.md` sem par `.docx`** dentro de `legacy-docs/`. Nome autodescritivo ("não documentadas" sendo documentadas) sugere artefato moderno construído sobre arqueologia prévia, e não doc histórica original.
   - Investigar: tratar como **fonte secundária** (possivelmente curada por terceiros), não como evidência primária. Para `/extract-business-rules`, regras citadas aqui exigem confirmação cruzada com o `.NSN` correspondente.

3. **`COMO-LER-NATURAL.md` na raiz do legado**
   - Por que incomum: meta-doc didático posicionado **fora** de `legacy-docs/`. Sugere material do workshop misturado ao artefato legado.
   - Investigar: confirmar se é guia do facilitador (não-legado) e mantê-lo separado de qualquer extração de regra de negócio.

## Ordem de Leitura Proposta

Hipótese inicial — refinar após `/map-dependencies`:

1. **DDMs primeiro (dados antes do código)** — `BENEFICIARIO.ddm` → `PROGRAMA-SOCIAL.ddm` → `PAGAMENTO.ddm` → `AUDITORIA.ddm`. Entender campos, descritores e MUs antes de qualquer programa.
2. **`VAL*`** — `VALELEG`, `VALDOCS`, `VALBENEF`. Provável porta de entrada das regras de negócio; lê os DDMs sem mutá-los.
3. **`CAD*`** — `CADPROG` (parametria de programa social), `CADBENEF`, `CADDEPEND`. Primeiros `STORE`/`UPDATE` no Adabas.
4. **`CALC*`** — `CALCBENF`, `CALCCORR`, `CALCDSCT`. Lógica financeira sobre os cadastros.
5. **`BATCH*`** — começar por `BATCHPGT` (provável entry point dado o casamento com o DDM `PAGAMENTO`), depois `BATCHCON`, `BATCHREL`.
6. **Saídas** — `CONSBENF`, `RELPGT`, `RELAUDIT`. Consumidores finais; úteis para validar entendimento das estruturas.

**Justificativa**: a ordem segue o princípio *dados → validação → cadastro → cálculo → orquestração → saída*, espelhando a direção natural do fluxo de dados em sistemas Natural/Adabas batch. Pode mudar drasticamente quando `CALLNAT`/`INCLUDE` reais forem mapeados.

## Próximos Passos

- Validar contagens com `find 01-arqueologia/legado-sifap -type f` (outra pessoa do par).
- Rodar `/map-dependencies` para descobrir o grafo real de `CALLNAT` entre os 15 `.NSN`.
- Rodar `/extract-business-rules` sobre cada `VAL*` e `CALC*` para popular `01-arqueologia/business-rules-catalog.md`.
- Registrar mistérios já identificados (itens 1–3 acima) em `01-arqueologia/mysteries-found.md` via `/catalog-mysteries`.
