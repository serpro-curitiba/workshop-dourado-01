<!-- markdownlint-disable MD013 MD025 MD040 -->

# Runbook — Criar Issues GitHub para ADRs P0 (BR-120, BR-122, BR-126, BR-128)

> **Quando usar:** após terminar o Passo 4 do Estágio 1 (catálogo de regras), para registrar formalmente as 4 decisões críticas que bloqueiam o Estágio 3.
>
> **Pré-requisitos:**
>
> - `gh` (GitHub CLI) instalado — `winget install --id GitHub.cli`
> - Autenticado uma vez: `gh auth login` (GitHub.com → HTTPS → browser)
> - `cwd` dentro do repo com `origin` apontando para GitHub
> - PowerShell 5.1+ (sintaxe usa here-strings `@'...'@` e backtick `` ` `` para quebra de linha)

## 1. Criar labels (se ainda não existirem)

```powershell
gh label create "priority:p0"      --color FF0000 --description "Bloqueador imediato"
gh label create "blocker:stage-3"  --color B60205 --description "Bloqueia início do Estágio 3"
gh label create "legacy:MYS-002"   --color FBCA04 --description "Mistério MYS-002 (arredondamento)"
gh label create "legacy:MYS-003"   --color FBCA04 --description "Mistério MYS-003 (IPCA 2012)"
gh label create "legacy:MYS-004"   --color FBCA04 --description "Mistério MYS-004 (FATOR-K)"
gh label create "legacy:MYS-006"   --color FBCA04 --description "Mistério MYS-006 (região 99)"
gh label create "lgpd"             --color 5319E7 --description "Conformidade LGPD"
gh label create "research-needed"  --color C5DEF5 --description "Requer investigação adicional"
```

> Labels `adr`, `stage-2`, `architecture`, `security` provavelmente já existem (definidos nas issue templates).
>
> Se algum label já existir, o comando retorna erro mas não interrompe os demais (rode um por vez ou ignore o exit code).

## 2. Issue ADR-0008 — Arredondamento HALF_EVEN (MYS-002 / BR-120)

```powershell
$body = @'
## Contexto
O legado SIFAP usa duas políticas de arredondamento conflitantes (MYS-002):
- `CALCBENF.NSN` / `BATCHPGT.NSN` → truncamento `INT(x*100)/100`
- `BATCHREL.NSN` → half-up `(x+0.005) trunc`

Resultado: total do relatório nunca bate com soma dos pagamentos individuais.
`.github/copilot-instructions.md` exige `BigDecimal` no Java, mas a política precisa ser decidida antes do Estágio 3.

**Regras afetadas:** BR-026, BR-077. **Mistério:** MYS-002.

## Decisão (proposta)
Adotar `RoundingMode.HALF_EVEN` (bancário), escala 2, para todos os cálculos monetários e relatórios na stack moderna. Documentar divergência com o legado e gerar testes de regressão por ciclo histórico.

## Alternativas consideradas
- `HALF_UP` — compatível com `BATCHREL`, viola convenção bancária
- `DOWN` (truncamento) — preserva `CALCBENF`, perde centavos sistematicamente
- Manter dualidade — rejeitado (origem do MYS-002)

## Consequências
- **+** cálculo único auditável, conforme convenção bancária
- **−** reconciliação com históricos exige tabela de equivalência
- **Risco:** diferença de centavos vs legado
- **Mitigação:** relatório de delta nos primeiros 3 ciclos

## Status
proposed

## Persona
Software Architect
'@

gh issue create `
  --title "[ADR-0008] Política única de arredondamento monetário (HALF_EVEN bancário)" `
  --label "adr,stage-2,architecture,priority:p0,blocker:stage-3,legacy:MYS-002" `
  --body $body
```

## 3. Issue ADR-0009 — Bloqueio de CPFs de teste (MYS-006 / BR-122)

```powershell
$body = @'
## Contexto
`VALBENEF.NSN` aceita CPFs iniciados com `000` ("TESTE GOVERNO" — Easter Egg #2) e `VALDOCS.NSN` libera 8 prefixos (`000,001,002,010,011,099,100,999`). `VALELEG.NSN` permite `COD-REGIAO=99` bypassar todas as checagens (MYS-006).

Backdoors permitem cadastrar beneficiários sem documentos válidos — risco de fraude e violação LGPD.

**Regras afetadas:** BR-047, BR-056, BR-063, BR-122, BR-127.

## Decisão (proposta)
SIFAP 2.0 bloqueia integralmente CPFs com prefixos de teste em produção. Ambientes `dev`/`stage` usam CPFs sintéticos gerados por biblioteca, identificados via header de ambiente. `COD-REGIAO=99` exige justificativa documental + aprovação dupla em audit log.

## Alternativas consideradas
- Feature flag mantendo backdoor — flag pode vazar
- Whitelist de CPFs autorizados — viola LGPD
- Remover sem substituto — quebra processos internos não identificados

## Consequências
- **+** validação determinística, LGPD ok, auditoria limpa
- **−** identificar consumidores do backdoor exige varredura no Adabas
- **Mitigação:** 30 dias log-only antes de enforce

## Status
proposed

## Persona
Enterprise Architect
'@

gh issue create `
  --title "[ADR-0009] Bloqueio de CPFs com prefixos de teste em produção" `
  --label "adr,stage-2,architecture,priority:p0,security,lgpd,legacy:MYS-006" `
  --body $body
```

## 4. Issue ADR-0010 — Fonte oficial de IPCA (MYS-003 / BR-126)

```powershell
$body = @'
## Contexto
`CALCCORR.NSN` usa tabela IPCA hardcoded que só cobre 2010-2012 (MYS-003). Correções retroativas pós-2012 retornam silenciosamente fator `1.0`, negando direito a correção sem alerta. Última carga: 2014.

**Regras afetadas:** BR-031, BR-126.

## Decisão (proposta)
SIFAP 2.0 consome IPCA do BCB SGS API (série 433) via job mensal, persistindo em tabela `monetary_index` com `effective_month` UNIQUE. Cache local de 30 dias com fallback para última leitura. Job falha → alerta + suspensão automática do cálculo de correção.

## Alternativas consideradas
- Tabela hardcoded via PR mensal — propenso a esquecimento (causa do MYS-003)
- IBGE SIDRA API — mais lenta, retorno atrasado
- Fallback silencioso `IND-ACUM=1.0` — rejeitado (origem do MYS-003)

## Consequências
- **+** correção sempre atualizada, auditável, reprodutível
- **−** dependência externa do BCB
- **Risco:** BCB indisponível
- **Mitigação:** cache 30d, degradação explícita via flag, SLO 99,5% mensal

## Status
proposed

## Persona
Software Architect
'@

gh issue create `
  --title "[ADR-0010] Fonte externa de IPCA para correção monetária (BCB SGS API)" `
  --label "adr,stage-2,architecture,priority:p0,blocker:stage-3,legacy:MYS-003" `
  --body $body
```

## 5. Issue ADR-0011 — FATOR-K 0.347215 (MYS-004 / BR-128)

```powershell
$body = @'
## Contexto
`CADPROG.NSN` calcula `FATOR-K = 1 + (FATOR-REAJ * 0.347215)` e aplica `VLR-CALC = VLR-BASE * FATOR-K` em todo programa cadastrado (MYS-004). Origem do `0.347215` não documentada. Hipóteses: conversão atuarial, fração de ano (~127/365 ≈ 0.3479), índice histórico.

Remover sem entender quebra equivalência financeira em **todo** programa desde a origem do sistema.

**Regras afetadas:** BR-016, BR-017, BR-128.

## Decisão (proposta)
**Fase 1 (Estágio 2):** replicar `0.347215` como constante `LEGACY_FATOR_K` com comentário + abrir ticket de investigação (PO/jurídico/atuarial).
**Fase 2 (antes do Estágio 3):** nova ADR consolidando origem e decidindo entre **(a)** manter, **(b)** substituir por fórmula explícita, ou **(c)** remover.

## Alternativas consideradas
- Remover de imediato — impacto financeiro desconhecido
- Substituir por hipótese `127/365` — sem evidência
- Ignorar — bloqueia certificação

## Consequências
- **+** Estágio 3 não fica bloqueado
- **−** dívida técnica explícita até Fase 2
- **Risco:** investigação pode não encontrar origem
- **Mitigação:** prazo de 60 dias; sem resposta → decisão pela Fase 2-(b) com aprovação do PO

## Status
proposed

## Persona
Enterprise Architect
'@

gh issue create `
  --title "[ADR-0011] Tratamento do FATOR-K (constante mágica 0.347215) em CADPROG" `
  --label "adr,stage-2,architecture,priority:p0,blocker:stage-3,legacy:MYS-004,research-needed" `
  --body $body
```

## 6. Após criar as 4 issues

1. Coletar as URLs retornadas pelo `gh` (formato `https://github.com/<org>/<repo>/issues/<N>`).
2. Atualizar `02-spec-moderna/scope-decisions.md` com a tabela:

   ```markdown
   ## ADRs pendentes (Estágio 2)

   | ADR  | Tema                          | Issue |
   | ---- | ----------------------------- | ----- |
   | 0008 | Arredondamento HALF_EVEN      | <URL> |
   | 0009 | Bloqueio CPFs de teste        | <URL> |
   | 0010 | Fonte IPCA (BCB SGS)          | <URL> |
   | 0011 | FATOR-K (0.347215)            | <URL> |
   ```

3. Criar esqueletos em `02-spec-moderna/ADRs/ADR-0008..0011.md` apontando `Tracking issue:` para cada URL.

## Dicas

- Para revisar antes de criar, acrescente `--web` ao `gh issue create` → abre rascunho no browser sem submeter.
- Para listar as issues criadas: `gh issue list --label "adr,priority:p0"`.
- Para reusar este runbook em outro repo: ajuste apenas `gh auth login` e o `cwd`.

## Referências

- [01-arqueologia/mysteries-found.md](../01-arqueologia/mysteries-found.md) — MYS-002, 003, 004, 006
- [01-arqueologia/business-rules-catalog.md](../01-arqueologia/business-rules-catalog.md) — BR-120, 122, 126, 128
- [.github/ISSUE_TEMPLATE/adr.yml](../.github/ISSUE_TEMPLATE/adr.yml) — template equivalente (alternativa via `--template`)
