# Modular Monolith Design — SIFAP 2.0

> **Estágio 2 · Passo 7 · `/design-modular-monolith`**
> Autor: `@architect` · Data: 2026-05-27 · Status: **Proposto** (aguarda PO sign-off na Passagem #2)
> Inputs: [bounded-contexts.md](bounded-contexts.md) · [specs/002-calculo-beneficio/plan.md](../specs/002-calculo-beneficio/plan.md) · [ADRs CALC-002..005](adr/) · Constitution §Princípios II e V

---

## 1. Princípios de Design

| # | Princípio | Aplicação concreta |
|---|---|---|
| 1 | **Um único deployable** | JAR `app.jar` (Spring Boot) agrega todos os módulos Maven. Sem microservices, sem brokers entre BCs. |
| 2 | **Fronteiras físicas via Maven multi-module** | Cada BC é um módulo Maven; só pode importar `shared-kernel`. Compilação falha se um módulo importa outro diretamente. |
| 3 | **Comunicação in-process por interfaces `*Port`** | Toda chamada inter-BC passa por interface declarada em `shared-kernel`. Nenhum DTO interno vaza. |
| 4 | **Strangler Fig isolado em um único BC** | `Calculo.infrastructure.legacy.LegacyBatchAdapter` é a **única** fronteira com o sistema legado. Removível por flag. |
| 5 | **Banco compartilhado com schemas separados** | Postgres único, `search_path` por módulo (`calculo`, `beneficiarios`, `programas`, `pagamentos`, `auditoria`). Cada módulo só tem `GRANT` em seu schema. |
| 6 | **Auditoria como Shared Kernel imutável** | `AuditoriaPort` exposta em `shared-kernel`; nenhum BC consulta `evento_auditoria` para decisão de negócio. |

---

## 2. C4 Level 1 — System Context

```mermaid
flowchart TB
    classDef person fill:#0c4a6e,stroke:#0369a1,color:#e0f2fe,stroke-width:2px
    classDef system fill:#0f172a,stroke:#334155,color:#e2e8f0,stroke-width:2px
    classDef ext fill:#3f1d1d,stroke:#7f1d1d,color:#fecaca,stroke-width:2px
    classDef legacy fill:#3f1d1d,stroke:#7f1d1d,color:#fecaca,stroke-width:2px,stroke-dasharray:5 3

    OPER([Operador SIFAP<br/>servidor público]):::person
    ADMIN([Admin de Configuração<br/>perfil CONFIG_ADMIN]):::person
    AUDITOR([Auditor TCU<br/>read-only]):::person

    SIFAP2["SIFAP 2.0<br/>━━━━━━━━<br/>Modular Monolith<br/>Java 21 + Spring Boot 3.3"]:::system

    LEG["SIFAP Legado<br/>━━━━━━━━<br/>Natural/Adabas<br/>(coexistência via Strangler)"]:::legacy
    AAD["Azure AD<br/>(OAuth2/JWT)"]:::ext
    KV["Azure Key Vault<br/>(secrets)"]:::ext
    SMTP["SMTP Gov.br<br/>(notificações)"]:::ext
    CNAB["Banco do Brasil CNAB<br/>(arquivo retorno)"]:::ext

    OPER -->|HTTPS / Web Admin| SIFAP2
    ADMIN -->|HTTPS / Web Admin| SIFAP2
    AUDITOR -->|HTTPS / Relatórios read-only| SIFAP2

    SIFAP2 <-.->|"Shadow-run<br/>(export noturno read-only)"| LEG
    SIFAP2 -->|OIDC| AAD
    SIFAP2 -->|fetch secret| KV
    SIFAP2 -->|envio| SMTP
    SIFAP2 <-->|upload remessa / download retorno| CNAB
```

### Atores e Sistemas

| Tipo | Nome | Descrição | Interação |
|---|---|---|---|
| Pessoa | Operador SIFAP | Servidor público que cadastra beneficiários, dispara cálculo, consulta pagamento | UI Next.js + chamadas REST |
| Pessoa | Admin Configuração | Gerencia `Programa`, `FaixaRenda`, flags Strangler | UI Next.js + perfil `CONFIG_ADMIN` |
| Pessoa | Auditor TCU | Consome relatórios e eventos de auditoria | UI read-only + export CSV |
| Sistema | **SIFAP 2.0** | O sistema-alvo deste design | — |
| Sistema externo | SIFAP Legado | Natural/Adabas — mantido por 3 ciclos para shadow-run; depois desativado | Export CSV noturno read-only |
| Sistema externo | Azure AD | Autenticação federada | OIDC / OAuth2 JWT |
| Sistema externo | Azure Key Vault | Custódia de secrets (DB password, JWT signing key) | Managed Identity |
| Sistema externo | SMTP Gov.br | Envio de notificações | Spring Mail |
| Sistema externo | Banco do Brasil CNAB | Recebimento de remessas + retorno de conciliação | SFTP |

---

## 3. C4 Level 2 — Containers

```mermaid
flowchart TB
    classDef person fill:#0c4a6e,stroke:#0369a1,color:#e0f2fe,stroke-width:2px
    classDef container fill:#0f172a,stroke:#334155,color:#e2e8f0,stroke-width:2px
    classDef store fill:#14532d,stroke:#15803d,color:#dcfce7,stroke-width:2px
    classDef ext fill:#3f1d1d,stroke:#7f1d1d,color:#fecaca,stroke-width:2px

    USER([Operador / Admin / Auditor]):::person

    subgraph AKS["Azure Kubernetes Service — namespace sifap"]
        WEB["Admin Web<br/>━━━━━━━━<br/>Next.js 15 App Router<br/>TS strict · Tailwind · shadcn/ui"]:::container
        API["API Monolith<br/>━━━━━━━━<br/>Java 21 + Spring Boot 3.3<br/>app.jar (5 módulos Maven)"]:::container
        SCHED["Scheduler<br/>━━━━━━━━<br/>mesmo app.jar com<br/>profile=scheduler<br/>(@Scheduled + Quartz)"]:::container
    end

    subgraph AzData["Azure Managed Services"]
        PG[("PostgreSQL 16<br/>Azure Flexible Server<br/>schemas: calculo, beneficiarios,<br/>programas, pagamentos, auditoria")]:::store
        KV[("Azure Key Vault<br/>secrets")]:::ext
        BLOB[("Azure Blob Storage<br/>arquivos CNAB + golden-master")]:::store
        AAD[("Azure AD")]:::ext
    end

    LEG[("SIFAP Legado<br/>Adabas — read-only export")]:::ext
    BB[("Banco do Brasil<br/>SFTP CNAB")]:::ext
    SMTP[("SMTP Gov.br")]:::ext

    USER -->|HTTPS| WEB
    WEB -->|REST /api/v1/* + Bearer JWT| API
    USER -->|OAuth2 PKCE| AAD
    WEB -->|token| AAD

    API -->|JDBC| PG
    API -->|Managed Identity| KV
    API -->|SDK| BLOB
    API -->|SMTP| SMTP

    SCHED -->|JDBC| PG
    SCHED -->|SFTP get/put| BB
    SCHED -->|read CSV export noturno| LEG
    SCHED -->|read golden-master| BLOB
```

### Containers

| Container | Tecnologia | Responsabilidade | Escala |
|---|---|---|---|
| **Admin Web** | Next.js 15 + TS 5.5 + Tailwind + shadcn/ui | UI para Operador/Admin/Auditor; server components quando possível | 2 réplicas atrás de Azure App Gateway |
| **API Monolith** | Java 21 · Spring Boot 3.3 · `app.jar` | Expõe REST `/api/v1/*`; executa todos os 5 BCs em processo | 3+ réplicas, HPA por CPU |
| **Scheduler** | Mesmo `app.jar` com `--spring.profiles.active=scheduler` | Lote mensal de cálculo, `ShadowRunJob` diário, `RecalculoJob`, integração CNAB | 1 réplica singleton (lock via Quartz Cluster) |
| **PostgreSQL 16** | Azure Flexible Server (HA zone-redundant) | Persistência única; 5 schemas isolados por GRANT | 4 vCPU / 16GB / 256GB SSD |
| **Blob Storage** | Azure Blob | Arquivos CNAB enviados/recebidos + golden-master CSV | Standard LRS |
| **Key Vault** | Azure Key Vault | Secrets (DB, JWT, SMTP, SFTP key) | Premium HSM |

---

## 4. C4 Level 3 — Components dentro de API Monolith

```mermaid
flowchart LR
    classDef bc fill:#0f172a,stroke:#334155,color:#e2e8f0,stroke-width:2px
    classDef shared fill:#1e293b,stroke:#64748b,color:#f1f5f9,stroke-width:2px,stroke-dasharray:5 3
    classDef leg fill:#3f1d1d,stroke:#7f1d1d,color:#fecaca,stroke-width:2px

    subgraph App["app.jar — Spring Boot Application"]
        subgraph SK["shared-kernel (JAR)"]
            PORTS["Ports:<br/>BeneficiarioPort, FaixaRendaPort,<br/>ProgramaPort, AuditoriaPort"]:::shared
            EVTS["Eventos:<br/>BeneficioCalculadoEvent,<br/>DivergenciaShadowRunEvent,<br/>ParametroAlteradoEvent"]:::shared
        end

        subgraph BEN["modulo-beneficiarios"]
            BENAPI["REST /api/v1/beneficiarios"]:::bc
            BENSVC["BeneficiarioService<br/>FaixaRendaService"]:::bc
            BENREPO["JPA Repos<br/>schema: beneficiarios"]:::bc
        end

        subgraph PROG["modulo-programas"]
            PROGAPI["REST /api/v1/programas"]:::bc
            PROGSVC["ProgramaService"]:::bc
            PROGREPO["JPA Repos<br/>schema: programas"]:::bc
        end

        subgraph CALC["modulo-calculo (foco da feature 002)"]
            CALCAPI["REST /api/v1/calculos<br/>/api/v1/calculos/recalculos"]:::bc
            CALCSVC["CalculoService<br/>RecalculoService"]:::bc
            CALCDOM["Domain VOs<br/>Idade, FatorIdade,<br/>FatorFamilia, FaixaRendaAplicada"]:::bc
            LEGADP["LegacyBatchAdapter<br/>(ADR-CALC-003)"]:::leg
            PARITY["ShadowRunComparator<br/>+ GoldenMasterRunner"]:::bc
        end

        subgraph PAG["modulo-pagamentos"]
            PAGAPI["REST /api/v1/pagamentos"]:::bc
            PAGSVC["PagamentoService<br/>ConciliacaoService"]:::bc
            PAGREPO["JPA Repos<br/>schema: pagamentos"]:::bc
        end

        subgraph AUD["modulo-auditoria (impl do Shared Kernel)"]
            AUDIMPL["AuditoriaPortImpl<br/>(append-only)"]:::bc
            AUDREPO["JPA Repo<br/>schema: auditoria<br/>particionado pg_partman"]:::bc
        end
    end

    BENAPI --> BENSVC --> BENREPO
    BENSVC -.implementa.-> PORTS
    PROGAPI --> PROGSVC --> PROGREPO
    PROGSVC -.implementa.-> PORTS

    CALCAPI --> CALCSVC --> CALCDOM
    CALCSVC -.usa.-> PORTS
    CALCSVC -.publica.-> EVTS
    CALCSVC -.compara via.-> LEGADP
    PARITY --> LEGADP
    PARITY -.publica.-> EVTS

    PAGAPI --> PAGSVC --> PAGREPO
    PAGSVC -.escuta.-> EVTS
    PAGSVC -.recalcular.-> CALCSVC

    AUDIMPL --> AUDREPO
    AUDIMPL -.implementa.-> PORTS
```

**Convenção de pacotes (cada módulo):**

```text
br.gov.sifap.<modulo>/
├── api/             # @RestController, OpenAPI annotations
├── application/     # @Service (casos de uso) + @Transactional
├── domain/          # entidades JPA, value objects, eventos próprios
├── infrastructure/  # JPA repos, adapters externos, configs
└── config/          # @Configuration, beans, properties
```

---

## 5. Deployment View

```mermaid
flowchart TB
    classDef az fill:#0c4a6e,stroke:#0284c7,color:#e0f2fe,stroke-width:2px
    classDef pod fill:#0f172a,stroke:#334155,color:#e2e8f0,stroke-width:2px
    classDef ext fill:#3f1d1d,stroke:#7f1d1d,color:#fecaca,stroke-width:2px

    INET([Internet]):::ext

    subgraph AZ["Azure — Região Brazil South"]
        AGW["Application Gateway<br/>WAF + TLS termination"]:::az

        subgraph AKS["AKS — Namespace sifap (prod)"]
            subgraph N1["Node Pool 1"]
                WEBP1["Pod: web-admin (x2)<br/>Next.js"]:::pod
            end
            subgraph N2["Node Pool 2"]
                APIP1["Pod: api (x3+)<br/>app.jar"]:::pod
                SCHP1["Pod: scheduler (x1)<br/>app.jar --profile=scheduler"]:::pod
            end
        end

        PGSRV["Postgres Flexible Server<br/>HA zone-redundant<br/>4 vCPU / 16GB / 256GB"]:::az
        KVSRV["Key Vault (HSM)"]:::az
        BLOBSRV["Blob Storage (LRS)"]:::az
        ACR["Azure Container Registry"]:::az
        LAW["Log Analytics + App Insights"]:::az
    end

    LEG["DC On-Premises<br/>SIFAP Legado / Adabas"]:::ext
    BB["Banco do Brasil<br/>SFTP CNAB"]:::ext

    INET --> AGW --> WEBP1
    INET --> AGW --> APIP1
    WEBP1 --> APIP1
    APIP1 --> PGSRV
    SCHP1 --> PGSRV
    APIP1 -. Managed Identity .-> KVSRV
    SCHP1 -. Managed Identity .-> KVSRV
    APIP1 --> BLOBSRV
    SCHP1 --> BLOBSRV
    APIP1 -. pull .-> ACR
    SCHP1 -. pull .-> ACR
    APIP1 -. telemetry .-> LAW
    SCHP1 -. telemetry .-> LAW
    SCHP1 -. SFTP .-> BB
    SCHP1 -. ExpressRoute / read-only .-> LEG
```

### Decisões de deployment

| Tópico | Decisão | Justificativa |
|---|---|---|
| Orquestração | AKS (Azure Kubernetes Service) | Padrão da casa; Terraform já cobre. |
| Réplicas API | 3+ com HPA por CPU (target 60%) | Stateless; cold start ~5s aceitável. |
| Scheduler | 1 pod singleton + Quartz Cluster lock | Garante exatamente 1 execução de cada job; failover automático via Quartz. |
| Banco | 1 instância Postgres HA zone-redundant | Princípio II — banco compartilhado, schemas separados. |
| Secrets | Azure Key Vault + Workload Identity | Constitution §IV — nunca em código. |
| TLS | Application Gateway termina TLS; mTLS entre pods opcional | Compliance Gov.br. |
| Logs/Métricas | App Insights + Log Analytics | OpenTelemetry no app.jar. |
| Imagens | ACR privado; tag = commit SHA | Rollback por mudança de imagem no Deployment. |

---

## 6. Mapeamento BC ↔ Módulo Maven ↔ Schema Postgres

| Bounded Context (lógico) | Módulo Maven (físico) | Schema Postgres | Owner |
|---|---|---|---|
| `Beneficiarios` | `modulo-beneficiarios` | `beneficiarios` | A definir |
| `Programas` | `modulo-programas` | `programas` | A definir |
| `Calculo` | `modulo-calculo` | (sem schema próprio — só lê via Ports) | Time de Cálculo |
| `Pagamentos` | `modulo-pagamentos` | `pagamentos` | A definir |
| `Auditoria` (Shared Kernel) | `modulo-auditoria` | `auditoria` (particionado) | Time de Compliance |
| (contratos transversais) | `shared-kernel` | — | Arquitetura |

**Regra de import enforçada por ArchUnit:**

```java
@AnalyzeClasses(packages = "br.gov.sifap")
class ModuleBoundaryTest {
  @ArchTest
  static final ArchRule modules_so_dependem_de_shared_kernel =
      noClasses().that().resideInAPackage("br.gov.sifap.calculo..")
        .should().dependOnClassesThat()
        .resideInAnyPackage("br.gov.sifap.beneficiarios..",
                            "br.gov.sifap.programas..",
                            "br.gov.sifap.pagamentos..",
                            "br.gov.sifap.auditoria..");
}
```

---

## 7. Esqueleto OpenAPI consolidado (rotas por BC)

| BC | Path base | Endpoints principais | Contrato detalhado |
|---|---|---|---|
| Beneficiarios | `/api/v1/beneficiarios` | `POST`, `GET /{id}`, `PUT /{id}`, `POST /{id}/dependentes`, `GET /faixas-renda` | (futuro spec) |
| Programas | `/api/v1/programas` | `GET`, `POST`, `PUT /{id}`, `GET /{id}/historico` | (futuro spec) |
| **Calculo (feature 002)** | `/api/v1/calculos` | `POST`, `GET /{id}`, `POST /recalculos`, `GET /recalculos/{jobId}` | [contracts/calculo-api.openapi.yaml](../specs/002-calculo-beneficio/contracts/calculo-api.openapi.yaml) |
| Pagamentos | `/api/v1/pagamentos` | `GET`, `GET /{id}`, `POST /{id}/estornar`, `GET /lotes/{id}` | (futuro spec) |
| Auditoria | `/api/v1/auditoria/eventos` | `GET` (read-only, perfil `AUDITOR`) | (futuro spec) |

Convenções aplicadas em todos os contratos (Constitution + frontend-spec):
- Paths `kebab-case`, recursos no plural.
- Versão na URL (`/v1/`).
- Erros em RFC 7807 (`application/problem+json`).
- `Bearer JWT` via `securitySchemes.bearerAuth`.
- Sem CORS wildcard — origem explícita por ambiente.

---

## 8. Estratégia de migração (visão Strangler Fig)

```mermaid
flowchart LR
    classDef now fill:#3f1d1d,stroke:#7f1d1d,color:#fecaca,stroke-width:2px
    classDef coex fill:#78350f,stroke:#d97706,color:#fef3c7,stroke-width:2px
    classDef done fill:#14532d,stroke:#15803d,color:#dcfce7,stroke-width:2px

    T0["T0 (hoje)<br/>━━━━━━━━<br/>BATCHPGT.NSN<br/>em produção<br/>SIFAP 2.0 = vazio"]:::now
    T1["T1 (+3 sprints)<br/>━━━━━━━━<br/>BATCHPGT.NSN<br/>em produção<br/>SIFAP 2.0 calcula<br/>em sombra"]:::coex
    T2["T2 (+3 ciclos verdes)<br/>━━━━━━━━<br/>Flip flag<br/>SIFAP 2.0 = canônico<br/>BATCHPGT em sombra"]:::coex
    T3["T3 (+30 dias estáveis)<br/>━━━━━━━━<br/>BATCHPGT desativado<br/>schema legado read-only"]:::done

    T0 -->|deploy v1| T1
    T1 -->|"shadow-run<br/>≥99,9% por 3 ciclos"| T2
    T2 -->|"PO sign-off + flag flip"| T3
```

| Fase | Flag relevante | Comportamento |
|---|---|---|
| T0 | — | Sistema novo não roda em produção |
| T1 | `legacy.shadow-run.enabled=true`, `calculo.canonical-source=LEGACY` | BATCHPGT decide; SIFAP 2.0 calcula em paralelo; comparação por job noturno |
| T2 | `calculo.canonical-source=MODERN` | SIFAP 2.0 decide; BATCHPGT roda em sombra; reversível por flag |
| T3 | `legacy.shadow-run.enabled=false` | Adabas read-only; BATCHPGT desativado; em V4 da migração Flyway, `tipo` é dropado |

---

## 9. Constitution Check Final

| Princípio | Atende? | Como |
|---|:---:|---|
| I — Legacy Traceability | PASS | Todo BC referencia DDM/programa origem; ADRs documentam GREENFIELD |
| II — Modular Monolith First | PASS | 1 deployable; 0 broker novo; ArchUnit enforça fronteiras |
| III — Test-First with Legacy Parity | PASS | Golden-master + ShadowRunComparator; pipeline `legacy-parity` é gate |
| IV — Security & Data Protection | PASS | Key Vault + Managed Identity; mascaramento em logs/auditoria |
| V — Strangler Fig | PASS | Bridge em 1 BC; flags T1→T2→T3; reversível em cada etapa |

---

## 10. Definição de Pronto (Estágio 2 · Passo 7)

- [x] C4 L1 (System Context) com atores, sistema-alvo e sistemas externos.
- [x] C4 L2 (Containers) com tecnologia, responsabilidade e protocolo de cada container.
- [x] C4 L3 (Components) dentro de `app.jar` mostrando os 5 módulos + shared-kernel.
- [x] Deployment View com topologia Azure concreta.
- [x] Mapeamento BC ↔ módulo Maven ↔ schema Postgres + regra ArchUnit.
- [x] Esqueleto OpenAPI consolidado por BC.
- [x] Plano Strangler Fig em 4 fases (T0→T3) com flags nomeadas.
- [x] Constitution check final aprovado.
- [ ] Revisão Técnico Líder — pendente.
- [ ] PO sign-off — pendente Passagem #2 (~15:00).

---

— `@architect` · 2026-05-27
