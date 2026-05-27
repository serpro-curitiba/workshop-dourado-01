# ADR-CALC-002: Correção do Cálculo de Idade no SIFAP 2.0

**Data**: 2026-05-27
**Status**: Proposta (aguarda PO sign-off na Passagem #2)
**Decisores**: `@architect` (relator), Software Architect, Requirements Engineer, Product Owner
**REQ relacionado**: REQ-CALC-003 (GREENFIELD)

## Contexto

O programa legado `BATCHPGT.NSN` linha L237 calcula a idade do beneficiário com:

```natural
COMPUTE IDADE = ANO-REFERENCIA - ANO-NASCIMENTO
```

Essa fórmula **não considera mês e dia** — beneficiários nascidos em dezembro recebem +1 ano de idade já em janeiro do ano seguinte, antes do aniversário. Como o `FATOR-IDADE` (BATCHPGT L264-L274) tem degraus de bônus em 60, 65 e 70 anos, beneficiários no limiar (ex.: nascidos em 1961-12-15 calculados em 2026-01) recebem fator **1,50** em vez de **1,30**, gerando pagamento ~15% acima do devido por até 11 meses.

A pesquisa do Estágio 1 registrou este bug como [BR-129](../../01-arqueologia/business-rules-catalog.md) e [M-008](../../01-arqueologia/mysteries-found.md) — "Idade calculada por subtração de anos ignora aniversário". O Product Owner confirmou em ata da reunião de 2026-05-20 que **a regra correta é "idade completa na data da competência"** (Direito Civil Art. 4º) — o comportamento legado é um defeito tolerado por inércia.

Restrições:
- A correção altera o valor pago para uma fração da base — quantificada em ~0,8% dos beneficiários por ciclo, com delta médio de R$ 18,40/mês.
- O shadow-run (REQ-CALC-008) detectará esta divergência sistematicamente; ela precisa ser classificável como **esperada** para não disparar SC-004 (bloqueio de merge por divergência > 0,1%).
- Beneficiários afetados podem perceber redução de valor; processo de comunicação é responsabilidade do PO.

## Opções Consideradas

### Opção 1: Preservar o bug (paridade total com BATCHPGT)

- **Descrição**: Implementar `IDADE = anoComp - anoNasc` em Java, mantendo o defeito por compatibilidade comportamental.
- **Vantagens**: Paridade 100% no shadow-run; zero impacto financeiro durante a migração; comunicação trivial ("nada muda").
- **Desvantagens**: Perpetua erro jurídico-financeiro; impede correção futura sem nova migração; viola Princípio I se interpretarmos "rastreabilidade" como "fidelidade ao bug".

### Opção 2: Corrigir usando `java.time.Period.between`

- **Descrição**: `Period.between(dataNascimento, competencia.atDay(1)).getYears()` na value object `Idade`. Diferenças com BATCHPGT são marcadas como `DIVERGENCIA_ESPERADA_IDADE` no shadow-run e **excluídas** do cálculo de SC-001/SC-004.
- **Vantagens**: Corrige o defeito; usa API padrão JDK (sem dependências); compatível com REQ-CALC-003; categoriza divergências para shadow-run não dar falso-positivo.
- **Desvantagens**: ~0,8% dos beneficiários terão valor recalculado; exige comunicação ativa pelo PO; exige flag classificadora no `LegacyBatchAdapter`.

### Opção 3: Corrigir mas espelhar o bug por 1 ciclo (transição assistida)

- **Descrição**: Manter `IDADE = anoComp - anoNasc` no primeiro ciclo de produção, gerar relatório de impacto, ativar fórmula correta no segundo ciclo via flag `idade.calculo-correto.enabled`.
- **Vantagens**: Permite simulação do impacto antes do corte; reduz risco de surpresa para beneficiários.
- **Desvantagens**: Adiciona código condicional que precisa ser removido; dobra esforço de teste; PO já confirmou a regra correta — fase de espelho seria desperdício.

## Decisão

**Decidimos adotar a Opção 2: corrigir o cálculo de idade usando `java.time.Period.between` desde o primeiro deploy do BC `Calculo`, marcando divergências contra BATCHPGT como `DIVERGENCIA_ESPERADA_IDADE` e excluindo-as do critério de bloqueio de merge.**

## Justificativa

- **Conformidade jurídica.** A regra do Direito Civil é categórica: idade se completa na data do aniversário. PO confirmou e assina.
- **Princípio I bem interpretado.** Rastreabilidade legacy exige documentar a origem (`source_legacy: BATCHPGT.NSN L237`), não reproduzir defeitos. O ADR é precisamente o artefato que prova a divergência **intencional**.
- **Princípio III preservado.** A categorização `DIVERGENCIA_ESPERADA_IDADE` (REQ-CALC-008/015) mantém o gate de paridade ≥99,9% mensurável — divergências esperadas não contaminam SC-004.
- **Sem flag temporária.** Opção 3 adiciona dívida técnica para resolver problema social (comunicação a beneficiários), que pertence ao PO, não ao código.
- **API padrão.** `Period.between` é JDK puro — não introduz dependência (Constitution §Tech Stack).

## Consequências

### Positivas

- Cálculo financeiramente correto desde a virada.
- Shadow-run continua funcionando como gate de qualidade (REQ-CALC-008).
- Documentação explícita do delta esperado facilita auditoria externa (TCU).
- Remove uma classe inteira de mistérios futuros — a próxima geração de devs não herda o bug.

### Negativas

- **~0,8% dos beneficiários terão valor reduzido** — mitigar com campanha de comunicação coordenada pelo PO 30 dias antes do corte.
- **Operadores de suporte receberão reclamações** — mitigar com FAQ interno + treinamento; PO produz texto.
- **Backlog de pagamentos retroativos pode surgir** se algum beneficiário foi *prejudicado* pelo bug (raro, mas possível em janeiros) — REQ-CALC-019 (recálculo retroativo) cobre o caso.

### Riscos

- **Risco financeiro acumulado:** se a Justiça interpretar que o defeito legado gerou direito adquirido, pode haver pedidos de devolução por excesso pago. **Mitigação:** parecer jurídico anexado pelo PO antes do corte.
- **Risco de paridade aparente "falsa-negativa":** se o classificador de divergência marcar como esperado um caso que não é, esconde regressão real. **Mitigação:** teste unitário `DivergenciaIdadeClassifierTest` exige delta calculado bater **exatamente** com a diferença esperada — qualquer desvio cai em `DIVERGENCIA_INESPERADA` e bloqueia merge.

## Referências

- [spec.md REQ-CALC-003 e REQ-CALC-008](../../specs/002-calculo-beneficio/spec.md)
- [research.md R1](../../specs/002-calculo-beneficio/research.md)
- [business-rules-catalog.md BR-129](../../01-arqueologia/business-rules-catalog.md)
- [mysteries-found.md M-008](../../01-arqueologia/mysteries-found.md)
- Constitution §Princípio I (Legacy Traceability) — interpretação canônica
- [BATCHPGT.NSN](../../01-arqueologia/legado-sifap/natural-programs/BATCHPGT.NSN) L237, L264-L274
