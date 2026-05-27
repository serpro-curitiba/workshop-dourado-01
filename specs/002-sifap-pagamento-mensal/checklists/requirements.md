# Specification Quality Checklist: Pagamento Mensal de Benefícios Sociais

**Purpose**: Validar completude e qualidade da especificação antes de prosseguir para `/speckit.clarify` ou `/speckit.plan`
**Created**: 2026-05-27
**Feature**: [`spec.md`](../spec.md)

## Content Quality

- [x] No implementation details (languages, frameworks, APIs)
- [x] Focused on user value and business needs
- [x] Written for non-technical stakeholders
- [x] All mandatory sections completed

## Requirement Completeness

- [x] No [NEEDS CLARIFICATION] markers remain — **0 abertos** (todos resolvidos em `/speckit.clarify` sessão 2026-05-27, ver `spec.md > Clarifications`)
- [x] Requirements are testable and unambiguous
- [x] Success criteria are measurable
- [x] Success criteria are technology-agnostic (no implementation details)
- [x] All acceptance scenarios are defined
- [x] Edge cases are identified
- [x] Scope is clearly bounded
- [x] Dependencies and assumptions identified

## Feature Readiness

- [x] All functional requirements have clear acceptance criteria
- [x] User scenarios cover primary flows
- [x] Feature meets measurable outcomes defined in Success Criteria
- [x] No implementation details leak into specification

## Rastreabilidade Legado (extensão SIFAP)

- [x] Cada FR carrega linha `source_legacy:` apontando para `.NSN`/`.ddm` ou `[GREENFIELD]` com justificativa
- [x] Tabela de rastreabilidade ao legado presente
- [x] Mistérios bloqueadores (MYS-NNN) explicitamente mapeados
- [x] FRs `[GREENFIELD]` justificam evolução sobre o legado

## Notes

- ✅ **Todos os `[NEEDS CLARIFICATION]` foram resolvidos** em `/speckit.clarify` (sessão 2026-05-27). Resumo das 5 decisões:
  - **Q1 / FR-015 (Triângulo do Desconto, MYS-021)** → estratégia plugável (3% flat, 3/5/7/9% progressiva, regra futura); seleção por config; ADR pendente.
  - **Q2 / FR-008 (abono natalino, MYS-017)** → parâmetro `abono.natalino.valor`, default `R$ 50,00` no go-live.
  - **Q3 / FR-012 (tipo `'C'` fantasma, MYS-023)** → parquear: registros marcados `PENDENTE_CLASSIFICACAO`, pagamento bloqueado até reclassificação manual.
  - **Q4 / FR-006 (programa suspenso, MYS-019 / A4)** → evolução formalizada: bloqueia US1 e US2 com códigos `PROGRAMA_SUSPENSO` / `PROGRAMA_ENCERRADO`.
  - **Q5 / FR-023 novo (líquido negativo, MYS-024 / A5)** → floor em zero + registrar `desconto_nao_absorvido` para auditoria/acúmulo (ADR pendente).
- ADRs pendentes a abrir no Estágio 2 (não bloqueiam `/speckit.plan` porque ficam encapsuladas em estratégias plugáveis):
  - ADR — Estratégia oficial de produção para alíquota de contribuição social (Q1).
  - ADR — Política de acúmulo / prescrição de `desconto_nao_absorvido` (Q5).
