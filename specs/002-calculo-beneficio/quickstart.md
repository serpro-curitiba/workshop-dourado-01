# Quickstart — Cálculo de Benefício SIFAP

**Branch**: `spec/002-calculo-beneficio` | **Date**: 2026-05-27

Bootstrap do BC `Calculo` em ambiente local em **< 10 minutos**, do clone ao primeiro `POST /api/v1/calculos` retornando 201.

## Pré-requisitos

| Ferramenta | Versão mínima | Verificar |
|---|---|---|
| JDK | 21.0.3 | `java -version` |
| Maven | 3.9.6 | `mvn -version` |
| Docker Desktop | 4.30+ | `docker --version` |
| Docker Compose | v2.27+ | `docker compose version` |
| Git | 2.40+ | `git --version` |

Nada além disso. Sem Redis, sem Kafka, sem JCA — Princípio II.

## 1. Clonar e entrar no branch

```powershell
git clone <repo-url> workshop-dourado-01
cd workshop-dourado-01
git checkout spec/002-calculo-beneficio
```

## 2. Subir Postgres 16 local

```powershell
docker compose up -d postgres
docker compose logs -f postgres   # aguardar "database system is ready"
```

O `docker-compose.yml` da raiz já expõe Postgres em `localhost:5432` com `POSTGRES_DB=sifap`, `POSTGRES_USER=sifap`, `POSTGRES_PASSWORD=sifap_dev` (somente dev — Princípio IV: nunca commitar credenciais de produção).

## 3. Aplicar migrações + carregar seed

```powershell
cd backend
mvn -pl modulo-calculo -am flyway:migrate `
  "-Dflyway.url=jdbc:postgresql://localhost:5432/sifap" `
  "-Dflyway.user=sifap" `
  "-Dflyway.password=sifap_dev"
```

Resultado esperado: 3 migrações aplicadas (`V1__baseline`, `V2__migrate_tipo_a`, `V3__faixa_renda`).

Carregar seed de golden-master (1.000 cálculos reais exportados de `PAGAMENTO-V`):

```powershell
mvn -pl modulo-calculo exec:java "-Dexec.mainClass=br.gov.sifap.calculo.tooling.GoldenMasterLoader"
```

## 4. Rodar a aplicação

```powershell
mvn -pl app spring-boot:run "-Dspring-boot.run.profiles=dev"
```

Logs esperados:
- `Started Application in X.XXX seconds`
- `Tomcat started on port 8080`
- `Flyway: Successfully validated 3 migrations`

Swagger UI: <http://localhost:8080/swagger-ui.html>

## 5. Primeiro cálculo (REQ-CALC-001)

```powershell
$body = @{
  beneficiarioId = "a1b2c3d4-e5f6-7890-abcd-ef1234567890"
  programaId     = "11111111-2222-3333-4444-555555555555"
  competencia    = "2026-05"
} | ConvertTo-Json

Invoke-RestMethod -Uri http://localhost:8080/api/v1/calculos `
  -Method POST -ContentType "application/json" -Body $body
```

Resposta esperada (201 Created):

```json
{
  "id": "...",
  "beneficiarioId": "a1b2c3d4-...",
  "competencia": "2026-05-01",
  "vlrBruto": 312.45,
  "vlrAbono": null,
  "origem": "MENSAL",
  "status": "ATIVO",
  "fatoresAplicados": { "idade": 1.0, "familia": 1.2, "faixaRenda": 1.0 }
}
```

## 6. Verificar paridade com legado

```powershell
mvn -pl modulo-calculo test "-Dtest=ShadowRunParityTest"
```

Resultado esperado: **≥99,9% de paridade** sobre 1.000 cálculos (SC-001). Divergências esperadas (`DIVERGENCIA_ESPERADA_IDADE` causada pela correção de REQ-CALC-003) aparecem categorizadas no relatório `target/parity-report.html`.

## 7. Recálculo retroativo (REQ-CALC-019)

```powershell
$body = @{
  beneficiarioId  = "a1b2c3d4-e5f6-7890-abcd-ef1234567890"
  competenciaDe   = "2026-01"
  competenciaAte  = "2026-04"
  motivo          = "Correção de renda familiar declarada"
} | ConvertTo-Json

Invoke-RestMethod -Uri http://localhost:8080/api/v1/calculos/recalculos `
  -Method POST -ContentType "application/json" -Body $body
```

Resposta 202 Accepted com `Location: /api/v1/calculos/recalculos/{jobId}`. Acompanhar via `GET` desse URL.

## 8. Derrubar tudo

```powershell
docker compose down -v   # -v limpa volumes Postgres
```

## Próximos passos

- Executar `/speckit.tasks` (Passo 8) para gerar a lista de tarefas implementáveis.
- Ver [plan.md](plan.md) para entender layout multi-módulo.
- Ver [data-model.md](data-model.md) para detalhes das entidades JPA.

---

— `@architect` · 2026-05-27
