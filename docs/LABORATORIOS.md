# Ambientes, qualidade e entrega

Todos os comandos abaixo partem da raiz da Credora, exceto quando indicado. Faça somente após validar a execução principal. DB2 e SonarQube podem consumir recursos significativos; rode separadamente. Execute a configuração local antes de iniciar os serviços; mantenha o `.env` privado.

## 1. IBM Db2 LUW

A aplicação oferece um perfil `db2` com driver JCC 11.5.9.0 e `DB2Dialect`. Ele substitui a persistência PostgreSQL pelo Db2; não replica dados entre bancos. O modelo JPA e as consultas são compartilhados. O perfil foi validado com o smoke test de API.

Imagem de laboratório oficial: `icr.io/db2_community/db2:11.5.9.0`. Requer Linux/amd64 e container privilegiado, que concede acesso elevado ao ambiente Docker; use apenas em máquina de laboratório confiável. Leia e aceite os termos IBM, se concordar: https://www.ibm.com/docs/en/db2/11.5.x?topic=deployments-db2-community-edition-docker . O DB2 opcional ingressa na rede `credora_default`, por isso o ambiente principal precisa existir.

```powershell
$env:CREDORA_DB2_LICENSE='accept' # somente se concordar com os termos IBM
$env:CREDORA_DB2_PASSWORD = ((Get-Content .env | Where-Object { $_.StartsWith('CREDORA_DB2_PASSWORD=') }) -split '=', 2)[1]
docker compose -f compose.db2.yaml up -d
docker compose -f compose.db2.yaml logs db2 --tail 100
```

Confirme que o banco CREDORA foi criado e está pronto. Então execute:

```powershell
$env:SPRING_PROFILES_ACTIVE='db2'
$env:DB_URL='jdbc:db2://db2:50000/CREDORA'
$env:DB_USER='db2inst1'
$env:DB_PASSWORD=$env:CREDORA_DB2_PASSWORD
docker compose up -d --force-recreate backend frontend --wait
docker compose logs backend --tail 100
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\testar-v1.ps1
```

Confirme o dialeto e a conexão nos logs, execute as operações e inspecione tabelas (opcional):

```powershell
docker compose -f compose.db2.yaml exec db2 su - db2inst1 -c 'db2 connect to CREDORA && db2 list tables'
```

Voltar para PostgreSQL sem excluir nenhum banco:

```powershell
Remove-Item Env:SPRING_PROFILES_ACTIVE, Env:DB_URL, Env:DB_USER, Env:DB_PASSWORD, Env:CREDORA_DB2_PASSWORD -ErrorAction SilentlyContinue
docker compose up -d --force-recreate backend frontend --wait
docker compose -f compose.db2.yaml stop
```

O cache utiliza prefixos distintos por perfil (`default` e `db2`) e expira em 60 segundos. Para remover somente o container Db2 e manter seu volume, use `docker compose -f compose.db2.yaml down` antes de remover a rede do Compose principal.

## 2. Kubernetes local (sem cloud)

Pré-requisitos: Docker Desktop com Kubernetes habilitado e kubectl, ou cluster local equivalente que tenha acesso às imagens `credora-backend:1.0.0` e `credora-frontend:1.0.0`. Confirme que o contexto é `docker-desktop` antes de aplicar; o script de Secrets é restrito a esse contexto. Preserve os Secrets e volumes existentes. Se as credenciais do cluster diferirem do `.env`, use as credenciais específicas do cluster para o smoke test, sem publicá-las. Em Kind/minikube, carregue as imagens no cluster conforme a ferramenta. Docker Desktop pode exigir configuração da visibilidade de imagens dependendo do provisionador.

```powershell
kubectl config current-context
docker compose build
docker compose stop
kubectl apply -f infra/k8s/namespace.yaml
py -3.15 scripts/configurar_kubernetes.py --create --context docker-desktop
kubectl apply -f infra/k8s/local-infra.yaml
kubectl -n credora rollout status deployment/postgres --timeout=180s
kubectl -n credora rollout status deployment/redis --timeout=120s
kubectl -n credora rollout status deployment/kafka --timeout=180s
kubectl apply -f infra/k8s/apps.yaml
kubectl -n credora rollout status deployment/credora-backend --timeout=300s
kubectl -n credora rollout status deployment/credora-frontend --timeout=180s
kubectl -n credora get pods,svc,pvc
kubectl -n credora port-forward svc/frontend 8093:80
```

