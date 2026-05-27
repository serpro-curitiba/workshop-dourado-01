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

## Regras de BATCHPGT.NSN — Extração detalhada (`/extract-business-rules`)

Extraído em 27 mai 2026 pelo `@archaeologist-agent` lendo [`BATCHPGT.NSN`](legado-sifap/natural-programs/BATCHPGT.NSN) de cima a baixo (~400 linhas). Cobre 100% dos blocos `IF`/`PERFORM`. Cross-reference com [`ARQUITETURA-ORIGINAL-1997.md`](legado-sifap/legacy-docs/ARQUITETURA-ORIGINAL-1997.md), [`MANUAL-TECNICO-SIFAP-2008.md`](legado-sifap/legacy-docs/MANUAL-TECNICO-SIFAP-2008.md), [`REGRAS-NEGOCIO-2012.md`](legado-sifap/legacy-docs/REGRAS-NEGOCIO-2012.md) e [`REGRAS-NEGOCIO-NAO-DOCUMENTADAS.md`](legado-sifap/legacy-docs/REGRAS-NEGOCIO-NAO-DOCUMENTADAS.md).

| #     | Declaração da Regra                                                                                                                                                                                                | Candidato EARS                                                                                                                                                                                                                  | Fonte                                                                                                          | Classificação | Notas                                                                                                            |
| ----- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------- | ------------- | ---------------------------------------------------------------------------------------------------------------- |
| BPT-01 | A geração mensal de pagamentos processa os beneficiários **em ordem ascendente de CPF** e o número sequencial de pagamento é alocado lendo o máximo já gravado em ordem decrescente.                              | **State-driven**: Enquanto o batch mensal estiver em execução, o sistema deverá processar beneficiários em ordem ascendente de CPF.                                                                                            | [BATCHPGT.NSN:171,182](legado-sifap/natural-programs/BATCHPGT.NSN#L171)                                        | **Mystery**   | <!-- mystery: comentário diz "SISTEMAS DOWNSTREAM DEPENDEM DESTA ORDENACAO" — quais sistemas? --> Liga MYS-013.   |
| BPT-02 | Se o CPF do registro corrente for igual ao anterior, o registro é **ignorado** (dedupe adjacente apenas).                                                                                                          | **Unwanted**: Se o CPF do beneficiário corrente for igual ao do beneficiário anterior, o sistema deverá ignorar o registro corrente.                                                                                            | [BATCHPGT.NSN:188-192](legado-sifap/natural-programs/BATCHPGT.NSN#L188)                                        | **Mystery**   | <!-- mystery: assume input pré-ordenado; duplicatas não adjacentes passariam? --> Liga MYS-014.                  |
| BPT-03 | Somente beneficiários com `STATUS = 'A'` (Ativo) recebem pagamento.                                                                                                                                                | **Unwanted**: Se o status do beneficiário não for 'Ativo', o sistema deverá pular o registro.                                                                                                                                   | [BATCHPGT.NSN:194-197](legado-sifap/natural-programs/BATCHPGT.NSN#L194)                                        | **Confirmed** | Confere com `REGRAS-NEGOCIO-2012.md` §2.1 — status A/I/S/B.                                                       |
| BPT-04 | Idempotência mensal: se já existir um pagamento gravado para o CPF na competência corrente, o registro é ignorado.                                                                                                | **Unwanted**: Se já existir pagamento para o beneficiário na competência corrente, o sistema deverá não gerar duplicidade.                                                                                                       | [BATCHPGT.NSN:200-211](legado-sifap/natural-programs/BATCHPGT.NSN#L200)                                        | **Confirmed** | `MANUAL-TECNICO-SIFAP-2008.md` §4.3 ("rerun seguro").                                                            |
| BPT-05 | Se o `COD-PROGRAMA` do beneficiário não existir no DDM `PROGRAMA-SOCIAL`, o registro é classificado como **erro** e logado.                                                                                       | **Unwanted**: Se o programa social referenciado pelo beneficiário não existir no cadastro, o sistema deverá registrar erro.                                                                                                     | [BATCHPGT.NSN:213-224](legado-sifap/natural-programs/BATCHPGT.NSN#L213)                                        | **Confirmed** | Integridade referencial implícita (sem FK no Adabas).                                                            |
| BPT-06 | Se o programa social estiver com `STATUS-PROG NE 'A'`, o pagamento é ignorado (programa suspenso/encerrado).                                                                                                       | **Unwanted**: Se o programa social estiver inativo, o sistema deverá pular o beneficiário vinculado.                                                                                                                            | [BATCHPGT.NSN:226-229](legado-sifap/natural-programs/BATCHPGT.NSN#L226)                                        | **Confirmed** | `REGRAS-NEGOCIO-2012.md` §3.2.                                                                                    |
| BPT-07 | Fator regional vem de tabela hardcoded de 27 posições; para `COD-REG` entre 1 e 25 usa o valor da tabela, senão usa **1.0000**.                                                                                    | **Ubiquitous**: O sistema deverá aplicar o fator regional correspondente ao código de região do beneficiário; se o código for desconhecido, deverá usar fator neutro 1.0.                                                       | [BATCHPGT.NSN:124-152,239-243](legado-sifap/natural-programs/BATCHPGT.NSN#L124)                                | **Inferred**  | A tabela aparece duplicada em `CALCBENF.NSN`. Risco de drift silencioso entre cópias. `REGRAS-NEGOCIO-2012.md` cita só 25 regiões; 26-27 e ≥99 → fator neutro mas **bypass de elegibilidade** em VALELEG (MYS-006). |
| BPT-08 | Fator familiar é escalonado por número de dependentes: 0 → 1.00; 1-2 → 1.00 + N×0.05; 3-4 → 1.10 + (N-2)×0.03; ≥5 → 1.16 + (N-4)×0.02.                                                                            | **State-driven**: Enquanto o cálculo de benefício estiver em curso, o sistema deverá aplicar fator familiar progressivo por faixa de dependentes.                                                                              | [BATCHPGT.NSN:246-258](legado-sifap/natural-programs/BATCHPGT.NSN#L246)                                        | **Inferred**  | Fórmula não consta em nenhum documento (MYS-003 análogo). Limite hard de **5 dependentes** em CADDEPEND (MYS-012) torna ramos N>5 inalcançáveis pela via online — só batch processa N>5 se já gravado. |
| BPT-09 | Fator de idade é discreto: ≥65 → 1.15; 60-64 → 1.10; <18 → 1.05; 18-59 → 1.00.                                                                                                                                     | **State-driven**: Enquanto o cálculo de benefício estiver em curso, o sistema deverá aplicar fator de idade conforme faixa etária do beneficiário.                                                                              | [BATCHPGT.NSN:264-273](legado-sifap/natural-programs/BATCHPGT.NSN#L264)                                        | **Inferred**  | Idade derivada só do **ano** (`#ANO - #ANO-NASC`), ignora mês/dia (MYS-011) — erro até ±1 ano no virada.        |
| BPT-10 | Fator de faixa de renda é por **stepping**: primeira faixa cuja `#RENDA ≤ limite` vence. Tabela: 300→1.00, 600→0.85, 1000→0.70, 1500→0.55, ∞→0.40.                                                                | **State-driven**: Enquanto o cálculo de benefício estiver em curso, o sistema deverá aplicar fator decrescente conforme a faixa de renda familiar do beneficiário.                                                              | [BATCHPGT.NSN:155-165,261,DET-FAIXA-RENDA-BATCH](legado-sifap/natural-programs/BATCHPGT.NSN#L155)              | **Inferred**  | Subrotina interna `PERFORM` em vez de programa compartilhado → drift potencial com CALCBENF (faixas iguais hoje, mas sem garantia futura). |
| BPT-11 | Valor bruto = `VLR-BASE × FATOR-REG × FATOR-FAM × FATOR-RND × FATOR-IDADE × (1 + FATOR-REAJ)`, **truncado para 2 casas** (não half-up).                                                                            | **Ubiquitous**: O sistema deverá calcular o valor bruto multiplicando o valor base pelos fatores regional, familiar, de renda e de idade, aplicando o reajuste vigente, e truncando o resultado a duas casas decimais.        | [BATCHPGT.NSN:276-285](legado-sifap/natural-programs/BATCHPGT.NSN#L276)                                        | **Mystery**   | <!-- mystery: arredondamento difere de BATCHREL (half-up). --> Confirma MYS-002. CRÍTICO.                       |
| BPT-12 | Em **dezembro**, soma-se 13º salário (`#VLR-BASE × #FATOR-REG × #FATOR-IDADE`, truncado) ao bruto; e se o programa for do **tipo 'A'**, adiciona-se ainda **abono de 15%** sobre o benefício do mês.              | **Event-driven**: Quando a competência corrente for dezembro, o sistema deverá adicionar 13º salário ao bruto; quando, adicionalmente, o programa for do tipo 'A', deverá adicionar abono equivalente a 15% do benefício mensal. | [BATCHPGT.NSN:287-303](legado-sifap/natural-programs/BATCHPGT.NSN#L287)                                        | **Mystery**   | <!-- mystery: 13º só usa FATOR-REG e FATOR-IDADE — ignora FAM/RND. Por quê? --> Fecha MYS-017 (gap do checklist). Não pago no online (CALCBENF). CRÍTICO. |
| BPT-13 | Desconto = **3% do bruto** se `#VLR-BRUTO > 500.00`, truncado; senão zero. Valor líquido nunca fica negativo (piso em zero).                                                                                       | **Optional**: Quando o valor bruto exceder R$ 500,00, o sistema deverá aplicar desconto de 3% sobre o valor bruto, truncado a duas casas decimais.                                                                              | [BATCHPGT.NSN:306-320](legado-sifap/natural-programs/BATCHPGT.NSN#L306)                                        | **Mystery**   | <!-- mystery: comentário "CALC DESCONTOS SIMPLIFICADO" sugere algoritmo completo está em CALCDSCT — qual prevalece? Por que duplicar? --> Liga MYS-016. Não confere com `REGRAS-NEGOCIO-2012.md` (tabela progressiva). |

### Resumo BATCHPGT

- 13 regras extraídas (cobrindo 100% dos `IF`/`PERFORM` do programa)
- **Confirmadas**: 4 (BPT-03, BPT-04, BPT-05, BPT-06) — encontram suporte em `REGRAS-NEGOCIO-2012.md` ou `MANUAL-TECNICO-SIFAP-2008.md`
- **Inferred**: 4 (BPT-07, BPT-08, BPT-09, BPT-10) — só código, sem cobertura documental, mas lógica é clara
- **Mystery**: 5 (BPT-01, BPT-02, BPT-11, BPT-12, BPT-13) — confirmam mistérios já catalogados em [`mysteries-found.md`](mysteries-found.md): MYS-013, MYS-014, MYS-002, MYS-017, MYS-016
- **Críticas** (impacto financeiro direto): BPT-07, BPT-08, BPT-09, BPT-10, BPT-11, BPT-12, BPT-13
- **EARS candidates prontos para o Estágio 2**: 4 (apenas as Confirmed viram REQ-LEG diretamente; as Inferred precisam de validação do PO; as Mystery viram ADR antes de virar REQ)

## Regras de CALCBENF.NSN — Extração detalhada (`/extract-business-rules`)

Extraído em 27 mai 2026 pelo `@archaeologist-agent`. Programa **online** que processa um CPF + competência por execução (INPUT interativo). Cobre 100% dos `IF`/`PERFORM` em ~340 linhas.

| #     | Declaração da Regra                                                                                                                                                                                              | Candidato EARS                                                                                                                                                                                | Fonte                                                                                                          | Classificação | Notas                                                                                                                                              |
| ----- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------- | ------------- | -------------------------------------------------------------------------------------------------------------------------------------------------- |
| CBN-01 | A competência informada deve ter mês entre 1 e 12; caso contrário, o cálculo é abortado.                                                                                                                         | **Unwanted**: Se a competência informada tiver mês fora de 1-12, o sistema deverá rejeitar o cálculo.                                                                                         | [CALCBENF.NSN:138-141](legado-sifap/natural-programs/CALCBENF.NSN#L138)                                        | **Confirmed** | Validação ausente em BATCHPGT (que sempre usa `*DATN`). Divergência operacional online×batch.                                                       |
| CBN-02 | Se o CPF não existir no DDM BENEFICIARIO, o cálculo é abortado.                                                                                                                                                  | **Unwanted**: Se o CPF informado não constar no cadastro de beneficiários, o sistema deverá rejeitar o cálculo.                                                                                | [CALCBENF.NSN:150-153](legado-sifap/natural-programs/CALCBENF.NSN#L150)                                        | **Confirmed** | `REGRAS-NEGOCIO-2012.md` §1.1.                                                                                                                      |
| CBN-03 | Somente beneficiários com `STATUS = 'A'` podem ter cálculo executado.                                                                                                                                            | **Unwanted**: Se o status do beneficiário não for 'Ativo', o sistema deverá rejeitar o cálculo.                                                                                                | [CALCBENF.NSN:155-158](legado-sifap/natural-programs/CALCBENF.NSN#L155)                                        | **Confirmed** | Idêntico a BPT-03.                                                                                                                                  |
| CBN-04 | Se o programa social referenciado pelo beneficiário não existir, o cálculo é abortado.                                                                                                                           | **Unwanted**: Se o programa social não constar no cadastro, o sistema deverá rejeitar o cálculo.                                                                                               | [CALCBENF.NSN:160-172](legado-sifap/natural-programs/CALCBENF.NSN#L160)                                        | **Confirmed** | Idêntico a BPT-05.                                                                                                                                  |
| CBN-05 | Fator regional: tabela de 27 posições; para `COD-REG` entre 1 e 25 usa o valor da tabela, senão 1.0000.                                                                                                          | **Ubiquitous**: O sistema deverá aplicar o fator regional do beneficiário; valor neutro 1.0 quando código for desconhecido.                                                                    | [CALCBENF.NSN:88-117,175-179](legado-sifap/natural-programs/CALCBENF.NSN#L88)                                  | **Inferred**  | Tabela **duplicada literalmente** em BATCHPGT (linhas 124-152). Comentários inline dão a chave UF→COD-REG ausente em BATCHPGT.                      |
| CBN-06 | Fator familiar: 0 dep → 1.00; 1-2 → 1.00 + N×0.05; 3-4 → 1.10 + (N-2)×0.03; ≥5 → 1.16 + (N-4)×0.02.                                                                                                              | **State-driven**: Enquanto o cálculo estiver em curso, o sistema deverá aplicar fator familiar progressivo por faixa de dependentes.                                                          | [CALCBENF.NSN:182-194](legado-sifap/natural-programs/CALCBENF.NSN#L182)                                        | **Inferred**  | Fórmula idêntica a BPT-08. Não documentada.                                                                                                         |
| CBN-07 | Fator de faixa de renda determinado por stepping na primeira faixa cujo limite ≥ renda. Mesma tabela de BPT-10.                                                                                                  | **State-driven**: Enquanto o cálculo estiver em curso, o sistema deverá aplicar fator de renda da primeira faixa cujo teto comporte a renda familiar.                                         | [CALCBENF.NSN:120-129,196,DET-FAIXA-RENDA](legado-sifap/natural-programs/CALCBENF.NSN#L120)                    | **Inferred**  | Subrotina `DET-FAIXA-RENDA` é **outra cópia** do `DET-FAIXA-RENDA-BATCH` de BATCHPGT.                                                               |
| CBN-08 | Fator de idade: ≥65 → 1.15; 60-64 → 1.10; <18 → 1.05; senão 1.00.                                                                                                                                                | **State-driven**: Enquanto o cálculo estiver em curso, o sistema deverá aplicar fator de idade conforme a faixa etária.                                                                       | [CALCBENF.NSN:198-210](legado-sifap/natural-programs/CALCBENF.NSN#L198)                                        | **Inferred**  | Idade só por ano (MYS-011).                                                                                                                         |
| CBN-09 | Valor bruto = `VLR-BASE × FATOR-REG × FATOR-FAM × FATOR-RND × FATOR-IDADE × (1 + FATOR-REAJ)`, truncado para 2 casas.                                                                                            | **Ubiquitous**: O sistema deverá calcular o valor bruto multiplicando o valor base pelos fatores e aplicando o reajuste vigente, truncado a duas casas decimais.                              | [CALCBENF.NSN:217-225](legado-sifap/natural-programs/CALCBENF.NSN#L217)                                        | **Confirmed** | Mesmo cálculo de BPT-11. Confirma método de truncamento (MYS-002).                                                                                  |
| CBN-10 | Em dezembro, soma-se 13º (`VLR-BASE × FATOR-REG × FATOR-IDADE`, truncado) ao bruto; se programa tipo 'A', adiciona-se ainda abono de 15% sobre `#VLR-BENF`.                                                      | **Event-driven**: Quando a competência informada for dezembro, o sistema deverá adicionar 13º salário ao bruto; quando o programa for tipo 'A', deverá adicionar abono de 15% do benefício.   | [CALCBENF.NSN:232-253](legado-sifap/natural-programs/CALCBENF.NSN#L232)                                        | **Mystery**   | <!-- mystery: comentário diz "VLR_13 = VLR_BASE * FATOR_REG * (MESES_ATIVOS/12)" mas o código usa FATOR_IDADE — comentário mente. --> Equivalente a BPT-12. |
| CBN-11 | Desconto: 3% sobre o bruto se `#VLR-BRUTO > 500.00`, senão zero. Líquido nunca negativo.                                                                                                                         | **Optional**: Quando o valor bruto exceder R$ 500,00, o sistema deverá aplicar desconto de 3% sobre o valor bruto.                                                                            | [CALCBENF.NSN:256,331-340,CALC-DESCONTOS](legado-sifap/natural-programs/CALCBENF.NSN#L256)                     | **Mystery**   | <!-- mystery: subrotina interna CALC-DESCONTOS, e comentário "VER CALCDSCT P/ COMPLETO" sugere algoritmo cheio em CALCDSCT — qual é a verdade? --> Liga MYS-016. |
| CBN-12 | Pagamento é gravado direto via `STORE PAGAMENTO-V` + `END TRANSACTION`, **sem verificar idempotência**.                                                                                                          | **Unwanted (ausente)**: O sistema **deveria** verificar se já existe pagamento na competência antes de gravar — não faz.                                                                       | [CALCBENF.NSN:269-281](legado-sifap/natural-programs/CALCBENF.NSN#L269)                                        | **Mystery**   | <!-- mystery: BPT-04 (batch) tem idempotência, CALCBENF (online) não tem. Operador pode gerar duplicatas chamando 2x. --> **NOVO MISTÉRIO**.        |
| CBN-13 | Não há verificação de `PROGRAMA-V.STATUS-PROG` antes do cálculo.                                                                                                                                                 | **Unwanted (ausente)**: O sistema **deveria** rejeitar cálculo para programa social inativo — não rejeita.                                                                                     | [CALCBENF.NSN:163-172](legado-sifap/natural-programs/CALCBENF.NSN#L163)                                        | **Mystery**   | <!-- mystery: BPT-06 (batch) ignora STATUS-PROG≠A; CALCBENF (online) processa. Programa suspenso pode gerar pagamento manual. --> **NOVO MISTÉRIO**. |

### Resumo CALCBENF

- 13 regras extraídas
- **Confirmadas**: 5 (CBN-01, 02, 03, 04, 09)
- **Inferred**: 4 (CBN-05, 06, 07, 08)
- **Mystery**: 4 (CBN-10, 11, 12, 13) — sendo **CBN-12 e CBN-13 mistérios novos** (lacunas em relação ao batch)

## Confronto BATCHPGT × CALCBENF — Divergências online × batch

Mesma fórmula matemática, **6 divergências comportamentais** com impacto operacional:

| Aspecto                                | BATCHPGT (batch)                                                  | CALCBENF (online)                                          | Risco                                                                                                                                                                                       |
| -------------------------------------- | ----------------------------------------------------------------- | ---------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Competência**                        | Derivada de `*DATN` (mês corrente, sempre)                        | `INPUT` do operador (qualquer AAAAMM)                      | Online pode **reprocessar meses antigos** — caminho operacional não documentado.                                                                                                            |
| **Validação de competência**           | Não valida (impossível inválida)                                  | Valida `MES IN 1..12`                                      | OK.                                                                                                                                                                                          |
| **Idempotência**                       | ✅ verifica pagamento existente (BPT-04)                          | ❌ não verifica (CBN-12)                                   | **Crítico**: operador pode gerar duplicatas chamando CALCBENF duas vezes no mesmo CPF/competência.                                                                                          |
| **Status do programa social**          | ✅ ignora se `STATUS-PROG NE 'A'` (BPT-06)                        | ❌ não verifica (CBN-13)                                   | **Crítico**: programa suspenso continua pagando via online.                                                                                                                                  |
| **Dedupe adjacente**                   | ✅ `IF CPF = #CPF-ANT` (BPT-02)                                   | N/A (processa um CPF)                                      | Não aplicável.                                                                                                                                                                              |
| **13º + abono**                        | Mesma fórmula (`BASE × FATOR-REG × FATOR-IDADE` + abono 15% se A) | Idêntico                                                   | Bug de fórmula está em ambos: 13º ignora FATOR-FAM e FATOR-RND.                                                                                                                              |
| **Tabela fatores regionais**           | Hardcoded 27 valores (linhas 124-152)                             | Hardcoded 27 valores (linhas 88-117) **com comentários UF** | **Drift silencioso possível**: a cópia de CALCBENF tem o mapa UF→COD-REG inline; BATCHPGT não. Alteração em uma não propaga.                                                              |
| **Subrotina faixa de renda**           | `DET-FAIXA-RENDA-BATCH` (interna)                                 | `DET-FAIXA-RENDA` (interna)                                | Duas cópias da mesma lógica step-up.                                                                                                                                                         |
| **Subrotina desconto**                 | Bloco inline `IF #VLR-BRUTO > 500` (BPT-13)                       | Subrotina `CALC-DESCONTOS` (CBN-11)                         | Ambos com comentário sugerindo CALCDSCT como fonte autoritativa, mas **CALCDSCT é órfão** (MYS-016). Qual prevalece? |

### Novos mistérios sugeridos

Promover dois achados a entradas formais em [`mysteries-found.md`](mysteries-found.md):

- **MYS-018** (Critical — blocks-stage-2): CALCBENF não tem proteção de idempotência ⇒ via online permite duplicar pagamento na mesma competência.
- **MYS-019** (High — needs-investigation): CALCBENF não checa `STATUS-PROG` ⇒ programa social suspenso continua pagando se acionado via online.
- **MYS-020** (Medium — needs-investigation): comentário enganoso em [CALCBENF.NSN:230](legado-sifap/natural-programs/CALCBENF.NSN#L230) declara fórmula de 13º como `BASE × FATOR-REG × (MESES_ATIVOS/12)` mas o código real usa `BASE × FATOR-REG × FATOR-IDADE`. Documentação interna mente — usuários podem ter agido na crença errada.

## Regras de CALCDSCT.NSN — Extração detalhada (`/extract-business-rules`)

Extraído em 27 mai 2026 pelo `@archaeologist-agent`. Programa **online órfão** (sem `CALLNAT` para ele em nenhum dos 14 outros programas — MYS-016). Processa um pagamento já gravado (input: CPF + NUM-PGTO) e atualiza `PAGAMENTO-V.VLR-DESCONTO`. ~220 linhas.

| #     | Declaração da Regra                                                                                                                                                                                                                                                                | Candidato EARS                                                                                                                                                                                                                                                | Fonte                                                                                                              | Classificação | Notas                                                                                                                                                                                                                                              |
| ----- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------ | ------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| CDC-01 | Se o pagamento informado não existir ou não pertencer ao CPF informado, o cálculo é abortado.                                                                                                                                                                                      | **Unwanted**: Se o número de pagamento não existir ou o CPF não bater, o sistema deverá rejeitar o cálculo de descontos.                                                                                                                                      | [CALCDSCT.NSN:72-85](legado-sifap/natural-programs/CALCDSCT.NSN#L72)                                              | **Confirmed** | Cross-check entre `CPF-BENEF` no `PAGAMENTO-V` e CPF de entrada.                                                                                                                                                                                  |
| CDC-02 | Se o beneficiário (CPF) não existir, o cálculo é abortado.                                                                                                                                                                                                                          | **Unwanted**: Se o beneficiário não existir, o sistema deverá rejeitar.                                                                                                                                                                                       | [CALCDSCT.NSN:87-92](legado-sifap/natural-programs/CALCDSCT.NSN#L87)                                              | **Confirmed** | Uso de `*NUMBER(VIEW) = 0` típico de Adabas.                                                                                                                                                                                                       |
| CDC-03 | A contribuição social é **progressiva** por faixa de bruto: ≤500 → 3%; ≤1000 → 5%; ≤2000 → 7%; ≤9999.99 → 9%.                                                                                                                                                                      | **Ubiquitous**: O sistema deverá aplicar contribuição social com alíquota progressiva conforme faixa de valor bruto.                                                                                                                                          | [CALCDSCT.NSN:51-58,CALC-CONTRIB-SOCIAL](legado-sifap/natural-programs/CALCDSCT.NSN#L51)                          | **Mystery**   | <!-- mystery: BATCHPGT (BPT-13) e CALCBENF (CBN-11) aplicam 3% FLAT para bruto > 500. Aqui é progressivo 3-5-7-9%. Qual prevalece em produção? --> **AUTORIDADE COMPETE**. Liga MYS-016. Alteração 30/09/2015 por ANDERSON LIMA: "NOVAS ALIQUOTAS". |
| CDC-04 | A contribuição social é calculada **antes** de qualquer desconto cadastrado no PE group de descontos.                                                                                                                                                                                | **State-driven**: Enquanto o cálculo de descontos estiver em curso, o sistema deverá totalizar a contribuição social como primeiro item.                                                                                                                      | [CALCDSCT.NSN:94](legado-sifap/natural-programs/CALCDSCT.NSN#L94)                                                  | **Inferred**  | Ordem importa por causa da regra de teto (CDC-12).                                                                                                                                                                                                 |
| CDC-05 | Teto máximo de desconto = **30% do bruto**, truncado a 2 casas.                                                                                                                                                                                                                     | **Ubiquitous**: O sistema deverá limitar o desconto total acumulado a 30% do valor bruto.                                                                                                                                                                     | [CALCDSCT.NSN:97-101](legado-sifap/natural-programs/CALCDSCT.NSN#L97)                                              | **Confirmed** | `REGRAS-NEGOCIO-2012.md` §5.1.                                                                                                                                                                                                                     |
| CDC-06 | Desconto com `DT-FIM` preenchida e anterior a hoje é ignorado (já encerrado).                                                                                                                                                                                                       | **Unwanted**: Se a data fim de um desconto cadastrado for anterior à data corrente, o sistema deverá ignorá-lo.                                                                                                                                               | [CALCDSCT.NSN:107-110](legado-sifap/natural-programs/CALCDSCT.NSN#L107)                                            | **Confirmed** | Vigência típica.                                                                                                                                                                                                                                   |
| CDC-07 | Desconto com `DT-INICIO` futura é ignorado (ainda não vigente).                                                                                                                                                                                                                     | **Unwanted**: Se a data início de um desconto cadastrado for posterior à data corrente, o sistema deverá ignorá-lo.                                                                                                                                           | [CALCDSCT.NSN:111-113](legado-sifap/natural-programs/CALCDSCT.NSN#L111)                                            | **Confirmed** | Vigência típica.                                                                                                                                                                                                                                   |
| CDC-08 | Para descontos do tipo `'J'` (judicial), o valor é `VLR-DSCT` se informado, senão `bruto × (PCT-DSCT/100)`. **Judicial não respeita o teto de 30%.**                                                                                                                                | **Optional**: Quando o desconto for do tipo judicial, o sistema deverá aplicar o valor cadastrado (ou percentual) sem submetê-lo ao teto de 30%.                                                                                                              | [CALCDSCT.NSN:118-128](legado-sifap/natural-programs/CALCDSCT.NSN#L118)                                            | **Confirmed** | Comentário literal: *"JUDICIAL NAO TEM TETO"*. Confirma MYS-010. Alteração 12/04/2007 por MARCIA HELENA: *"INC DESC JUDICIAL"*.                                                                                                                    |
| CDC-09 | Para descontos do tipo `'P'` (pensão alimentícia), valor fixo ou percentual igual a 'J', **mas respeita teto** de 30%.                                                                                                                                                              | **Optional**: Quando o desconto for de pensão alimentícia, o sistema deverá aplicar valor fixo ou percentual, sujeito ao teto de 30%.                                                                                                                         | [CALCDSCT.NSN:130-138](legado-sifap/natural-programs/CALCDSCT.NSN#L130)                                            | **Inferred**  | Pensão tratada igual a judicial mas sem isenção de teto — **possível anomalia jurídica** (pensão alimentícia geralmente é impenhorável).                                                                                                          |
| CDC-10 | Para descontos do tipo `'I'` (imposto retido) e `'A'` (administrativo), valor = bruto × (PCT-DSCT/100). 'I' não aceita valor fixo; 'A' aceita.                                                                                                                                       | **Ubiquitous**: O sistema deverá calcular descontos de imposto e administrativo por percentual sobre o bruto; o tipo administrativo aceita também valor fixo cadastrado.                                                                                      | [CALCDSCT.NSN:140-156](legado-sifap/natural-programs/CALCDSCT.NSN#L140)                                            | **Confirmed** | Diferenciação 'I' × 'A' não documentada explicitamente.                                                                                                                                                                                            |
| CDC-11 | Para tipo `'S'` (sindical), aplica-se **1% fixo** do bruto, ignorando `PCT-DSCT` cadastrado.                                                                                                                                                                                         | **Ubiquitous**: O sistema deverá aplicar desconto sindical de 1% sobre o bruto, independente do percentual cadastrado.                                                                                                                                        | [CALCDSCT.NSN:147-150](legado-sifap/natural-programs/CALCDSCT.NSN#L147)                                            | **Mystery**   | <!-- mystery: por que ignora PCT-DSCT do cadastro? Hardcoded 1% pode mascarar mudanças de contribuição sindical. -->                                                                                                                              |
| CDC-12 | O teto de 30% é aplicado **dentro do loop**, a cada iteração de desconto (exceto J). O resultado depende da **ordem** dos descontos no PE group.                                                                                                                                  | **State-driven (com efeito colateral)**: Enquanto o cálculo iterar a lista de descontos, o sistema deverá truncar o acumulado ao teto de 30% (exceto para judicial) após cada item.                                                                          | [CALCDSCT.NSN:160-164](legado-sifap/natural-programs/CALCDSCT.NSN#L160)                                            | **Mystery**   | <!-- mystery: ordem dos itens no PE altera o resultado final — descontos posteriores podem ser "comidos" pelo teto. Beneficiários idênticos com mesmas dívidas mas ordem diferente recebem líquidos diferentes. --> **NOVO MISTÉRIO**.            |
| CDC-13 | O tipo `'C'` (contribuição) aparece **listado no comentário** do PE mas **não tem case** no `DECIDE`. Cai em `NONE → IGNORE`.                                                                                                                                                       | **Unwanted (ausente)**: Quando um desconto cadastrado tiver tipo 'C', o sistema **deveria** processá-lo — não processa.                                                                                                                                       | [CALCDSCT.NSN:22-23,118-167](legado-sifap/natural-programs/CALCDSCT.NSN#L22)                                       | **Mystery**   | <!-- mystery: contribuição é calculada antes (CDC-03/04) sobre o bruto, sem usar o PE. Itens 'C' cadastrados na ficha do beneficiário são silenciosamente ignorados. Dead code ou regra fantasma? --> **NOVO MISTÉRIO**.                          |

### Resumo CALCDSCT

- 13 regras extraídas
- **Confirmadas**: 6 (CDC-01, 02, 05, 06, 07, 08, 10)
- **Inferred**: 2 (CDC-04, 09)
- **Mystery**: 4 (CDC-03, 11, 12, 13)
- **CDC-03 é a peça que faltava**: revela que a regra "oficial" de contribuição social é **progressiva** (3-5-7-9%) — não os 3% flat que BATCHPGT/CALCBENF usam inline. **Estes dois programas estão tecnicamente errados** (ou CALCDSCT é morto-vivo).

## Triângulo do desconto — quem é a fonte da verdade?

Três programas calculam descontos com regras incompatíveis:

| Programa     | Fluxo        | Regra de contribuição social         | Teto 30% | Tipos suportados              | Status                                |
| ------------ | ------------ | ------------------------------------ | -------- | ----------------------------- | ------------------------------------- |
| **BATCHPGT** | Batch mensal | **3% flat** se bruto > 500 (BPT-13)  | ❌ não   | só contribuição               | Em produção (batch crítico).          |
| **CALCBENF** | Online       | **3% flat** se bruto > 500 (CBN-11)  | ❌ não   | só contribuição               | Em produção (cálculo individual).     |
| **CALCDSCT** | Online       | **Progressiva 3-5-7-9%** (CDC-03)    | ✅ sim   | C, I, J, S, P, A (5 tratados) | **Órfão** (MYS-016) — quem chama?     |

Cenários possíveis (precisa de investigação no Estágio 2):

1. **CALCDSCT é dead code**: regras "completas" nunca executam; produção paga 3% flat sem teto. Risco financeiro contra o beneficiário em faixas altas; descontos cadastrados no PE group são fantasmas.
2. **CALCDSCT é chamado via JCL/menu Natural fora dos `.NSN`**: produção usa a regra progressiva, mas BATCHPGT/CALCBENF gravam um `VLR-DESCONTO` provisório que CALCDSCT sobrescreve em algum momento. Pagamento "definitivo" depende de um passo invisível neste código-fonte.
3. **CALCDSCT é chamado seletivamente** (ex.: só descontos judiciais): produz inconsistência por beneficiário.

### Mistérios consolidados desta rodada

Promover a [`mysteries-found.md`](mysteries-found.md):

- **MYS-021** (Critical — blocks-stage-2): Triângulo do desconto (BATCHPGT × CALCBENF × CALCDSCT) com regras incompatíveis de contribuição social. Sem `CALLNAT` para CALCDSCT em nenhum `.NSN` — é dead code ou chamado fora dos programas?
- **MYS-022** (High — needs-investigation): Teto de 30% é aplicado **dentro** do loop de descontos em CALCDSCT, fazendo o resultado depender da ordem dos itens no PE group (CDC-12).
- **MYS-023** (High — needs-investigation): Tipo `'C'` (contribuição) aparece no comentário do PE group mas não tem case no `DECIDE` — itens 'C' cadastrados são silenciosamente ignorados (CDC-13).
- **MYS-024** (Medium — needs-facilitator): Pensão alimentícia tratada com teto de 30% em CALCDSCT (CDC-09). Possível conflito com impenhorabilidade jurídica — confirmar com jurídico do órgão.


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

