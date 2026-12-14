# Credora — Credit & Receivables Management

[Versão em português](README.md)

Credit and receivables management platform combining a Java back end, Angular interface, asynchronous event processing, relational persistence, access control and financial reporting.

## Features

- Customer management, credit agreements and installment schedules.
- Financial dashboard with granted, contracted, received, outstanding and overdue amounts.
- Partial payments, balance validation and payment history.
- Receivables filtering by customer, due date and status.
- Kafka payment events and persisted event auditing.
- Administrator and read-only roles enforced by the API.

## Technology stack

Java 17, Spring Boot 3.5.16, Spring Security, JPA/Hibernate, JPQL, Criteria Builder, Angular 21.2.25, TypeScript 5.9.3, PostgreSQL 17, IBM Db2 11.5.9.0 (alternative profile), Redis, Kafka 4.0.0, Docker, Kubernetes, JUnit, Cucumber, JaCoCo and SonarQube. Azure DevOps YAML and GKE/AKS deployment scripts are provided for environment configuration.

## Architecture

A modular monolith organized around domain rules, application use cases and infrastructure adapters. Domain rules are implemented in plain Java. Payment, balance and outbox records are persisted atomically. Events are published asynchronously with at-least-once delivery and consumer-side deduplication. JPQL aggregations, Criteria filters and explicit association fetching support financial queries. Redis summary caching uses a 60-second TTL and invalidation on updates.

See the [architecture diagram](README.md#arquitetura) and [technical validation](docs/VALIDACAO.md).

## Validation

V1 was validated with PostgreSQL, IBM Db2 and local Kubernetes, with nine API/integration checks in each environment. Four JUnit tests and two Cucumber scenarios cover domain behavior. A SonarQube analysis recorded a passing Quality Gate. Azure DevOps, GKE and AKS are configured as optional delivery paths; their execution is not part of the recorded validation.

## Quick start

Requirements: Docker Desktop with Compose V2, Linux containers and Python 3. From the repository root on Windows:

```powershell
py -3.15 scripts/configurar_local.py
docker compose up -d --build --wait
```

- Web interface: http://localhost:8093
- API health: http://localhost:8094/actuator/health
- Usernames: `admin` and `consulta`. Read the corresponding password variables (`CREDORA_ADMIN_PASSWORD` and `CREDORA_CONSULTA_PASSWORD`) in your local `.env` file. Keep that file private and untracked.

The setup script generates random credentials for fresh installations and preserves existing configuration. For a previous Docker installation without `.env`, use `py -3.15 scripts/recuperar_credenciais.py` with the original containers available. Seed records are synthetic; web ports bind to loopback.

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\testar-v1.ps1
docker compose stop
```

The smoke test creates test records. Stopping the environment preserves persistent volumes. With Maven and JDK 17 installed, run `mvn -f backend/pom.xml verify` for JUnit, Cucumber and JaCoCo.

## Engineering documentation

- [Validation results](docs/VALIDACAO.md)
- [Environments and delivery](docs/LABORATORIOS.md)
- [Red–Green–Refactor workflow](docs/TDD.md)
- [Veltrix integration](https://github.com/gabrielppg123/veltrix): receivables imported through the read-only REST API.

Evolution priorities include versioned database migrations, expanded automated coverage and delivery environment configuration. External deployments require environment-appropriate TLS, identity, network and secret management.
