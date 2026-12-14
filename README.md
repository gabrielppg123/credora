# Credora — Credit & Receivables Management

[English version](README.en.md)

Plataforma de gestão de crédito e recebíveis com back-end Java, interface Angular e processamento assíncrono de eventos. A solução integra regras financeiras, persistência relacional, controle de acesso, cache e rastreabilidade de pagamentos em uma arquitetura modular.

## Funcionalidades

- Gestão de clientes, operações de crédito e parcelas.
- Painel financeiro com valores concedidos, contratados, recebidos, a receber e vencidos.
- Pagamentos parciais, controle de saldo e histórico de pagamentos.
- Consulta de recebíveis por cliente, vencimento e situação.
- Publicação de eventos de pagamento via Kafka e visualização de eventos consumidos.
- Perfis administrador e consulta com autorização no back-end.

## Tecnologias

| Camada | Tecnologias |
|---|---|
| Back-end | Java 17, Spring Boot 3.5.16, Spring Security, Spring Data/JPA, Hibernate, JPQL, Criteria Builder |
| Front-end | Angular 21.2.25, TypeScript 5.9.3, HTML, CSS, Nginx |
| Dados | PostgreSQL 17, IBM Db2 11.5.9.0 (perfil alternativo), Redis |
| Eventos | Apache Kafka 4.0.0, Transactional Outbox |
| Qualidade | JUnit, Cucumber, JaCoCo, SonarQube |
| Infraestrutura | Docker, Docker Compose, Kubernetes |
| Automação de entrega | Pipeline YAML Azure DevOps e scripts para GKE/AKS preparados para configuração |

## Arquitetura

```mermaid
flowchart TD
  UI[Angular / Nginx] --> API[REST / Spring Security]
  API --> APP[Casos de uso]
  APP --> DOM[Domínio de crédito]
  APP --> PORT[Porta de persistência]
  PORT --> JPA[JPA / Hibernate]
  JPA --> DB[(PostgreSQL ou Db2)]
  APP --> CACHE[(Redis)]
  DB --> OUT[Transactional Outbox]
  OUT --> K[Kafka]
  K --> AUD[Consumidor de auditoria]
  AUD --> DB
```

A arquitetura combina DDD e Clean Architecture: regras de negócio em Java puro, serviços de aplicação transacionais e adaptadores de infraestrutura. O fluxo de pagamento persiste saldo, pagamento e evento outbox na mesma transação. A publicação assíncrona utiliza entrega pelo menos uma vez, com deduplicação no consumidor. O acesso aos dados combina agregações JPQL, filtros Criteria e carregamento explícito de associações. O cache Redis do resumo tem TTL de 60 segundos e invalidação nas alterações.

## Validação técnica

A V1 foi validada com PostgreSQL, IBM Db2 e Kubernetes local: nove verificações de API e integração em cada ambiente. Quatro testes JUnit e dois cenários Cucumber complementam a cobertura de regras de negócio. A análise SonarQube registrou Quality Gate aprovado. Consulte a [matriz de validação](docs/VALIDACAO.md) para escopo e resultados.

## Execução local

Pré-requisitos: Docker Desktop com Compose V2, containers Linux e Python 3. A partir da raiz do projeto:

```powershell
py -3.15 scripts/configurar_local.py
docker compose up -d --build --wait
```

- Interface: http://localhost:8093
- Saúde da API: http://localhost:8094/actuator/health
- Usuários: `admin` e `consulta`. As senhas correspondentes ficam no `.env` local (`CREDORA_ADMIN_PASSWORD` e `CREDORA_CONSULTA_PASSWORD`). Consulte-o apenas no seu computador; não compartilhe nem versione seus valores.

O configurador gera credenciais aleatórias em instalações novas e preserva as existentes. Para um ambiente Docker anterior sem `.env`, use `py -3.15 scripts/recuperar_credenciais.py` com os containers originais disponíveis. A carga inicial utiliza dados fictícios. As portas web são vinculadas a loopback.

### Demonstração funcional

1. Cadastre um cliente e uma operação de R$ 1.000,00, com taxa total de 10% e três parcelas. O valor contratado será R$ 1.100,00.
2. Registre R$ 100,00 na primeira parcela. Seu saldo será R$ 266,66; o saldo do contrato será R$ 1.000,00.
3. Consulte recebíveis e eventos Kafka. Verifique as restrições de escrita do usuário `consulta`.

### Testes e operação

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\testar-v1.ps1
docker compose ps
docker compose stop
```

O smoke test cria registros de teste na base. O comando `stop` preserva volumes. Para executar JUnit, Cucumber e JaCoCo com Maven e JDK 17 instalados: `mvn -f backend/pom.xml verify`.

## Documentação técnica

- [Validação e resultados](docs/VALIDACAO.md)
- [Ambientes, qualidade e entrega](docs/LABORATORIOS.md)
- [Ciclo Red–Green–Refactor](docs/TDD.md)
- [Integração com Veltrix](https://github.com/gabrielppg123/veltrix): consumo de recebíveis via API REST com perfil de consulta.

As decisões de evolução incluem migrações versionadas de banco, ampliação da cobertura automatizada e configuração dos ambientes de entrega. A infraestrutura local mantém os serviços de dados na rede interna; uma implantação externa requer configuração de TLS, identidade, rede e gestão de segredos adequadas ao ambiente.