Abra http://localhost:8093. Banco separado do Compose. Para rodar a validação da API, abra outro terminal com `kubectl -n credora port-forward svc/backend 8094:8080`. As configurações são de laboratório (um nó Kafka e storage efêmero para Kafka/Redis). Para interromper o ambiente, prefira escalar os Deployments para zero e preserve o namespace, os Secrets e o PVC.

## 3. SonarQube Community Build

A execução padrão não inicia o Sonar. O perfil `qualidade` é opcional. Instância de laboratório com banco incorporado, não indicada para produção. O host precisa cumprir requisitos de memória e kernel do Elasticsearch.

```powershell
docker compose --profile qualidade up -d sonar
```

Abra http://localhost:9001. Configure o administrador local, altere a senha padrão `admin/admin` e crie um token de análise de projeto. Não publique o token. Em seguida:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\sonar.ps1 -Token ([System.Net.NetworkCredential]::new('', (Read-Host 'Token SonarQube' -AsSecureString)).Password)
```

O script executa `mvn verify` + Sonar Scanner para Maven em um container ligado à rede da Credora. O projeto `credora` e o relatório JaCoCo são enviados ao servidor local. A cobertura refere-se ao back-end. A análise da V1 registrou Quality Gate aprovado; veja [validação](VALIDACAO.md).

## 4. Azure DevOps (CI/CD)

Arquivo `azure-pipelines.yml` na raiz. Importe o repositório posteriormente em Azure Repos/GitHub e crie pipeline YAML. CI usa Java 17 e Node 22: `mvn verify`, publicação de testes/cobertura e build Angular. Por padrão não publica imagens e não implanta nada. Opcionalmente ative `executarSonar` e configure `SONAR_TOKEN` (secret) e `SONAR_HOST_URL` acessível ao agente (localhost do seu PC não é acessível a agentes hospedados).

Para CD: configure service connections de registry e Kubernetes, informe `registryHost`, `registryConnection`, `kubernetesConnection`, marque `publicar` e `implantar`. O cluster deve ter namespace `credora`, secret `credora-secrets` e serviços `postgres`, `redis`, `kafka` já provisionados. O estágio Imagens publica tags por Build ID e CD aplica o manifesto com essas tags. Dê ao cluster permissão de pull no registro. Não execute sem revisar limites de custos e acesso.

## 5. Google Cloud Platform — GKE + Artifact Registry

Preparado para um cluster GKE e repositório Artifact Registry Docker **já existentes**. Não cria infraestrutura. Pré-requisitos: gcloud, gke-gcloud-auth-plugin, kubectl, Docker, IAM de push/pull e contexto correto. Faça login e confira projeto/cluster. Use Bash (Git Bash ou WSL) e ajuste os argumentos:

```bash
bash infra/cloud/gke.sh PROJETO REGIAO_REGISTRY REPOSITORIO CLUSTER LOCALIZACAO_CLUSTER TAG
```

O script verifica o registro, autentica o Docker, obtém credenciais do cluster, verifica serviços/secret existentes, constrói/publica imagens e aplica os Deployments/Services. Não há provisionamento de GKE, banco gerenciado ou rede. Para laboratório em cluster próprio, `infra/k8s/local-infra.yaml` pode ser usado após revisão e criação do secret; não é arquitetura de produção. GKE, Artifact Registry, armazenamento e tráfego podem gerar custos.

## 6. Microsoft Azure — AKS + ACR

Preparado para AKS e ACR **já existentes**. Pré-requisitos: az CLI, kubectl, Docker, login Azure e permissões de push/pull. Confirme assinatura, resource group, cluster e registry.

```bash
bash infra/cloud/aks.sh GRUPO_RECURSOS CLUSTER ACR TAG
```

Fluxo equivalente ao GKE. Não cria cluster, registry, banco ou outros recursos. O AKS deve conseguir puxar imagens do ACR. Para GCP e Azure, mantenha o Service frontend como ClusterIP e use port-forward; não exponha a aplicação de laboratório à internet. Os caminhos cloud requerem configuração e validação no ambiente de destino.
