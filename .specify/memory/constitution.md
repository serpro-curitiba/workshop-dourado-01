<!--
SYNC IMPACT REPORT
==================
Version change: (template, unratified) → 1.0.0
Bump rationale: MAJOR — initial ratification establishing five non-negotiable
principles and two binding constraint sections for the SIFAP 2.0 workshop. No
prior numbered version existed; the file was a raw template with placeholders.

Modified principles: (n/a — initial)
Added sections:
  - Core Principles (I..V)
  - Technology & Toolchain Constraints
  - Development Workflow & Quality Gates
  - Governance

Removed sections: (n/a)

Templates requiring updates:
  - ✅ .specify/templates/plan-template.md — "Constitution Check" section
    already references this file generically; no edit needed (gate items will
    be applied at /speckit.plan time from the principles below).
  - ⚠ .specify/templates/spec-template.md — pending: add explicit reminder
    that every FR MUST carry `source_legacy:` (Principle I). Workshop-specific
    spec template at specs/002-sifap-pagamento-mensal/ already complies.
  - ⚠ .specify/templates/tasks-template.md — pending: add task categories
    for "equivalence tests vs legado" (Principle V) and "PII masking checks"
    (Principle IV). Not required for current Stage 2 — Stage 3 entry only.
  - ✅ .github/copilot-instructions.md — already aligned (it is the source of
    truth this constitution formalizes).
  - ✅ .github/instructions/{modular-monolith,frontend-spec,natural-adabas}.instructions.md
    — already aligned with Principles II, III, and I respectively.

Follow-up TODOs:
  - TODO(spec-template): adicionar reminder de `source_legacy:` na seção
    Functional Requirements antes do início do Estágio 3.
  - TODO(tasks-template): adicionar categorias "equivalence-test" e
    "pii-masking-check" antes do início do Estágio 3.
-->

# SIFAP 2.0 Workshop Constitution

## Core Principles

### I. Spec-Driven Development with Legacy Traceability (NON-NEGOTIABLE)

Toda mudança de comportamento observável começa em uma especificação EARS antes
de qualquer linha de código de produção. Cada Functional Requirement (`FR-NNN`)
MUST carregar uma linha `source_legacy:` apontando para um arquivo `.NSN`,
`.ddm` ou `.cpy` em [`01-arqueologia/legado-sifap/`](../../01-arqueologia/legado-sifap/),
OU para `[GREENFIELD]` acompanhado de justificativa explícita da evolução em
relação ao legado.

O job de CI `legacy-traceability` MUST rejeitar qualquer PR que viole esta
regra. Decisões arquiteturais não-triviais MUST ser registradas como ADR em
[`docs/adr/`](../../docs/adr/) ou [`02-spec-moderna/`](../../02-spec-moderna/)
antes de virarem código.

**Rationale**: o legado SIFAP tem 29 anos em produção e é a única fonte
autoritativa de comportamento. Sem rastreabilidade explícita, qualquer reescrita
introduz divergência silenciosa de regra de negócio — o pior tipo de bug em
sistema de pagamento de benefícios sociais.

### II. Strangler Fig Modernization (NON-NEGOTIABLE)

A modernização MUST ser incremental por bounded context. O legado Natural/Adabas
permanece como fonte de verdade dos cadastros (`BENEFICIARIO`, `PROGRAMA-SOCIAL`)
durante a transição; o sistema moderno lê dessas tabelas/views espelhadas e
escreve apenas em sua própria fatia de domínio. Big-bang rewrites são proibidos.

Toda feature reescrita MUST ter testes de equivalência regra-a-regra contra o
Natural correspondente, com cobertura mínima de 99% para benefícios ativos
elegíveis e diferença máxima de R$ 0,01 por arredondamento.

**Rationale**: pagamento de benefício social não tolera janela de inconsistência.
Strangler Fig dá rollback granular e preserva confiança operacional durante a
travessia.

### III. Modular Monolith with Bounded Contexts (NON-NEGOTIABLE)

O backend MUST ser organizado package-by-feature dentro de
[`**/src/main/java/**`](../../03-implementacao/), respeitando as convenções de
[`modular-monolith.instructions.md`](../../.github/instructions/modular-monolith.instructions.md).
Microsserviços, EventBus distribuído ou banco compartilhado entre contextos
SÃO PROIBIDOS sem ADR justificando trade-offs.

