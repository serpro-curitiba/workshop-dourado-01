# Phase 1 — Data Model: Cálculo de Benefício SIFAP

**Branch**: `spec/002-calculo-beneficio` | **Date**: 2026-05-27 | **Author**: `@architect`

## 1. ERD

```mermaid
erDiagram
    BENEFICIARIO ||--o{ DEPENDENTE : "possui (PE legado)"
    BENEFICIARIO ||--o{ PAGAMENTO : "recebe"
    PROGRAMA ||--o{ PAGAMENTO : "origina"
    PROGRAMA ||--o{ FAIXA_RENDA : "pode customizar"
    PAGAMENTO ||--o| PAGAMENTO : "pagamento_retroativo_of"
    PAGAMENTO ||--o{ EVENTO_AUDITORIA : "gera"
    BENEFICIARIO ||--o{ EVENTO_AUDITORIA : "gera"

    BENEFICIARIO {
        UUID id PK
        string cpf UK
        string nome
        date data_nascimento
        numeric renda_familiar
        smallint regiao
        string status
        jsonb telefones
        timestamp criado_em
        timestamp atualizado_em
    }

    DEPENDENTE {
        UUID id PK
        UUID beneficiario_id FK
        string nome
        date data_nascimento
        string grau
    }

    PROGRAMA {
        UUID id PK
        string codigo UK
        string nome
        numeric vlr_base
        numeric fator_reajuste
        boolean aplica_abono_natalino
        date vigente_de
        date vigente_ate
    }

    FAIXA_RENDA {
        UUID id PK
        smallint ordem
        numeric valor_teto
        numeric fator
        date vigente_de
        date vigente_ate
        UUID programa_id FK
    }

    PAGAMENTO {
        UUID id PK
        UUID beneficiario_id FK
        UUID programa_id FK
        date competencia
        numeric vlr_bruto
        numeric vlr_abono
        string origem
        string status
        UUID pagamento_retroativo_of FK
        timestamp criado_em
    }

    EVENTO_AUDITORIA {
        UUID id PK
        string tipo
        UUID entidade_id
        string entidade_tipo
        jsonb payload
        timestamp ocorrido_em
    }
```

## 2. Entidades JPA — esqueletos

### 2.1 `Beneficiario` (owned por `Beneficiarios`)

```java
@Entity @Table(name = "beneficiario",
  indexes = @Index(name = "idx_benef_cpf", columnList = "cpf", unique = true))
public class Beneficiario {
    @Id private UUID id;
    @Column(length = 11, nullable = false, unique = true) private String cpf;
    @Column(nullable = false) private String nome;
    @Column(name = "data_nascimento", nullable = false) private LocalDate dataNascimento;
    @Column(name = "renda_familiar", precision = 15, scale = 2) private BigDecimal rendaFamiliar;
    @Column(nullable = false) private Short regiao;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private StatusBeneficiario status;
    @JdbcTypeCode(SqlTypes.JSON) @Column(columnDefinition = "jsonb") private List<String> telefones;
    @OneToMany(mappedBy = "beneficiario", cascade = ALL, orphanRemoval = true)
    private List<Dependente> dependentes = new ArrayList<>();
}
```

**Decisões de mapeamento (BENEFICIARIO-V legado):**
- PE `DEPENDENTES` → `@OneToMany` para entidade `Dependente` (R4 do research).
- MU `TELEFONES` → `@JdbcTypeCode(SqlTypes.JSON)` em JSONB.
- Super-descriptor `CPF-IDX` → `unique = true` + `@Index`.

### 2.2 `ProgramaSocial` (owned por `Programas`)

```java
@Entity @Table(name = "programa")
public class ProgramaSocial {
    @Id private UUID id;
    @Column(nullable = false, unique = true) private String codigo;
    @Column(nullable = false) private String nome;
    @Column(name = "vlr_base", precision = 15, scale = 2, nullable = false) private BigDecimal vlrBase;
    @Column(name = "fator_reajuste", precision = 5, scale = 4, nullable = false) private BigDecimal fatorReajuste;
    @Column(name = "aplica_abono_natalino", nullable = false) private boolean aplicaAbonoNatalino;
    @Column(name = "vigente_de", nullable = false) private LocalDate vigenteDe;
    @Column(name = "vigente_ate") private LocalDate vigenteAte;
}
```

**Decisões:**
- Campo legado `TIPO CHAR(1)` substituído por `aplica_abono_natalino BOOLEAN` (ADR-CALC-005).
- PE `FAIXAS` removida — externalizada em `faixa_renda` (R5 do research).

### 2.3 `FaixaRenda` (owned por `Beneficiarios`)

```java
@Entity @Table(name = "faixa_renda",
  uniqueConstraints = @UniqueConstraint(
    name = "uq_faixa_ordem_vigencia",
    columnNames = {"ordem", "vigente_de", "programa_id"}))
public class FaixaRenda {
    @Id private UUID id;
    @Column(nullable = false) private Short ordem;
    @Column(name = "valor_teto", precision = 15, scale = 2, nullable = false) private BigDecimal valorTeto;
    @Column(precision = 5, scale = 4, nullable = false) private BigDecimal fator;
    @Column(name = "vigente_de", nullable = false) private LocalDate vigenteDe;
    @Column(name = "vigente_ate") private LocalDate vigenteAte;
    @ManyToOne(fetch = LAZY)
    @JoinColumn(name = "programa_id")
    private ProgramaSocial programa;
}
```

**Invariante:** para qualquer competência `c`, deve existir cobertura **completa e não-sobreposta** de faixas vigentes. Validado por teste de integração `FaixaRendaCoverageTest`.

