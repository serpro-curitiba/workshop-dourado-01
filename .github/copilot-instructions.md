# Instruções do GitHub Copilot — Workshop SIFAP 2.0

Regras globais para geração de código neste repositório. Convenções específicas de stack vivem nos `.instructions.md` com `applyTo` (ver [Instruction files](#instruction-files-com-applyto)).

## Contexto

Modernização do legado **SIFAP** (Natural/Adabas, 29 anos) para Java 21 + Spring Boot 3.3 + Next.js 15 + PostgreSQL 16. Workshop didático de 8h, time de 5 pessoas. Detalhes do dia, roster e passagens: [`00-TEAM-FLOW.md`](../00-TEAM-FLOW.md). Visão geral das duas camadas de agente: [`README.md`](../README.md) e [`docs/persona-agent-matrix.md`](../docs/persona-agent-matrix.md).

## Stack-Alvo

- **Backend:** Java 21 + Spring Boot 3.3 + JPA/Hibernate + PostgreSQL 16
- **Frontend:** Next.js 15 (App Router) + TypeScript 5 (strict) + Tailwind CSS + shadcn/ui
- **IaC:** Terraform (Azure provider ~> 3.x) — workshop só executa `plan`, nunca `apply`
- **Containers:** Docker + Docker Compose
- **CI/CD:** GitHub Actions
- **Tests:** JUnit 5 + Testcontainers (backend); Vitest + Testing Library (frontend)

## Ferramentas Aprovadas

Toolchain fixa: VS Code · GitHub Copilot (Ask/Plan/Agent) · GitHub Copilot CLI (opcional) · GitHub Spec-Kit (`/speckit.*`) · GitHub (Issues/PRs/Actions) · Docker · Terraform.

Não sugerir, instalar ou referenciar: Cursor, Windsurf, Antigravity, Codex, Cline, Continue, Aider, Codeium, Tabnine, IntelliJ, Eclipse, plugins Neovim, Kiro ou pipelines SDD customizados. Sem UIs web de chat para gerar código (prompts devem permanecer rastreáveis no histórico do Copilot Chat).

## Duas Camadas de Agentes — Ambas Obrigatórias

- **Persona kits** (`05-personas/NN-*/`): papel individual, instalados 1x via `cp -r 05-personas/XX-*/.github/* .github/`. Habilitam slash commands como `/spec`, `/ears-convert`.
- **Stage agents** (`06-agentes-de-estagio/`): `@archaeologist` → `@architect` → `@builder` → `@evolution`. Selecionados no Copilot Chat a cada novo estágio.

Ambas devem estar ativas ao longo do workshop.

## Spec-Driven Development (Spec-Kit)

- Toda spec usa **notação EARS** com **REQ-ID** no formato `REQ-NNN`.
- **Toda REQ carrega uma linha `source_legacy:`** apontando para `01-arqueologia/legado-sifap/natural-programs/*.NSN`, `01-arqueologia/legado-sifap/adabas-ddms/*.ddm`, ou `[GREENFIELD] + justificativa`. O CI job `legacy-traceability` rejeita PR sem isso.
- Testes citam o REQ-ID em comentário inline.
- Branch por spec: `spec/<NNN>-<feature>`. Ordem de merge: `spec/*` → `develop` → `stage` → `main`.
- Antes de gerar EARS no Estágio 2, o par DEVE ter lido os `.NSN` e `.ddm` atribuídos. HARD GATE: [`01-arqueologia/LEGACY-EXPLORATION-CHECKLIST.md`](../01-arqueologia/LEGACY-EXPLORATION-CHECKLIST.md).

## Regras Cross-Cutting de Código

Estas regras valem para todo arquivo gerado. Convenções específicas de linguagem ficam nos `.instructions.md` (próxima seção).

- Nunca hardcode secrets, API keys ou credenciais — em código, commit, log, descrição de PR ou exemplo.
- Mascarar dados sensíveis (CPF, valores de benefício, nomes completos) em qualquer log ou mensagem de erro.
- Validar entrada em toda fronteira do sistema (controller, server action, CLI).
- Acesso a dados somente via JPA/JPQL — sem concatenação de string para SQL.
- CORS explícito — sem wildcard `*` em produção.
- Autenticação serviço-a-serviço em Azure: Managed Identity. Aplicação: OAuth2/JWT via Spring Security.
- REST: paths `/api/v1/{resource}`, verbos HTTP corretos, status codes apropriados (`201`/`204`/`409`), OpenAPI annotations obrigatórias.
- Terraform: toda resource com tags `project`/`environment`/`owner`; secrets só via `azurerm_key_vault_secret`; um módulo por área de serviço; `terraform fmt` + `validate` devem passar.
- Não adicionar dependências sem ADR justificando.
- Escrever testes durante a implementação, não depois.
- Antes de gerar código, verificar protótipo existente em `prototype/backend` ou `prototype/frontend` (symlinks criados por `11-scripts/setup.sh`).
- Quando bloqueado por mais de 20 minutos, escalar conforme [`00-TEAM-FLOW.md`](../00-TEAM-FLOW.md).

## Instruction files com `applyTo`

Estas instruções complementares são ativadas automaticamente pelo padrão de arquivo. Não duplicar suas regras aqui.

| Arquivo | applyTo |
|---|---|
| [`instructions/frontend-spec.instructions.md`](instructions/frontend-spec.instructions.md) | `**/app/**`, `**/components/**`, `**/*.tsx`, `**/*.ts` |
| [`instructions/modular-monolith.instructions.md`](instructions/modular-monolith.instructions.md) | `**/src/main/java/**`, `**/pom.xml`, `**/build.gradle*` |
| [`instructions/natural-adabas.instructions.md`](instructions/natural-adabas.instructions.md) | `**/*.NSN`, `**/*.nsn`, `**/*.nat`, `**/*.cpy`, `**/*.ddm`, `**/01-arqueologia/legado-sifap/**` |

## Modos do Copilot

- **Ask/Chat** — explorar legado, debater trade-offs.
- **Plan** — planejar mudanças multi-arquivo antes de executar.
- **Agent** — delegar feature completa via Issue → PR.

Detalhes: [`09-cheat-sheets/copilot-3-modes.md`](../09-cheat-sheets/copilot-3-modes.md).

## Não Faça

- Gerar EARS sem `source_legacy:` (CI rejeita).
- Expor secrets em commits, logs ou descrições de PR.
- Merge em `main` sem revisão entre pares.
- Pular passagens síncronas H1/H2/H3 entre estágios.

## Referências

- [`00-TEAM-FLOW.md`](../00-TEAM-FLOW.md) — cronograma, roster, passagens, escalonamento.
- [`01-arqueologia/LEGACY-EXPLORATION-CHECKLIST.md`](../01-arqueologia/LEGACY-EXPLORATION-CHECKLIST.md) — HARD GATE pré-Estágio 2.
- [`01-arqueologia/legado-sifap/`](../01-arqueologia/legado-sifap/) — 15 `.NSN` + 4 DDMs.
- [`09-cheat-sheets/`](../09-cheat-sheets/) — Copilot, Spec-Kit, model routing.
- [Spec-Kit](https://github.com/github/spec-kit) — engine SDD.

<!-- SPECKIT START -->
For additional context about technologies to be used, project structure,
shell commands, and other important information, read the current plan
<!-- SPECKIT END -->