Cada bounded context MUST expor seu domínio apenas através de portas explícitas
(REST `/api/v1/{resource}`, eventos de domínio internos, ou interface de
serviço). Acesso direto a entidades JPA de outro contexto é violação.

**Rationale**: o time é de 5 pessoas e a janela de workshop é 8h — a complexidade
operacional de microsserviços não se paga. Monolito modular preserva fronteiras
sem o custo de coordenação distribuída.

### IV. Security & Privacy at System Boundaries (NON-NEGOTIABLE)

Segredos (API keys, credenciais, tokens) NEVER aparecem em código-fonte,
commits, logs, descrições de PR ou exemplos. Em Azure, autenticação
serviço-a-serviço usa Managed Identity; secrets só via `azurerm_key_vault_secret`.

PII (CPF, valores de benefício, nomes completos) MUST ser mascarada em todo log,
mensagem de erro e tela exibida a perfis sem permissão de visualização integral.
Toda entrada externa (controller REST, server action Next.js, CLI) MUST ser
validada na fronteira. Acesso a dados acontece exclusivamente via JPA/JPQL —
concatenação de string para SQL é PROIBIDA. CORS com wildcard `*` em produção
é PROIBIDO.

**Rationale**: o domínio é dados sensíveis de benefícios sociais sob LGPD. O
custo de um vazamento de PII supera qualquer ganho de performance ou
simplicidade.

### V. Test-First & Equivalence with Legacy

Testes MUST ser escritos durante a implementação, não depois — JUnit 5 +
Testcontainers no backend, Vitest + Testing Library no frontend. Cada teste de
regra de negócio MUST citar o `REQ-ID` correspondente em comentário inline.

Para qualquer FR cuja `source_legacy` aponte para arquivo `.NSN`, um teste de
equivalência regra-a-regra contra o Natural MUST existir e passar antes do
merge em `develop`. Mistérios (`MYS-NNN`) não resolvidos no Estágio 1 NÃO
PODEM ser fechados implicitamente por implementação — exigem decisão registrada
em ADR ou em Clarifications da spec.

**Rationale**: paridade comportamental é o único critério verificável de
sucesso da modernização. Testes posteriores documentam o que foi escrito; só
testes durante a implementação garantem que o que foi escrito é o que era
pretendido.

## Technology & Toolchain Constraints

**Stack-alvo fixa** (mudança exige ADR e revisão entre pares):

- Backend: Java 21 + Spring Boot 3.3 + JPA/Hibernate + PostgreSQL 16
- Frontend: Next.js 15 App Router + TypeScript 5 (strict) + Tailwind CSS + shadcn/ui
- IaC: Terraform (Azure provider ~> 3.x); workshop executa apenas `plan`, nunca `apply`
- Containers: Docker + Docker Compose
- CI/CD: GitHub Actions
- Tests: JUnit 5 + Testcontainers (backend); Vitest + Testing Library (frontend)

**Toolchain aprovada** (única autorizada para gerar código rastreável):
VS Code · GitHub Copilot (Ask/Plan/Agent) · GitHub Copilot CLI (opcional) ·
GitHub Spec-Kit (`/speckit.*`) · GitHub Issues/PRs/Actions · Docker · Terraform.

**Ferramentas PROIBIDAS** (rastreabilidade quebrada ou fora do escopo do
workshop): Cursor, Windsurf, Antigravity, Codex, Cline, Continue, Aider,
Codeium, Tabnine, IntelliJ, Eclipse, plugins Neovim, Kiro, pipelines SDD
customizados e UIs web de chat para geração de código (prompts MUST permanecer
no histórico do Copilot Chat).

**Regras transversais de código** (qualquer linguagem):

- REST: `/api/v1/{resource}`, verbos HTTP corretos, status codes apropriados
  (`201`/`204`/`409`), OpenAPI annotations obrigatórias.
- Terraform: toda resource com tags `project`/`environment`/`owner`;
  `terraform fmt` + `validate` MUST passar; um módulo por área de serviço.