### 2.4 `Pagamento` (owned por `Pagamentos`)

```java
@Entity @Table(name = "pagamento",
  indexes = {
    @Index(name = "idx_pgto_benef_comp", columnList = "beneficiario_id, competencia"),
    @Index(name = "idx_pgto_status", columnList = "status")
  },
  uniqueConstraints = @UniqueConstraint(
    name = "uq_pgto_benef_comp_ativo",
    columnNames = {"beneficiario_id", "competencia", "status"}))
public class Pagamento {
    @Id private UUID id;
    @Column(name = "beneficiario_id", nullable = false) private UUID beneficiarioId;
    @Column(name = "programa_id", nullable = false) private UUID programaId;
    @Column(nullable = false) private LocalDate competencia;
    @Column(name = "vlr_bruto", precision = 15, scale = 2, nullable = false) private BigDecimal vlrBruto;
    @Column(name = "vlr_abono", precision = 15, scale = 2) private BigDecimal vlrAbono;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private Origem origem;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private StatusPagamento status;
    @Column(name = "pagamento_retroativo_of") private UUID pagamentoRetroativoOf;
}

public enum Origem { MENSAL, RECALCULO }
public enum StatusPagamento { ATIVO, ESTORNADO }
```

**Decisões:**
- Super-descriptor legado `CHAVE-COMP (BENEF-ID + COMPETENCIA)` → índice composto + `UNIQUE` parcial via status.
- `pagamento_retroativo_of` é FK self para suportar REQ-CALC-019 (auditoria do estorno).

### 2.5 `EventoAuditoria` (Shared Kernel — `Auditoria`)

```java
@Entity @Table(name = "evento_auditoria")
@Immutable
public class EventoAuditoria {
    @Id private UUID id;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 40)
    private TipoEvento tipo;
    @Column(name = "entidade_id") private UUID entidadeId;
    @Column(name = "entidade_tipo", length = 40) private String entidadeTipo;
    @JdbcTypeCode(SqlTypes.JSON) @Column(columnDefinition = "jsonb")
    private Map<String, Object> payload;
    @Column(name = "ocorrido_em", nullable = false) private Instant ocorridoEm;
}

public enum TipoEvento {
    BENEFICIO_CALCULADO, BENEFICIO_RECALCULADO,
    RENDA_ACIMA_TETO, REGIAO_DESCONHECIDA,
    DADOS_CADASTRAIS_INVALIDOS, PROGRAMA_INVALIDO,
    SHADOW_CALC, DIVERGENCIA_ESPERADA_IDADE,
    DEPENDENTES_ALTO, CONFIGURACAO_AUSENTE
}
```

**Decisões:**
- Particionamento mensal via `pg_partman` (configurado em Flyway `V1`).
- Sem `@OneToMany` cruzando módulos — referência por `entidadeId + entidadeTipo` (string), nunca FK rígida.
- Payload **deve ser mascarado pelo emissor** antes de chamar `AuditoriaPort.publicar(...)` (Princípio IV).

## 3. Value Objects (BC `Calculo`)

Não persistidos. Vivem em `modulo-calculo/domain/`:

- `Idade` — wrap em `Period.between(dataNascimento, competencia.atDay(1))` (REQ-CALC-003).
- `FatorIdade` — pure function da idade (BATCHPGT L264-L274). Tabela mapeada via `switch` Java 21.
- `FatorFamilia` — pure function do nº de dependentes (BATCHPGT L249-L256).
- `FaixaRendaAplicada` — resultado de `FaixaRendaPort.vigentes(comp)` + binary search por `valorTeto`.
- `ResultadoCalculo` — record com `vlrBruto`, `vlrAbono`, `fatoresAplicados`, `divergenciaShadow` (Optional).

## 4. Migrações Flyway

| Versão | Arquivo | Conteúdo |
|---|---|---|
| V1 | `V1__baseline.sql` | Schemas + tabelas core + `pg_partman` setup |
| V2 | `V2__migrate_tipo_a.sql` | Adiciona `aplica_abono_natalino`, migra `TIPO='A'` → `true`, mantém coluna `tipo` por 1 ciclo (ADR-CALC-005) |
| V3 | `V3__faixa_renda.sql` | Cria `faixa_renda` + seed reproduzindo `#FAIXA-RENDA(1..3)` do BATCHPGT L97-L98 |
| V4 | (futuro) `V4__drop_tipo.sql` | Remove coluna legada `tipo` após PO confirmar 1 ciclo verde |

## 5. Rastreabilidade REQ ↔ Entidade

| REQ-CALC | Entidades envolvidas |
|---|---|
| 001, 002, 006, 009, 012, 013 | (sem owned no BC Calculo — usa Beneficiario + Programa + FaixaRenda via portas) |
| 003 | Value Object `Idade` (GREENFIELD) |
| 004 | `Beneficiario` (validação status) |
| 005 | `Beneficiario.regiao` |
| 007 | `FaixaRenda` (NOVA) |
| 008, 015 | `EventoAuditoria` (SHADOW_CALC, DIVERGENCIA_*) |
| 010, 011 | `ProgramaSocial.aplicaAbonoNatalino` + `Pagamento.vlrAbono` |
| 014, 016, 017 | `EventoAuditoria` (vários tipos) |
| 018 | Validação 422 em controller — sem entidade |
| 019 | `Pagamento.status`, `Pagamento.origem`, `Pagamento.pagamentoRetroativoOf` |

---

— `@architect` · 2026-05-27
