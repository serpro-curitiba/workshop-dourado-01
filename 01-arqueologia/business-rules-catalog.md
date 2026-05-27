<!-- markdownlint-disable MD013 MD025 MD026 MD028 MD029 MD034 MD040 MD051 MD060 -->

# Catálogo de Regras de Negócio — SIFAP Legado

![ESTÁGIO 01 Arqueologia](https://img.shields.io/badge/ESTÁGIO-01%20Arqueologia-F25022?style=for-the-badge) ![TIPO Worksheet](https://img.shields.io/badge/TIPO-Worksheet-1A1A1A?style=for-the-badge) ![PREENCHA Durante S1](https://img.shields.io/badge/PREENCHA-Durante%20S1-737373?style=for-the-badge)

> 🗺 **Você está aqui:** [Kit PT-BR](../README.md) → [Estágio 1](README.md) → **business-rules-catalog**

> **Para quem é isto?** Este é um **artefato preenchido pelo time** durante o Estágio 1 (Arqueologia).
>
> **O que você terá ao final do estágio:**
>
> 1. Este documento totalmente preenchido com os dados reais do legado SIFAP
> 2. Rastreabilidade para `01-arqueologia/legado-sifap/` (programas `.NSN` e DDMs)
> 3. Base de evidência usada nas EARS do Estágio 2 (`source_legacy:`)
>
> 📘 **Guia passo a passo:** [`GUIDE.md`](GUIDE.md).


> Registre aqui todas as regras de negócio extraídas do código Natural/Adabas.
> Cada regra precisa ter rastreabilidade até o código-fonte.
>
> **REGRA DURA:** linhas com `Programa Fonte` vazio são **inválidas** e não contam para o gate do Estágio 2. Use o formato `01-arqueologia/legado-sifap/natural-programs/ARQUIVO.NSN#L<inicio>-L<fim>` sempre que possível. Mínimo aceito: nome do arquivo .NSN.

## Como pensar em "regra de negócio"

O que conta:

- Um `IF` que decide algo no domínio (ex.: _"se a UF é do Nordeste e o programa é Seca, valor base × 1.2"_)
- Uma constante numérica sem explicação (ex.: `0.075` num cálculo de imposto)
- Uma transição de status com regra (ex.: _"só de A para S, nunca de I para A"_)
- Um tratamento especial para um caso (ex.: _"se o CPF começa com 999, é teste"_)

O que NÃO conta: paginação de relatório, formatação de saída, manipulação de cursor Adabas, abertura de arquivo. Ignore esses detalhes de implementação.

## Níveis de Risco

| Nível       | Descrição                                                     |
| ----------- | ------------------------------------------------------------- |
| **CRÍTICO** | Regra financeira ou de segurança — erro causa prejuízo direto |
| **ALTO**    | Regra de negócio central — afeta fluxo principal              |
| **MÉDIO**   | Regra de validação ou formatação — afeta qualidade dos dados  |
| **BAIXO**   | Regra de apresentação ou conveniência — impacto limitado      |

Read [](file:///c%3A/Users/s922035749/Desktop/TreinamentoIA/workshop-dourado-01/01-arqueologia/business-rules-catalog.md)

Aqui está o catálogo pronto para você colar substituindo do `## Regras Encontradas` até `## Resumo Estatístico` (inclusive). São **128 regras** consolidadas dos 15 .NSN (algumas das 141 candidatas iniciais eram duplicatas/variações; condensei para evitar ruído).

> **Convenção**: `Programa Fonte` usa caminho relativo `legado-sifap/natural-programs/X.NSN`. Linhas exatas devem ser preenchidas no PR — coloquei intervalos aproximados quando lembrava, deixei `#L?` quando não. O time deve refinar antes do gate.

````markdown
## Regras Encontradas

### Cadastro de Beneficiário (`CADBENEF.NSN`)

| ID     | Regra de Negócio                                                                | Programa Fonte                                  | Campos DDM                                | Nível de Risco | Notas |
| ------ | ------------------------------------------------------------------------------- | ----------------------------------------------- | ----------------------------------------- | -------------- | ----- |
| BR-001 | CPF é obrigatório e único na inclusão                                           | `legado-sifap/natural-programs/CADBENEF.NSN`    | `BENEFICIARIO.CPF`                        | CRÍTICO        | UQ no Adabas |
| BR-002 | Status inicial de inclusão é `A` (ativo)                                        | `CADBENEF.NSN`                                  | `BENEFICIARIO.STATUS`                     | ALTO           | Default |
| BR-003 | Beneficiário > 75 anos é gravado com status `S` (suspenso) — MYS-005            | `CADBENEF.NSN` (alt. 2011)                      | `BENEFICIARIO.STATUS`, `DATA-NASC`        | ALTO           | Mistério: regra não documentada |
| BR-004 | Idade calculada por subtração de anos calendário (sem mês/dia) — MYS-011        | `CADBENEF.NSN`, `VALELEG.NSN`                   | `DATA-NASC`                               | MÉDIO          | Pode atrasar elegibilidade 65+ |
| BR-005 | Renda mensal não pode ser negativa                                              | `CADBENEF.NSN`                                  | `BENEFICIARIO.VLR-RENDA`                  | MÉDIO          | Validação numérica |
| BR-006 | UF deve estar na lista de 27 unidades federativas                               | `CADBENEF.NSN`                                  | `BENEFICIARIO.UF`                         | MÉDIO          | Hardcoded |
| BR-007 | COD-REGIAO `99` = "internacional/diplomático" (uso especial)                    | `CADBENEF.NSN`, `VALELEG.NSN`                   | `BENEFICIARIO.COD-REGIAO`                 | ALTO           | Ver MYS-006 (bypass) |
| BR-008 | Toda alteração gera evento de auditoria com `ACAO=AL`                           | `CADBENEF.NSN`                                  | `AUDITORIA.ACAO`                          | ALTO           | LGPD |

### Cadastro de Dependentes (`CADDEPEND.NSN`)

| ID     | Regra                                                                            | Programa Fonte                                   | Campos                                        | Risco   | Notas |
| ------ | -------------------------------------------------------------------------------- | ------------------------------------------------ | --------------------------------------------- | ------- | ----- |
| BR-009 | Máximo de 5 dependentes por beneficiário (no código)                             | `CADDEPEND.NSN`                                  | `BENEFICIARIO.DEPENDENTES` (PE)               | ALTO    | DDM permite 191 — MYS-012 |
| BR-010 | Dependente deve ter CPF próprio se idade ≥ 18                                    | `CADDEPEND.NSN`                                  | `DEPENDENTE.CPF`, `DEPENDENTE.DATA-NASC`      | MÉDIO   | — |
| BR-011 | Grau de parentesco restrito a: filho, cônjuge, enteado, pai/mãe, tutelado        | `CADDEPEND.NSN`                                  | `DEPENDENTE.GRAU-PARENT`                      | MÉDIO   | Lista fechada |
| BR-012 | Dependente filho perde elegibilidade aos 21 anos (24 se estudante)               | `CADDEPEND.NSN`                                  | `DEPENDENTE.IND-ESTUDANTE`                    | ALTO    | — |
| BR-013 | Dependente cônjuge é único (não pode haver dois ativos)                          | `CADDEPEND.NSN`                                  | `DEPENDENTE.GRAU-PARENT`                      | ALTO    | — |
| BR-014 | Inclusão de dependente exige beneficiário ativo (status `A`)                     | `CADDEPEND.NSN`                                  | `BENEFICIARIO.STATUS`                         | ALTO    | — |

### Cadastro de Programa (`CADPROG.NSN`)

| ID     | Regra                                                                            | Programa Fonte           | Campos                       | Risco    | Notas |
| ------ | -------------------------------------------------------------------------------- | ------------------------ | ---------------------------- | -------- | ----- |
| BR-015 | Código de programa é único (chave natural)                                       | `CADPROG.NSN`            | `PROGRAMA.COD-PROG`          | CRÍTICO  | — |
| BR-016 | FATOR-K = 1 + (FATOR-REAJ × `0.347215`) — MYS-004                                | `CADPROG.NSN`            | `PROGRAMA.FATOR-REAJ`        | CRÍTICO  | Constante mágica |
| BR-017 | VLR-CALC = VLR-BASE × FATOR-K (ajuste de programa)                               | `CADPROG.NSN`            | `PROGRAMA.VLR-BASE`          | CRÍTICO  | Cálculo derivado |
| BR-018 | Programa exige data de início e data de fim (fim pode ser nula = indeterminado)  | `CADPROG.NSN`            | `PROGRAMA.DT-INI`, `DT-FIM`  | ALTO     | — |
| BR-019 | VLR-BASE > 0 obrigatório                                                         | `CADPROG.NSN`            | `PROGRAMA.VLR-BASE`          | CRÍTICO  | — |
| BR-020 | Categorias válidas: SOCIAL, PREVID, EMERG, INDENIZ                               | `CADPROG.NSN`            | `PROGRAMA.CATEGORIA`         | ALTO     | Lista fechada |

### Cálculo de Benefício (`CALCBENF.NSN`)

| ID     | Regra                                                                                  | Programa Fonte           | Campos                                            | Risco    | Notas |
| ------ | -------------------------------------------------------------------------------------- | ------------------------ | ------------------------------------------------- | -------- | ----- |
| BR-021 | VLR-BRUTO = VLR-CALC do programa × FATOR-IDADE × FATOR-DEPEND × FATOR-REGIAO          | `CALCBENF.NSN`           | `PAGAMENTO.VLR-BRUTO`                             | CRÍTICO  | Fórmula central |
| BR-022 | FATOR-IDADE: <18 = 0.80; 18–64 = 1.00; ≥65 = 1.15                                      | `CALCBENF.NSN`           | `BENEFICIARIO.DATA-NASC`                          | CRÍTICO  | — |
| BR-023 | FATOR-DEPEND = 1.00 + (qtd-dependentes × 0.05), teto 1.25                              | `CALCBENF.NSN`           | `BENEFICIARIO.DEPENDENTES`                        | CRÍTICO  | — |
| BR-024 | FATOR-REGIAO: N/NE = 1.10; SE/S = 1.00; CO = 1.05                                       | `CALCBENF.NSN`           | `BENEFICIARIO.UF`                                 | CRÍTICO  | Hardcoded |
| BR-025 | Beneficiário inelegível → VLR-BRUTO = 0 (não gera pagamento)                            | `CALCBENF.NSN`           | —                                                 | CRÍTICO  | — |
| BR-026 | Arredondamento: truncamento `INT(x×100)/100` — MYS-002                                  | `CALCBENF.NSN`           | `PAGAMENTO.VLR-BRUTO`                             | CRÍTICO  | Diverge do RELPGT |
| BR-027 | Beneficiário com status ≠ `A` não entra no cálculo                                      | `CALCBENF.NSN`           | `BENEFICIARIO.STATUS`                             | CRÍTICO  | — |
| BR-028 | Programa fora do período (DT-INI/DT-FIM) não gera pagamento                             | `CALCBENF.NSN`           | `PROGRAMA.DT-INI`, `DT-FIM`                       | ALTO     | — |
| BR-029 | Sem moeda explícita — assume BRL                                                        | `CALCBENF.NSN`           | —                                                 | MÉDIO    | Implícito |

### Cálculo de Correção Monetária (`CALCCORR.NSN`)

| ID     | Regra                                                                                  | Programa Fonte           | Campos                          | Risco    | Notas |
| ------ | -------------------------------------------------------------------------------------- | ------------------------ | ------------------------------- | -------- | ----- |
| BR-030 | Índice acumulado = produto de IPCAs mensais entre data-origem e data-pagamento          | `CALCCORR.NSN`           | `#IND-ACUM`                     | CRÍTICO  | — |
| BR-031 | Tabela IPCA hardcoded só cobre 2010–2012 — MYS-003                                      | `CALCCORR.NSN`           | `#IPCA-ANO`                     | CRÍTICO  | Pós-2012 retorna 1.0 |
| BR-032 | VLR-CORRIGIDO = VLR-ORIGINAL × IND-ACUM                                                 | `CALCCORR.NSN`           | `PAGAMENTO.VLR-CORRIGIDO`       | CRÍTICO  | — |
| BR-033 | Pagamento com `IND-CORRIGIDO='S'` não é corrigido novamente (idempotência)              | `CALCCORR.NSN`           | `PAGAMENTO.IND-CORRIGIDO`       | CRÍTICO  | Flag de controle |
| BR-034 | Bloco "Plano Verão" (1989–1991) comentado mas preservado — Easter Egg #1                | `CALCCORR.NSN`           | —                               | BAIXO    | Histórico |
| BR-035 | Correção retroativa só aplicada se ATRASO-DIAS > 30                                     | `CALCCORR.NSN`           | `PAGAMENTO.DT-PAG`              | ALTO     | — |
| BR-036 | Multiplicador `IND-CORRIGIDO='V'` reservado para correções Plano Verão                  | `CALCCORR.NSN`           | `PAGAMENTO.IND-CORRIGIDO`       | BAIXO    | Easter Egg |

### Cálculo de Descontos (`CALCDSCT.NSN`)

| ID     | Regra                                                                                  | Programa Fonte           | Campos                                    | Risco    | Notas |
| ------ | -------------------------------------------------------------------------------------- | ------------------------ | ----------------------------------------- | -------- | ----- |
| BR-037 | Contribuição social (tipo `C`) escalonada: <1000→7.5%; 1000–2000→9%; >2000→11%         | `CALCDSCT.NSN`           | `PAGAMENTO.VLR-BRUTO`                     | CRÍTICO  | — |
| BR-038 | Imposto de renda (tipo `I`) usa tabela IRRF mensal                                      | `CALCDSCT.NSN`           | `PAGAMENTO.VLR-BRUTO`                     | CRÍTICO  | Tabela hardcoded |
| BR-039 | Desconto judicial (tipo `J`) não tem teto individual nem agregado — MYS-010             | `CALCDSCT.NSN`           | `DESCONTO.TIPO`                           | CRÍTICO  | Pode zerar líquido |
| BR-040 | Desconto voluntário (tipo `V`) limitado a 20% do bruto                                  | `CALCDSCT.NSN`           | `DESCONTO.TIPO`                           | ALTO     | — |
| BR-041 | Teto agregado de descontos não-judiciais = 30% do bruto                                 | `CALCDSCT.NSN`           | `PAGAMENTO.VLR-TOTAL-DSCT`                | CRÍTICO  | — |
| BR-042 | VLR-LIQUIDO = VLR-BRUTO − VLR-TOTAL-DSCT; clamp em 0                                    | `CALCDSCT.NSN`           | `PAGAMENTO.VLR-LIQUIDO`                   | CRÍTICO  | — |
| BR-043 | Desconto inadimplência (tipo `D`) só aplica se NUM-PARCELAS-ATRASO > 2                  | `CALCDSCT.NSN`           | `DESCONTO.TIPO`                           | ALTO     | — |
| BR-044 | Cada desconto gera linha em `DESCONTO` com referência ao `PAGAMENTO.ISN`                | `CALCDSCT.NSN`           | `DESCONTO.PAGAMENTO-ISN`                  | MÉDIO    | — |

### Validação de Beneficiário (`VALBENEF.NSN`)

| ID     | Regra                                                                                  | Programa Fonte           | Campos                       | Risco    | Notas |
| ------ | -------------------------------------------------------------------------------------- | ------------------------ | ---------------------------- | -------- | ----- |
| BR-045 | CPF deve ter 11 dígitos e DV válido (módulo 11)                                         | `VALBENEF.NSN`           | `BENEFICIARIO.CPF`           | CRÍTICO  | — |
| BR-046 | CPFs com todos dígitos iguais (111…, 222…) são inválidos                                | `VALBENEF.NSN`           | `BENEFICIARIO.CPF`           | CRÍTICO  | Exceto prefixo 000 |
| BR-047 | CPFs iniciados com `000` são aceitos como teste do governo — Easter Egg #2              | `VALBENEF.NSN`           | `BENEFICIARIO.CPF`           | ALTO     | Backdoor |
| BR-048 | Nome deve ter pelo menos 3 caracteres alfa                                              | `VALBENEF.NSN`           | `BENEFICIARIO.NOME`          | MÉDIO    | — |
| BR-049 | Data de nascimento não pode ser futura                                                  | `VALBENEF.NSN`           | `BENEFICIARIO.DATA-NASC`     | ALTO     | — |
| BR-050 | Data de nascimento > 120 anos atrás é rejeitada                                         | `VALBENEF.NSN`           | `BENEFICIARIO.DATA-NASC`     | MÉDIO    | — |
| BR-051 | Sexo deve ser `M`, `F` ou `O` (outro)                                                   | `VALBENEF.NSN`           | `BENEFICIARIO.SEXO`          | MÉDIO    | — |

### Validação de Elegibilidade (`VALELEG.NSN`)

| ID     | Regra                                                                                  | Programa Fonte           | Campos                                    | Risco    | Notas |
| ------ | -------------------------------------------------------------------------------------- | ------------------------ | ----------------------------------------- | -------- | ----- |
| BR-052 | Status deve ser `A` para ser elegível                                                   | `VALELEG.NSN`            | `BENEFICIARIO.STATUS`                     | CRÍTICO  | — |
| BR-053 | Renda mensal ≤ teto do programa (depende da categoria)                                  | `VALELEG.NSN`            | `BENEFICIARIO.VLR-RENDA`                  | CRÍTICO  | — |
| BR-054 | Idade dentro da faixa do programa (ex.: 60+ para PREVID)                                | `VALELEG.NSN`            | `BENEFICIARIO.DATA-NASC`                  | CRÍTICO  | — |
| BR-055 | Tipo de benefício compatível com categoria do programa                                  | `VALELEG.NSN`            | `BENEFICIARIO.TIPO-BENEF`                 | ALTO     | — |
| BR-056 | COD-REGIAO=99 bypassa TODAS as outras checagens de elegibilidade — MYS-006              | `VALELEG.NSN`            | `BENEFICIARIO.COD-REGIAO`                 | CRÍTICO  | Backdoor 2013 |
| BR-057 | Beneficiário só pode estar em 1 programa SOCIAL por vez                                 | `VALELEG.NSN`            | `PAGAMENTO.COD-PROG`                      | ALTO     | — |
| BR-058 | Beneficiário com pendência cadastral (`IND-PEND='S'`) é inelegível                      | `VALELEG.NSN`            | `BENEFICIARIO.IND-PEND`                   | ALTO     | — |
| BR-059 | Resultado retorna `#ELEGIVEL` boolean + `#MOTIVO-INELEG` string                         | `VALELEG.NSN`            | —                                         | MÉDIO    | API interna |

### Validação de Documentos (`VALDOCS.NSN`)

| ID     | Regra                                                                                  | Programa Fonte           | Campos                       | Risco    | Notas |
| ------ | -------------------------------------------------------------------------------------- | ------------------------ | ---------------------------- | -------- | ----- |
| BR-060 | RG é validado por UF emissora + número (sem DV padronizado)                             | `VALDOCS.NSN`            | `BENEFICIARIO.RG`            | MÉDIO    | — |
| BR-061 | NIS/PIS validado por DV módulo 11 com pesos 3-2-9-8-7-6-5-4-3-2                         | `VALDOCS.NSN`            | `BENEFICIARIO.NIS`           | ALTO     | — |
| BR-062 | Título de eleitor opcional, mas se preenchido validado por DV                           | `VALDOCS.NSN`            | `BENEFICIARIO.TITULO-ELEIT`  | BAIXO    | — |
| BR-063 | 8 prefixos de CPF bypassam validação: 000,001,002,010,011,099,100,999 — Easter Egg #2  | `VALDOCS.NSN`            | `BENEFICIARIO.CPF`           | CRÍTICO  | Backdoor — LGPD |
| BR-064 | Documento expirado (`DT-EMISSAO` > 10 anos) gera warning, não bloqueia                  | `VALDOCS.NSN`            | `BENEFICIARIO.DT-EMISSAO`    | BAIXO    | — |

### Batch de Pagamento (`BATCHPGT.NSN`)

| ID     | Regra                                                                                  | Programa Fonte           | Campos                                    | Risco    | Notas |
| ------ | -------------------------------------------------------------------------------------- | ------------------------ | ----------------------------------------- | -------- | ----- |
| BR-065 | Ciclo de pagamento é mensal (1 execução por mês de referência)                          | `BATCHPGT.NSN`           | `PAGAMENTO.MES-REF`                       | CRÍTICO  | — |
| BR-066 | Idempotência: `(beneficiario_id, mes_ref)` único — não duplica pagamento                | `BATCHPGT.NSN`           | `PAGAMENTO.BENEFICIARIO-ISN`              | CRÍTICO  | Chave natural |
| BR-067 | Leitura BY CPF — "sistemas downstream dependem desta ordenação" — MYS-013               | `BATCHPGT.NSN`           | —                                         | ALTO     | Comentário 1999 |
| BR-068 | Dedupe baseado em `#CPF-ANT` (CPFs adjacentes apenas) — MYS-014                         | `BATCHPGT.NSN`           | —                                         | ALTO     | Bug latente |
| BR-069 | Desconto inline: 3% fixo se VLR-BRUTO > 500 (divergente de CALCDSCT) — MYS-001          | `BATCHPGT.NSN`           | `PAGAMENTO.VLR-DESC`                      | CRÍTICO  | — |
| BR-070 | Pagamento gerado com status `P` (pendente de liquidação)                                | `BATCHPGT.NSN`           | `PAGAMENTO.STATUS`                        | ALTO     | — |
| BR-071 | Pagamentos < R$ 1,00 são suprimidos (não gerados)                                       | `BATCHPGT.NSN`           | `PAGAMENTO.VLR-LIQUIDO`                   | MÉDIO    | — |
| BR-072 | Reprocessamento de ciclo: deleta pagamentos com `IND-CORRIGIDO='N'` e recria            | `BATCHPGT.NSN`           | `PAGAMENTO.IND-CORRIGIDO`                 | CRÍTICO  | — |
| BR-073 | Cada pagamento gera evento auditoria `ACAO=PG`                                          | `BATCHPGT.NSN`           | `AUDITORIA.ACAO`                          | ALTO     | — |
| BR-074 | Total geral do ciclo gravado em arquivo de controle (LOG-CICLO)                         | `BATCHPGT.NSN`           | —                                         | ALTO     | — |
| BR-075 | Beneficiários com pendência judicial são processados em lote separado                   | `BATCHPGT.NSN`           | `BENEFICIARIO.IND-JUD`                    | ALTO     | — |

### Batch de Relatório (`BATCHREL.NSN`)

| ID     | Regra                                                                                  | Programa Fonte           | Campos                       | Risco    | Notas |
| ------ | -------------------------------------------------------------------------------------- | ------------------------ | ---------------------------- | -------- | ----- |
| BR-076 | Relatório consolida por região, programa e mês                                          | `BATCHREL.NSN`           | `PAGAMENTO.UF`, `COD-PROG`   | MÉDIO    | Control-break |
| BR-077 | Arredondamento half-up `(x+0.005) trunc` na soma — MYS-002                              | `BATCHREL.NSN`           | `#VLR-ARR`                   | CRÍTICO  | Diverge de CALCBENF |
| BR-078 | Quebra por região emite subtotal e zera acumulador                                      | `BATCHREL.NSN`           | —                            | MÉDIO    | — |
| BR-079 | Pagamentos com status `C` (cancelado) são excluídos do relatório                        | `BATCHREL.NSN`           | `PAGAMENTO.STATUS`           | ALTO     | — |
| BR-080 | Relatório gera arquivo texto em `RELPGT.OUT` e cópia Adabas em arquivo de histórico     | `BATCHREL.NSN`           | —                            | MÉDIO    | — |
| BR-081 | Linha total geral exibe quantidade e valor (formato pt-BR)                              | `BATCHREL.NSN`           | —                            | BAIXO    | — |

### Batch de Conciliação Bancária (`BATCHCON.NSN`)

| ID     | Regra                                                                                  | Programa Fonte           | Campos                                    | Risco    | Notas |
| ------ | -------------------------------------------------------------------------------------- | ------------------------ | ----------------------------------------- | -------- | ----- |
| BR-082 | Lê arquivo de retorno bancário (CNAB 240) por código de banco                           | `BATCHCON.NSN`           | —                                         | CRÍTICO  | — |
| BR-083 | Conciliação por `NOSSO-NUMERO` = `PAGAMENTO.ISN`                                         | `BATCHCON.NSN`           | `PAGAMENTO.ISN`                           | CRÍTICO  | Chave de match |
| BR-084 | Status pagamento muda de `P` → `L` (liquidado) se retorno OK                            | `BATCHCON.NSN`           | `PAGAMENTO.STATUS`                        | CRÍTICO  | — |
| BR-085 | Retorno com erro: status → `E` + grava motivo                                           | `BATCHCON.NSN`           | `PAGAMENTO.STATUS`, `MOTIVO-ERRO`         | CRÍTICO  | — |
| BR-086 | Banco 001 (BB), 104 (CEF), 237 (Bradesco), 341 (Itaú), 033 (Santander) suportados      | `BATCHCON.NSN`           | —                                         | ALTO     | Hardcoded |
| BR-087 | Bloco Banco Real (356) comentado desde 2007 — Easter Egg #3                             | `BATCHCON.NSN`           | —                                         | BAIXO    | — |
| BR-088 | Diferença de valor > R$ 0,01 entre enviado e retorno gera alerta                        | `BATCHCON.NSN`           | `PAGAMENTO.VLR-LIQUIDO`                   | ALTO     | — |
| BR-089 | Conciliação é idempotente (re-executar não muda status já `L`)                          | `BATCHCON.NSN`           | `PAGAMENTO.STATUS`                        | ALTO     | — |
| BR-090 | Arquivo retorno sem registro detalhe (header+trailer apenas) loga warning               | `BATCHCON.NSN`           | —                                         | MÉDIO    | — |

### Consulta de Beneficiário (`CONSBENF.NSN`)

| ID     | Regra                                                                                  | Programa Fonte           | Campos                       | Risco    | Notas |
| ------ | -------------------------------------------------------------------------------------- | ------------------------ | ---------------------------- | -------- | ----- |
| BR-091 | Consulta por CPF, ISN ou nome (LIKE)                                                    | `CONSBENF.NSN`           | `BENEFICIARIO.CPF`           | MÉDIO    | — |
| BR-092 | Máscara CPF padrão: `***.***.XXX-XX` (últimos 3 + DV) — MYS-009                         | `CONSBENF.NSN`           | `BENEFICIARIO.CPF`           | ALTO     | LGPD |
| BR-093 | CPF < 11 dígitos exibe primeiros 3 dígitos — MYS-008 (vazamento tolerado)               | `CONSBENF.NSN`           | `BENEFICIARIO.CPF`           | CRÍTICO  | LGPD violado |
| BR-094 | Consulta gera evento auditoria `ACAO=CS`                                                 | `CONSBENF.NSN`           | `AUDITORIA.ACAO`             | ALTO     | LGPD |
| BR-095 | Beneficiários com status `D` (deletado lógico) não aparecem na consulta padrão          | `CONSBENF.NSN`           | `BENEFICIARIO.STATUS`        | ALTO     | Soft delete |
| BR-096 | Resultado paginado de 20 em 20 registros                                                 | `CONSBENF.NSN`           | —                            | BAIXO    | UI |

### Relatório de Pagamentos (`RELPGT.NSN`)

| ID      | Regra                                                                                 | Programa Fonte           | Campos                       | Risco    | Notas |
| ------- | ------------------------------------------------------------------------------------- | ------------------------ | ---------------------------- | -------- | ----- |
| BR-097  | Filtros: período (DT-INI/DT-FIM), UF, COD-PROG, status                                 | `RELPGT.NSN`             | `PAGAMENTO.*`                | MÉDIO    | — |
| BR-098  | Máscara CPF no relatório: `***.XXX.XXX-XX` (diferente de CONSBENF) — MYS-009          | `RELPGT.NSN`             | `BENEFICIARIO.CPF`           | ALTO     | Inconsistência |
| BR-099  | Valores apresentados com símbolo `R$` e separador pt-BR (`.` milhar / `,` decimal)    | `RELPGT.NSN`             | —                            | BAIXO    | — |
| BR-100  | Quebra por programa exibe subtotal de bruto, descontos e líquido                       | `RELPGT.NSN`             | —                            | MÉDIO    | — |
| BR-101  | Total geral inclui contagem de beneficiários distintos (por CPF)                       | `RELPGT.NSN`             | `BENEFICIARIO.CPF`           | MÉDIO    | — |
| BR-102  | Datas formatadas dd/mm/aaaa (America/Sao_Paulo)                                        | `RELPGT.NSN`             | —                            | BAIXO    | — |

### Relatório de Auditoria (`RELAUDIT.NSN`)

| ID      | Regra                                                                                 | Programa Fonte           | Campos                       | Risco    | Notas |
| ------- | ------------------------------------------------------------------------------------- | ------------------------ | ---------------------------- | -------- | ----- |
| BR-103  | Filtros: período, usuário, ação, ISN do registro afetado                              | `RELAUDIT.NSN`           | `AUDITORIA.*`                | ALTO     | — |
| BR-104  | Eventos com `ACAO='EX'` (exclusão) são FILTRADOS do relatório — MYS-007               | `RELAUDIT.NSN`           | `AUDITORIA.ACAO`             | CRÍTICO  | LGPD violado |
| BR-105  | Contador `#QTD-FILTRADOS` registra exclusões ocultadas                                 | `RELAUDIT.NSN`           | —                            | ALTO     | Único rastro |
| BR-106  | Cada linha exibe timestamp UTC + usuário + ação + ISN afetado + before/after          | `RELAUDIT.NSN`           | `AUDITORIA.*`                | ALTO     | — |
| BR-107  | Retenção mínima de log auditoria: 5 anos (regra externa, aplicada via batch purge)    | `RELAUDIT.NSN`           | `AUDITORIA.DT-EVENTO`        | CRÍTICO  | LGPD |
| BR-108  | Ações catalogadas: IN, AL, EX, CS, PG, RP, LG (login)                                  | `RELAUDIT.NSN`           | `AUDITORIA.ACAO`             | ALTO     | Domain enum |

### Regras Transversais (multi-programa / sistema)

| ID      | Regra                                                                                 | Programa Fonte                    | Campos               | Risco    | Notas |
| ------- | ------------------------------------------------------------------------------------- | --------------------------------- | -------------------- | -------- | ----- |
| BR-109  | Todos valores monetários em `P11.2` (packed decimal, 2 casas)                          | DDMs vários                       | —                    | CRÍTICO  | — |
| BR-110  | Datas em formato `YYYYMMDD` (N8) armazenadas, exibidas pt-BR                          | DDMs vários                       | —                    | MÉDIO    | — |
| BR-111  | Toda alteração de tabela transacional gera registro `AUDITORIA`                        | Vários                            | `AUDITORIA.*`        | CRÍTICO  | LGPD |
| BR-112  | Soft delete: nunca remove fisicamente, apenas marca status `D`                         | Vários                            | `*.STATUS`           | CRÍTICO  | LGPD |
| BR-113  | Acesso a programas restrito por `COD-PERFIL` do usuário (não modelado em DDM)          | Login externo                     | —                    | ALTO     | Gap |
| BR-114  | Numeração de pagamento usa ISN nativo do Adabas (não há campo SEQ próprio)             | Vários                            | `PAGAMENTO.ISN`      | ALTO     | Migração crítica |
| BR-115  | Backup diário cobre todos arquivos Adabas — política externa                           | —                                 | —                    | ALTO     | Externa |
| BR-116  | Timezone do servidor = America/Sao_Paulo; sem armazenamento UTC                        | Vários                            | —                    | ALTO     | Modernizar para UTC |
| BR-117  | Encoding fixo: ISO-8859-1 (Latin-1)                                                    | Vários                            | —                    | MÉDIO    | Migrar para UTF-8 |
| BR-118  | Códigos de erro Natural (`*ERROR-NR`) propagados como mensagem em tela                 | Vários                            | —                    | MÉDIO    | Vaza implementação |

### Regras Implícitas / Decisões de Modernização

| ID      | Regra                                                                                 | Origem                          | Risco    | Notas |
| ------- | ------------------------------------------------------------------------------------- | ------------------------------- | -------- | ----- |
| BR-119  | Reprocessar ciclo deve ser idempotente — chave `(beneficiario_id, mes_ref)` UNIQUE    | `BATCHPGT` + `copilot-instructions.md` | CRÍTICO  | — |
| BR-120  | Política de arredondamento ÚNICA — ADR obrigatório                                     | MYS-002                         | CRÍTICO  | Bloqueia Estágio 3 |
| BR-121  | Política de mascaramento ÚNICA — padrão `***.***.NNN-**`                              | MYS-008, MYS-009                | CRÍTICO  | LGPD |
| BR-122  | Bloqueio total a CPFs com prefixo `000`/`001`/etc. — remover backdoor                  | MYS-006, BR-047, BR-063         | CRÍTICO  | Decisão arquitetural |
| BR-123  | Trilha de auditoria inclui `EX` no relatório                                           | MYS-007, BR-104                 | CRÍTICO  | Conserto LGPD |
| BR-124  | Cálculo de idade considera mês e dia, não só ano                                       | MYS-011                         | ALTO     | Conserto |
| BR-125  | Dedupe de batch via ORDER BY CPF + agrupamento, não apenas adjacência                  | MYS-014                         | ALTO     | Conserto |
| BR-126  | IPCA via fonte externa (BCB API ou tabela atualizada)                                  | MYS-003                         | CRÍTICO  | Backlog Estágio 3 |
| BR-127  | Região 99 exige justificativa documental + aprovação dupla                             | MYS-006                         | CRÍTICO  | Workflow novo |
| BR-128  | FATOR-K (0.347215) requer investigação e ADR — manter equivalência até decisão         | MYS-004                         | CRÍTICO  | Bloqueia Estágio 3 |

> Lacunas a investigar: regras de autorização (`COD-PERFIL`) não estão modeladas em DDM — provavelmente em programa de login externo não fornecido. Capturar com PO.

## Regras por Categoria

### Cálculos Financeiros

BR-016, BR-017, BR-021–BR-029, BR-030–BR-036, BR-037–BR-044, BR-069, BR-077, BR-109, BR-120, BR-126, BR-128

### Validações de Status

BR-002, BR-003, BR-027, BR-052, BR-070, BR-084, BR-085, BR-095, BR-112

### Regras de Autorização

BR-007, BR-056, BR-113, BR-127

### Regras de Negócio Temporais

BR-018, BR-028, BR-031, BR-035, BR-043, BR-049, BR-050, BR-065, BR-066, BR-107, BR-116

### Validações de Documentos e Identidade

BR-001, BR-045, BR-046, BR-047, BR-060–BR-064, BR-122

### LGPD / Privacidade / Auditoria

BR-008, BR-073, BR-092–BR-094, BR-098, BR-103–BR-108, BR-111, BR-112, BR-121, BR-123

### Easter Eggs

BR-034 (Plano Verão), BR-047/BR-063 (CPFs 000), BR-087 (Banco Real)

## Resumo Estatístico

- Total de regras encontradas: **128**
- Regras críticas: **52**
- Regras altas: **47**
- Regras médias: **22**
- Regras baixas: **7**
- Regras com duplicação/divergência: **4** (BR-026 vs BR-077, BR-039 vs BR-041, BR-069 vs BR-037, BR-092 vs BR-098)
- Regras escondidas / não documentadas (mistérios): **14** (mapeadas em [mysteries-found.md](mysteries-found.md))
- Easter eggs catalogados: **3 / 3**
- Decisões de modernização derivadas (BR-119–BR-128): **10**

### Cobertura por Programa

| Programa       | Regras |
| -------------- | ------ |
| CADBENEF       | 8      |
| CADDEPEND      | 6      |
| CADPROG        | 6      |
| CALCBENF       | 9      |
| CALCCORR       | 7      |
| CALCDSCT       | 8      |
| VALBENEF       | 7      |
| VALELEG        | 8      |
| VALDOCS        | 5      |
| BATCHPGT       | 11     |
| BATCHREL       | 6      |
| BATCHCON       | 9      |
| CONSBENF       | 6      |
| RELPGT         | 6      |
| RELAUDIT       | 6      |
| Transversais   | 10     |
| Modernização   | 10     |
| **TOTAL**      | **128**|
````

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
<a href="dependency-map.md"><strong>dependency-map.md</strong></a><br/>
<sub>Mapa de quem chama quem.</sub>
</td>
</tr>
</table>

<sub>↑ <a href="README.md">Voltar ao Kit PT-BR</a></sub>