- Dependências novas exigem ADR justificando.
- Acesso a protótipos existentes em `prototype/backend` e `prototype/frontend`
  (symlinks criados por [`11-scripts/setup.sh`](../../11-scripts/setup.sh))
  MUST preceder geração de código novo equivalente.

## Development Workflow & Quality Gates

**Fluxo de quatro estágios** (sequencial, sem pular passagens síncronas):

1. **Arqueologia** ([`01-arqueologia/`](../../01-arqueologia/)) — agente
   `@archaeologist`. HARD GATE antes do Estágio 2:
   [`LEGACY-EXPLORATION-CHECKLIST.md`](../../01-arqueologia/LEGACY-EXPLORATION-CHECKLIST.md)
   completo; par responsável MUST ter lido os `.NSN`/`.ddm` atribuídos.
2. **Spec Moderna** ([`02-spec-moderna/`](../../02-spec-moderna/)) — agente
   `@architect` + `/speckit.{constitution,specify,clarify,plan,tasks}`.
3. **Implementação** ([`03-implementacao/`](../../03-implementacao/)) — agente
   `@builder` + `/speckit.implement`.
4. **Evolução** ([`04-evolucao/`](../../04-evolucao/)) — agente `@evolution`
   para GitHub Issues → Copilot Agent → revisão de PR.

**Workflow de branches**: uma spec por branch `spec/<NNN>-<feature>`. Ordem de
merge: `spec/*` → `develop` → `stage` → `main`. Merge direto em `main` sem
revisão entre pares é PROIBIDO. Bypass de safety check (`--no-verify`,
`--force` em branch publicada) exige aprovação síncrona do líder.

**Quality gates de CI** (todos MUST passar antes do merge em `develop`):

- `legacy-traceability` — verifica `source_legacy:` em toda FR.
- Testes unitários + Testcontainers + equivalência vs Natural (quando aplicável).
- `terraform fmt -check` + `terraform validate`.
- Lint TypeScript strict + build Next.js.
- Sem secrets em diff (scan automatizado).

**Escalonamento**: bloqueio individual > 20 min DEVE ser escalado conforme
[`00-TEAM-FLOW.md`](../../00-TEAM-FLOW.md). Não tentar brute-force em problema
que não cede a 3 abordagens distintas — registrar como `MYS-NNN` ou abrir ADR.

## Governance

Esta constituição **supersede** preferências pessoais, hábitos de stack
prévios e atalhos operacionais. Em conflito entre esta constituição e qualquer
outro documento do workshop (incluindo `.github/copilot-instructions.md` e
instructions com `applyTo`), esta constituição prevalece — os demais MUST ser
ajustados na mesma PR que introduzir a divergência.

**Procedimento de emenda**: alterações exigem (a) PR específico tocando apenas
`.specify/memory/constitution.md` e os artefatos de sincronização listados no
Sync Impact Report; (b) revisão entre pares de no mínimo 2 personas distintas;
(c) atualização do número de versão segundo a política abaixo; (d) inclusão de
seção "Impact on in-flight specs" listando specs em `develop` afetadas.

**Política de versionamento** (semver semântico, aplicado a princípios):

- **MAJOR** — remoção ou redefinição backward-incompatible de princípio ou
  seção de governança.
- **MINOR** — adição de novo princípio ou expansão material de orientação
  existente.
- **PATCH** — esclarecimentos, ajustes de redação, correções tipográficas que
  não alteram semântica.

**Compliance review**: cada `/speckit.plan` MUST executar a seção "Constitution
Check" do plan-template e listar violações em "Complexity Tracking" com
justificativa. PRs MUST referenciar o princípio que justifica desvio de
convenção. Auditoria por amostragem dos PRs merged é responsabilidade do líder
do workshop / tech lead designado.

**Guidance em runtime**: para orientação operacional cotidiana (não-vinculante,
mas recomendada), consultar [`docs/runbook.md`](../../docs/runbook.md),
[`09-cheat-sheets/`](../../09-cheat-sheets/) e
[`07-conceitos/`](../../07-conceitos/).

**Version**: 1.0.0 | **Ratified**: 2026-05-27 | **Last Amended**: 2026-05-27
