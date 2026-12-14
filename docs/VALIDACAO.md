# Credora V1 — Validação técnica

## Resultados registrados

| Verificação | Resultado |
|---|---|
| Smoke API/integração — PostgreSQL | 9 verificações aprovadas |
| Smoke API/integração — IBM Db2 | 9 verificações aprovadas |
| Smoke API/integração — Kubernetes local | 9 verificações aprovadas |
| JUnit — regras de domínio | 4 testes aprovados |
| Cucumber — pagamentos | 2 cenários aprovados |
| SonarQube | Quality Gate aprovado |

Os resultados correspondem às execuções realizadas durante a validação da V1. São 27 verificações de smoke em três ambientes e seis testes/cenários de domínio; não são 33 casos unitários distintos. A configuração de credenciais foi posteriormente automatizada, com validação do Compose e do manifesto local de Secret. A regressão após essas alterações deve ser registrada separadamente.

## Escopo das verificações de API

Readiness, cadastro de cliente, parcelamento e arredondamento, pagamento parcial, rejeição de pagamento acima do saldo, filtro Criteria, resumo JPQL e atualização de cache, autorização HTTP 403 para consulta e publicação/consumo de evento Kafka.

## Qualidade

Na análise SonarQube registrada: cobertura de 13,4%, duplicação de 0%, manutenção A, segurança A e confiabilidade B. A ampliação da cobertura, a revisão dos dois hotspots e o tratamento dos apontamentos de confiabilidade são prioridades de evolução. Quality Gate aprovado não equivale a certificação de segurança.

## Rastreabilidade técnica

| Componente | Evidência no código |
|---|---|
| Regras de domínio | `RegraCredito`, `Carteira`, `RegraCreditoTest` |
| Casos de uso e transações | `ServicoCarteira`, `PortaCarteira` |
| Persistência e consultas | `CarteiraJpa`, entidades JPA, JPQL e Criteria |
| Eventos | `EventosJpa`, registros outbox e eventos consumidos |
| Controle de acesso | `Seguranca`, perfis ADMIN e CONSULTA |
| Cache | `CacheRedis`, TTL e invalidação |
| Interface | `frontend/src/app` |
| Ambientes | `compose.yaml`, `compose.db2.yaml`, `infra/k8s` |
| Entrega | `azure-pipelines.yml`, `infra/cloud` |

O pipeline Azure DevOps e os caminhos GKE/AKS estão preparados para integração com infraestrutura existente, sem execução registrada. O Kubernetes local foi validado anteriormente; a criação automatizada do Secret foi verificada localmente e será exercitada em cluster disponível.

## Regressao - 14/12/2026
Maven verify aprovado. Backend saudavel. Nove verificacoes funcionais aprovadas apos a automatizacao das credenciais.
