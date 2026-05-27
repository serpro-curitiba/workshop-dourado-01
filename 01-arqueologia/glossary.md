<!-- markdownlint-disable MD013 MD025 MD026 MD028 MD029 MD034 MD040 MD051 MD060 -->

# Glossário do SIFAP Legado

![ESTÁGIO 01 Arqueologia](https://img.shields.io/badge/ESTÁGIO-01%20Arqueologia-F25022?style=for-the-badge) ![TIPO Worksheet](https://img.shields.io/badge/TIPO-Worksheet-1A1A1A?style=for-the-badge) ![PREENCHA Durante S1](https://img.shields.io/badge/PREENCHA-Durante%20S1-737373?style=for-the-badge)

> 🗺 **Você está aqui:** [Kit PT-BR](../README.md) → [Estágio 1](README.md) → **glossary**

> **Para quem é isto?** Este é um **artefato preenchido pelo time** durante o Estágio 1 (Arqueologia).
>
> **O que você terá ao final do estágio:**
>
> 1. Este documento totalmente preenchido com os dados reais do legado SIFAP
> 2. Rastreabilidade para `01-arqueologia/legado-sifap/` (programas `.NSN` e DDMs)
> 3. Base de evidência usada nas EARS do Estágio 2 (`source_legacy:`)
>
> 📘 **Guia passo a passo:** [`GUIDE.md`](GUIDE.md).

> Preencha esta tabela com todos os termos, abreviações e siglas encontrados no código Natural/Adabas.
> **Meta: no mínimo 30 termos.**

## Por que isso importa

Sistemas legados têm vocabulário próprio que ninguém documenta em lugar nenhum — só está no nome das variáveis. Se o time do Estágio 2 não souber o que `DSCT`, `BENF`, `PE` ou `CTC` significam, vai escrever uma spec sobre o que ele _acha_ que isso significa. Glossário é o que evita esse desencontro.

## Como preencher

- **Termo**: a abreviação ou sigla exatamente como aparece no código
- **Expansão**: o significado completo do termo
- **Programa**: em qual arquivo `.NSN` ou `.ddm` o termo foi encontrado
- **Contexto**: breve explicação de como/onde o termo é usado

## Dica de extração

Prompt útil no Copilot Chat (cole o conteúdo de 2–3 arquivos `.NSN` no chat antes):

> _"Liste todas as abreviações e siglas usadas neste código Natural. Para cada uma, sugira a expansão e marque com 'CONFIRMADO' ou 'HIPÓTESE'."_

## Termos encontrados

> Extração via leitura sistemática dos 4 DDMs (`BENEFICIARIO`, `PAGAMENTO`, `PROGRAMA-SOCIAL`, `AUDITORIA`) + os programas Natural já abertos (`BATCHPGT.NSN`, `CALCBENF.NSN`). Organizado por categoria. Total: **78 termos** (1ª passagem — crescerá conforme os outros 13 `.NSN` forem lidos).

### A) Sistemas, órgãos e legislação

| #   | Termo      | Expansão                                                            | Programa / Arquivo                       | Status     | Contexto                                                               |
| --- | ---------- | ------------------------------------------------------------------- | ---------------------------------------- | ---------- | ---------------------------------------------------------------------- |
| 1   | `SIFAP`    | Sistema de Fiscalização e Administração de Pagamentos               | Todos os DDMs (cabeçalho)                | CONFIRMADO | Nome oficial do sistema legado. Library Natural homônima.              |
| 2   | `SIAFI`    | Sistema Integrado de Administração Financeira do Governo Federal    | `PAGAMENTO.ddm` L66 (grupo FA)           | CONFIRMADO | Integração para emissão de Ordem Bancária federal.                     |
| 3   | `MDS`      | Ministério do Desenvolvimento Social                                | `PROGRAMA-SOCIAL.ddm` L5                 | CONFIRMADO | Órgão responsável pelos programas a partir de 2002.                    |
| 4   | `MDAS`     | Ministério do Desenvolvimento e Assistência Social (atual?)         | `BENEFICIARIO.ddm` L13 ("CGTI/MDAS")     | HIPÓTESE   | Provável renomeação do MDS. Confirmar com Product Owner.               |
| 5   | `SENARC`   | Secretaria Nacional de Renda de Cidadania                           | `PROGRAMA-SOCIAL.ddm` L13                | HIPÓTESE   | Citada como "Coordenação de Benefícios". Nome batido do Bolsa Família. |
| 6   | `CGTI`     | Coordenação-Geral de Tecnologia da Informação                       | `BENEFICIARIO.ddm` L13, `AUDITORIA.ddm`  | HIPÓTESE   | Autoridade técnica que aprovou Portaria 847/2003 e 213/2010.           |
| 7   | `TCU`      | Tribunal de Contas da União                                         | `AUDITORIA.ddm` L11 ("IN-TCU 63/2010")   | CONFIRMADO | Origem da obrigatoriedade do log de auditoria imutável.                |
| 8   | `IBGE`     | Instituto Brasileiro de Geografia e Estatística                     | `BENEFICIARIO.ddm` BI (`COD-IBGE`)       | CONFIRMADO | Código oficial de município (7 dígitos).                               |
| 9   | `FEBRABAN` | Federação Brasileira de Bancos                                      | `PAGAMENTO.ddm` EA (`COD-BANCO`)         | CONFIRMADO | Cadastro de bancos para crédito.                                       |
| 10  | `CNAB`     | Centro Nacional de Automação Bancária (layout CNAB 240)             | `PAGAMENTO.ddm` GD (`COD-RETORNO-BANCO`) | CONFIRMADO | Padrão de arquivo de retorno bancário.                                 |
| 11  | `IN`       | Instrução Normativa (no nome `IN-TCU 63/2010`)                      | `AUDITORIA.ddm` L11                      | CONFIRMADO | Prefixo de norma do TCU.                                               |
| 12  | `ITSM`     | IT Service Management (provável referência a CA ITSM ou ServiceNow) | `PAGAMENTO.ddm` ("ITSM-SIFAP-002")       | HIPÓTESE   | Sistema de chamados onde está documentada a reorganização trimestral.  |

### B) Adabas / Natural — vocabulário da plataforma

| #   | Termo     | Expansão                                      | Programa / Arquivo      | Status     | Contexto                                                                         |
| --- | --------- | --------------------------------------------- | ----------------------- | ---------- | -------------------------------------------------------------------------------- |
| 13  | `DDM`     | Data Definition Module                        | extensão `.ddm`         | CONFIRMADO | Mapeamento Natural ↔ FDT Adabas.                                                 |
| 14  | `FDT`     | Field Definition Table                        | implícito nos DDMs      | HIPÓTESE   | Definição de campos do Adabas (camada inferior ao DDM).                          |
| 15  | `FNR`     | File Number                                   | Todos DDMs (`FNR: 150`) | CONFIRMADO | Identificador numérico do arquivo Adabas.                                        |
| 16  | `DBID`    | Database ID                                   | Todos DDMs (`DBID: 57`) | CONFIRMADO | Identificador da base Adabas. SIFAP usa DBID 57.                                 |
| 17  | `ISN`     | Internal Sequence Number                      | `BENEFICIARIO.ddm` AA   | CONFIRMADO | Endereço interno do registro no Adabas.                                          |
| 18  | `DE`      | Descriptor (campo indexado)                   | rodapé de todos DDMs    | CONFIRMADO | Marcador de campo com índice para busca rápida.                                  |
| 19  | `PE`      | Periodic Group (grupo periódico)              | rodapé dos DDMs         | CONFIRMADO | Grupo de campos repetidos N vezes por registro (limitado).                       |
| 20  | `MU`      | Multiple-Value Field                          | rodapé dos DDMs         | CONFIRMADO | Campo escalar que aceita várias ocorrências.                                     |
| 21  | `NSN`     | Natural Source Natural (extensão Software AG) | extensão `.NSN`         | HIPÓTESE   | Extensão comum em SIFAP do SERPRO; em outras instalações pode ser `.NSP`/`.NSS`. |
| 22  | `CALLNAT` | Call Natural subprogram                       | keyword Natural         | CONFIRMADO | Invoca subprograma com passagem de parâmetros.                                   |
| 23  | `SYSAOS`  | System ADABAS Online Services                 | `AUDITORIA.ddm` Nota2   | HIPÓTESE   | Console online da Software AG. Usado para consultar exclusões filtradas.         |

### C) Mainframe / Operações

| #   | Termo  | Expansão                         | Programa / Arquivo | Status     | Contexto                                                |
| --- | ------ | -------------------------------- | ------------------ | ---------- | ------------------------------------------------------- |
| 24  | `JCL`  | Job Control Language             | `AUDITORIA.ddm` FC | CONFIRMADO | Linguagem de script de job no mainframe IBM.            |
| 25  | `JES2` | Job Entry Subsystem 2 (IBM z/OS) | `AUDITORIA.ddm` FC | HIPÓTESE   | Spooler de jobs do mainframe.                           |
| 26  | `DBA`  | Database Administrator           | Cabeçalho dos DDMs | CONFIRMADO | Autor dos DDMs: "Roberto Carlos Ferreira - DBA ADABAS". |

### D) Programas sociais (siglas externas referenciadas no código)

| #   | Termo  | Expansão                                     | Programa / Arquivo                 | Status   | Contexto                                                   |
| --- | ------ | -------------------------------------------- | ---------------------------------- | -------- | ---------------------------------------------------------- |
| 27  | `PBF`  | Programa Bolsa Família                       | `PROGRAMA-SOCIAL.ddm` AC (exemplo) | HIPÓTESE | Exemplo de sigla armazenada em `SIGLA-PROGRAMA`.           |
| 28  | `BPC`  | Benefício de Prestação Continuada (LOAS)     | `PROGRAMA-SOCIAL.ddm` AC (exemplo) | HIPÓTESE | Benefício assistencial a idosos e pessoas com deficiência. |
| 29  | `PETI` | Programa de Erradicação do Trabalho Infantil | `PROGRAMA-SOCIAL.ddm` AC (exemplo) | HIPÓTESE | Programa federal histórico (anos 90/2000).                 |

### E) Prefixos de campo (convenção SIFAP)

| #   | Termo  | Expansão                 | Onde aparece                                          | Status     | Contexto                                            |
| --- | ------ | ------------------------ | ----------------------------------------------------- | ---------- | --------------------------------------------------- |
| 30  | `NUM-` | Número                   | `NUM-CPF`, `NUM-PAGAMENTO`, `NUM-INSCRICAO`           | CONFIRMADO | Sempre antecede identificadores numéricos.          |
| 31  | `COD-` | Código                   | `COD-PROGRAMA`, `COD-REGIAO`, `COD-IBGE`              | CONFIRMADO | Antecede valores codificados (não identificadores). |
| 32  | `DT-`  | Data                     | `DT-NASCIMENTO`, `DT-INCLUSAO`, `DT-GERACAO`          | CONFIRMADO | Formato AAAAMMDD (N 8).                             |
| 33  | `HR-`  | Hora                     | `HR-INCLUSAO`, `HR-EVENTO`                            | CONFIRMADO | Formato HHMMSS (N 6).                               |
| 34  | `TS-`  | Timestamp                | `AUDITORIA.ddm` AD (`TS-EVENTO`)                      | CONFIRMADO | AAAAMMDDHHMMSS (N 14) — precisão segundo.           |
| 35  | `VLR-` | Valor (monetário)        | `VLR-BRUTO`, `VLR-LIQUIDO`, `VLR-BASE-INDIVIDUAL`     | CONFIRMADO | Sempre N com 2 casas decimais (R$).                 |
| 36  | `QTD-` | Quantidade               | `QTD-MEMBROS-FAMILIA`, `QTD-MIN-FILHOS`               | CONFIRMADO |                                                     |
| 37  | `PCT-` | Percentual               | `PCT-REAJUSTE-ANUAL`, `PCT-DESCONTO`                  | CONFIRMADO |                                                     |
| 38  | `IND-` | Indicador (booleano S/N) | `IND-BIOMETRIA`, `IND-EXIGE-FILHOS`                   | CONFIRMADO |                                                     |
| 39  | `SIT-` | Situação                 | `SIT-BENEFICIARIO`, `SIT-PAGAMENTO`, `SIT-PROGRAMA`   | CONFIRMADO | Status enumerado de 1 caractere.                    |
| 40  | `MOT-` | Motivo                   | `MOT-SITUACAO`, `MOT-CANCELAMENTO`                    | CONFIRMADO | Código de 3 chars contra tabela interna.            |
| 41  | `DES-` | Descrição (texto livre)  | `DES-ACAO`, `DES-RETORNO-BANCO`                       | CONFIRMADO |                                                     |
| 42  | `USR-` | Usuário (login Natural)  | `USR-INCLUSAO`, `USR-EVENTO`                          | CONFIRMADO | 8 caracteres (limite mainframe).                    |
| 43  | `GRP-` | Grupo                    | `GRP-ENDERECO`, `GRP-DEPENDENTE`, `GRP-FAIXA-CALCULO` | CONFIRMADO | Estrutura agregadora (nível 1) ou PE/MU.            |

### F) Enums — estado civil

| #   | Termo    | Expansão      | Programa / Arquivo    | Status     | Contexto          |
| --- | -------- | ------------- | --------------------- | ---------- | ----------------- |
| 44  | `SOLT`   | Solteiro      | `BENEFICIARIO.ddm` AH | CONFIRMADO | `EST-CIVIL = 'S'` |
| 45  | `CAS`    | Casado        | `BENEFICIARIO.ddm` AH | CONFIRMADO | `'C'`             |
| 46  | `DIV`    | Divorciado    | `BENEFICIARIO.ddm` AH | CONFIRMADO | `'D'`             |
| 47  | `VIUV`   | Viúvo         | `BENEFICIARIO.ddm` AH | CONFIRMADO | `'V'`             |
| 48  | `UN.EST` | União Estável | `BENEFICIARIO.ddm` AH | CONFIRMADO | `'U'`             |

### G) Enums — situação do beneficiário (`SIT-BENEFICIARIO`)

| #   | Termo  | Expansão  | Status     | Contexto                                                      |
| --- | ------ | --------- | ---------- | ------------------------------------------------------------- |
| 49  | `ATV`  | Ativo     | CONFIRMADO | Único valor processado por `BATCHPGT` (`'A'`).                |
| 50  | `SUSP` | Suspenso  | CONFIRMADO | `'S'` — bloqueio temporário.                                  |
| 51  | `CANC` | Cancelado | CONFIRMADO | `'C'` — encerramento por decisão administrativa.              |
| 52  | `INAT` | Inativo   | CONFIRMADO | `'I'`.                                                        |
| 53  | `DESL` | Desligado | CONFIRMADO | `'D'` — diferente de `CANC` no DDM; intenção não documentada. |

### H) Enums — tipos de desconto (`TIPO-DESCONTO`, `TIPO-DSCT-APLIC`)

| #   | Termo       | Expansão                              | Programa / Arquivo                    | Status     | Contexto                                                            |
| --- | ----------- | ------------------------------------- | ------------------------------------- | ---------- | ------------------------------------------------------------------- |
| 54  | `DSCT`      | Desconto                              | `CALCDSCT.NSN`, `PAGAMENTO.ddm` CF/CG | CONFIRMADO | Sufixo genérico.                                                    |
| 55  | `IR`/`IRRF` | Imposto sobre a Renda Retido na Fonte | `PROGRAMA-SOCIAL.ddm` EA              | CONFIRMADO | `'IR'`.                                                             |
| 56  | `JD`        | Judicial                              | idem                                  | CONFIRMADO | Penhora/decisão judicial.                                           |
| 57  | `CS`        | Consignado                            | idem                                  | CONFIRMADO | Empréstimo consignado.                                              |
| 58  | `PA`        | Pensão Alimentícia                    | idem                                  | CONFIRMADO | `'PA'`.                                                             |
| 59  | `EM`        | Empréstimo (não-consignado)           | idem                                  | HIPÓTESE   | `'EM'` — diferenciação vs `CS` não documentada.                     |
| 60  | `TX`        | Taxa (administrativa?)                | idem                                  | HIPÓTESE   | Origem da taxa não documentada.                                     |
| 61  | `OU`        | Outros                                | idem                                  | CONFIRMADO | Categoria residual.                                                 |
| 62  | `EX`        | Extraordinário                        | idem                                  | HIPÓTESE   | **Colide** com `'EX'` da AUDITORIA (Exclusão). Contexto diferencia. |

### I) Enums — situação de pagamento (`SIT-PAGAMENTO`)

| #   | Termo      | Expansão     | Status     | Contexto                                                              |
| --- | ---------- | ------------ | ---------- | --------------------------------------------------------------------- |
| 63  | `PEND`/`P` | Pendente     | CONFIRMADO | Estado inicial alternativo (não usado por BATCHPGT, que abre em `G`). |
| 64  | `G`        | Gerado       | CONFIRMADO | Estado inicial real do `BATCHPGT` (BR-016).                           |
| 65  | `E`        | Emitido      | CONFIRMADO | Após envio ao banco.                                                  |
| 66  | `C`        | Confirmado   | CONFIRMADO | Retorno do banco confirmando crédito.                                 |
| 67  | `D`        | Devolvido    | CONFIRMADO | Banco recusou.                                                        |
| 68  | `X`        | Cancelado    | CONFIRMADO | Cancelamento administrativo posterior.                                |
| 69  | `R`        | Reprocessado | CONFIRMADO | Pagamento reaproveitado em novo ciclo.                                |

### J) Enums — parentesco, perfil, ações de auditoria

| #   | Termo                                             | Expansão                                                                                            | Programa / Arquivo    | Status                       |
| --- | ------------------------------------------------- | --------------------------------------------------------------------------------------------------- | --------------------- | ---------------------------- |
| 70  | `FI`/`CJ`/`NT`/`TU`                               | Filho / Cônjuge / Neto / Tutelado                                                                   | `BENEFICIARIO.ddm` DE | CONFIRMADO                   |
| 71  | `ADM`/`OPR`/`CON`/`AUD`/`SUP`                     | Administrador / Operador / Consulta / Auditor / Supervisor                                          | `AUDITORIA.ddm` EC    | CONFIRMADO                   |
| 72  | `IN`/`AL`/`EX`/`CO`/`LG`/`LO`/`BT`/`ER`/`AU`/`RE` | Inclusão / Alteração / Exclusão / Consulta / Login / Logout / Batch / Erro / Autorização / Rejeição | `AUDITORIA.ddm` BA    | CONFIRMADO                   |
| 73  | `BENF`/`PGTO`/`PROG`/`ADMN`/`SIST`                | Beneficiário / Pagamento / Programa / Administrativo / Sistema                                      | `AUDITORIA.ddm` CA    | CONFIRMADO (`ADMN` HIPÓTESE) |

### K) SIAFI / financeiro

| #   | Termo | Expansão        | Programa / Arquivo                  | Status     | Contexto                         |
| --- | ----- | --------------- | ----------------------------------- | ---------- | -------------------------------- |
| 74  | `OB`  | Ordem Bancária  | `PAGAMENTO.ddm` FA (`NUM-OB-SIAFI`) | CONFIRMADO | Documento SIAFI de pagamento.    |
| 75  | `NE`  | Nota de Empenho | `PAGAMENTO.ddm` FB                  | CONFIRMADO | Reserva orçamentária.            |
| 76  | `UG`  | Unidade Gestora | `PAGAMENTO.ddm` FC                  | CONFIRMADO | Código orçamentário do emitente. |

### L) Mistérios / siglas com origem desconhecida

| #   | Termo                        | Expansão sugerida                                            | Programa / Arquivo                      | Status   | Contexto                                                                                                       |
| --- | ---------------------------- | ------------------------------------------------------------ | --------------------------------------- | -------- | -------------------------------------------------------------------------------------------------------------- |
| 77  | `FATOR-K`                    | Fator de Correção Especial "K"                               | `PROGRAMA-SOCIAL.ddm` BG                | HIPÓTESE | **Mistério explícito** no DDM: "NAO DOCUMENTADO — INSERIDO AGO/2008 POR ADILSON — ATENDE SOLICITACAO SENARC".  |
| 78  | `99=ESPEC` / `REGIAO 15=REF` | Região 99 = Especial; posição regional 15 = "Referência" (?) | `BATCHPGT.NSN`, `CALCBENF.NSN#L88-L117` | HIPÓTESE | Bypass de elegibilidade (REQ-LEG-11). 15="REF" abre dúvida sobre estado do Sudeste faltante (ES = 14, 15 = ?). |

> Estes dois mistérios estão também listados em [`mysteries-found.md`](mysteries-found.md). Resolução depende de entrevista com SENARC / autor original.

## Observações sobre nomenclatura

- **Convenção 1 — Prefixos de tipo**: o sistema usa prefixos curtos consistentes (`NUM-`, `COD-`, `DT-`, `HR-`, `VLR-`, `QTD-`, `PCT-`, `IND-`, `SIT-`, `MOT-`, `USR-`, `GRP-`). Mapeamento direto para tipos Java/JPA no Estágio 3.
- **Convenção 2 — Enums de 1 caractere**: todo status/tipo/situação usa 1 letra. Significativo para o mapeamento JPA (`@Enumerated(EnumType.STRING)` com `length=1`).
- **Convenção 3 — Datas como `N(8)` AAAAMMDD**: nunca `D` Adabas. Time precisa decidir se moderniza para `LocalDate` (recomendado) ou mantém `Integer` (compatibilidade).
- **Conflito de namespace**: `EX` significa "Extraordinário" no contexto de desconto (`TIPO-DESCONTO`) e "Exclusão" no contexto de auditoria (`COD-ACAO`). Resolvido por contexto, mas requer atenção na tradução para Java enums (devem ser tipos distintos).
- **Idiomas misturados**: identificadores em português (`BENEFICIARIO`, `PAGAMENTO`), mas keywords Natural em inglês (`DEFINE DATA`, `FIND`, `CALLNAT`).
- **Limite de 8 caracteres em logins**: herança mainframe (`USR-INCLUSAO A 8`). Modernização: subir para 50+ chars antes de federar com SSO.
- **Termos ambíguos pendentes de validação com especialista**: `FATOR-K` (SENARC), região `99=ESPEC` (Anderson Lima / VALELEG), posição regional `15=REF`, `TIPO-PGTO='T'` ('Terceiro'?), `TIPO-PGTO='A'` no contexto abono ('Assistencial'?), distinção entre `INAT`/`DESL`/`CANC`, distinção entre `EM` (empréstimo) e `CS` (consignado).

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
<a href="business-rules-catalog.md"><strong>business-rules-catalog.md</strong></a><br/>
<sub>Catálogo de regras.</sub>
</td>
</tr>
</table>

<sub>↑ <a href="README.md">Voltar ao Kit PT-BR</a></sub>
