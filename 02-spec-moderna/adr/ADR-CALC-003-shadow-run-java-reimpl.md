# ADR-CALC-003: Shadow-Run via Java Re-implementação + Job Noturno

**Data**: 2026-05-27
**Status**: Proposta
**Decisores**: `@architect` (relator), Software Architect, Enterprise Architect, Technical Lead
**REQ relacionado**: REQ-CALC-008, REQ-CALC-015
**SC relacionado**: SC-001, SC-004

## Contexto

REQ-CALC-008 exige que durante o período de coexistência (Princípio V — Strangler Fig) o resultado do `CalculoService` Java seja **comparado com o resultado de `BATCHPGT.NSN`** para garantir paridade comportamental ≥99,9% (SC-001), com divergência inesperada bloqueando merge se > 0,1% (SC-004).

Existem duas estratégias arquiteturais para obter o resultado legado:

- Chamar `BATCHPGT.NSN` em runtime via JCA/Adabas (online).
- Re-implementar `BATCHPGT` em Java puro e comparar contra o snapshot real do legado em produção (`PAGAMENTO-V`) em job offline.

Restrições:
- A organização **não dispõe de licença JCA Adabas** em ambientes não-produtivos.
- O Princípio II proíbe nova infra distribuída (mainframe é "fora" do monolito).
- O Princípio V exige que o corte do legado seja reversível e de baixo risco.
- A operação Adabas tem janela noturna onde o export para CSV/JDBC bridge é viável e padronizada (procedimento já existe para o DW).

## Opções Consideradas

### Opção 1: JCA Bridge — chamada online a BATCHPGT.NSN

- **Descrição**: Adaptador `JcaLegacyBatchAdapter` chama BATCHPGT.NSN via conector JCA dentro da mesma transação HTTP; controller compara os dois resultados em tempo real.
- **Vantagens**: Comparação por request; garantia "ainda igual" no instante do cálculo; corte só ocorre quando estatística estabilizar.
- **Desvantagens**:
  - +200–500 ms p95 por chamada (round-trip Adabas) — viola Performance Goals.
  - Requer licença JCA em todos os ambientes (Dev, CI, Stage) — custo alto.
  - Cria dependência runtime do monolito moderno contra mainframe — viola Princípio II.
  - Falha de Adabas degrada a API moderna; gera acoplamento de disponibilidade.

### Opção 2: Java re-implementação + job noturno de paridade

- **Descrição**: `LegacyBatchAdapter` é uma classe Java em `modulo-calculo/infrastructure/legacy/` que **replica fielmente** as linhas L97-L98, L123-L156, L237, L249-L256, L262, L264-L274, L280-L282 de BATCHPGT.NSN. O job `ShadowRunJob` executa diariamente comparando `pagamento` (novo) com `PAGAMENTO-V` (legado, via export read-only padrão) e publica `DivergenciaShadowRunEvent` em `Auditoria`.
- **Vantagens**:
  - Zero impacto na latência da API moderna.
  - Cobertura 100% do lote diário (não amostral).
  - Sem licença JCA, sem dependência runtime do mainframe.
  - Desligar shadow-run = `feature.shadow-run.enabled=false` — trivial e reversível.
- **Desvantagens**:
  - A re-implementação Java pode divergir do BATCHPGT em detalhes não documentados.
  - Detecção de divergência tem latência de 1 dia (não real-time).
  - Exige seed de **golden-master** (1.000 cálculos reais) para validar a re-implementação antes da virada.

### Opção 3: Re-implementação Java + comparação síncrona em runtime (híbrido)

- **Descrição**: Mesma re-implementação da Opção 2, mas executada no mesmo processo Java em paralelo ao `CalculoService` novo a cada request.
- **Vantagens**: Detecção em tempo real; sem dependência externa.
- **Desvantagens**:
  - **Não compara com o legado real** — compara duas implementações Java; o "oráculo" é tão suspeito quanto o "sob teste".
  - Dobra o custo de CPU por cálculo (latência ~2×).
  - Falsa sensação de segurança: passa no shadow-run e ainda assim diverge do `PAGAMENTO-V` real.

## Decisão

**Decidimos adotar a Opção 2: re-implementação Java de BATCHPGT.NSN como `LegacyBatchAdapter` + job noturno `ShadowRunJob` que compara `pagamento` (sistema novo) contra `PAGAMENTO-V` (sistema legado em produção paralela) via export read-only.**

## Justificativa

- **Princípio II preservado.** Zero nova infra distribuída; zero dependência runtime do mainframe.
- **Princípio V preservado.** Coexistência reversível: desligar shadow-run é uma mudança de configuração.
- **Princípio III preservado.** O oráculo verdadeiro é o `PAGAMENTO-V` legado real em produção, não uma re-implementação. A re-implementação serve só como geradora do cálculo novo; a **comparação é com o dado real**.
- **Performance Goals.** Mantém p95 < 50ms na API.
- **Custo.** Zero licenças adicionais.
- **Golden-master mitiga o risco principal.** Antes do corte do legado, a re-implementação é validada contra 1.000 cálculos reais extraídos de `PAGAMENTO-V` — qualquer divergência > 0,1% bloqueia a virada (SC-004).

## Consequências

### Positivas

- API moderna independente de Adabas em runtime.
- Cobertura diária de 100% dos cálculos, não amostral.
- Categorização rica de divergências (`SHADOW_CALC`, `DIVERGENCIA_ESPERADA_IDADE`, `DIVERGENCIA_INESPERADA`).
- Corte do legado é uma configuração, não um deploy.

### Negativas

- **Detecção de divergência tem latência D+1** — mitigar com alerta `>0,1% divergência inesperada` que dispara rollback automático em < 1 ciclo.
- **Necessidade de manter `LegacyBatchAdapter` sincronizado** com BATCHPGT enquanto o legado evoluir — mitigar com gate de PR: qualquer mudança em BATCHPGT exige espelho em `LegacyBatchAdapter` + revisão de `@architect`.
- **Custo de armazenamento do export diário do legado** — mitigar com retenção de 90 dias e particionamento mensal.

### Riscos

- **A re-implementação tem bugs não detectados pelo golden-master.** Mitigação: 3 ciclos de shadow-run verdes consecutivos antes do corte; PO assina go/no-go.
- **Export do PAGAMENTO-V atrasa ou falha.** Mitigação: job tem retry com backoff; falha 3 vezes seguidas dispara alerta P1 e mantém legado ativo.
- **Divergência detectada após o corte do legado.** Mitigação: feature flag `legacy.shadow-run.enabled` permanece ativa por 30 dias após o corte, comparando contra snapshot histórico congelado.

## Referências

- [spec.md REQ-CALC-008, REQ-CALC-015, SC-001, SC-004](../../specs/002-calculo-beneficio/spec.md)
- [research.md R1](../../specs/002-calculo-beneficio/research.md)
- [bounded-contexts.md §4 ACL Strangler](../bounded-contexts.md)
- Constitution §Princípio II, III, V
- [BATCHPGT.NSN](../../01-arqueologia/legado-sifap/natural-programs/BATCHPGT.NSN) (linhas referenciadas: L97-L98, L123-L156, L237, L249-L256, L262, L264-L274, L280-L282)
