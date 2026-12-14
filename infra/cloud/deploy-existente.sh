#!/usr/bin/env bash
# Uso: bash infra/cloud/deploy-existente.sh REGISTRO/PREFIXO TAG CONTEXTO
# Requer docker autenticado, acesso ao cluster e secrets/infra previamente preparados.
set -euo pipefail
prefix=${1:?Informe o registro/prefixo}; tag=${2:?Informe a tag}; contexto=${3:?Informe o contexto kubectl}
root=$(cd "$(dirname "$0")/../.." && pwd)
cd "$root"
kubectl --context "$contexto" get namespace credora
kubectl --context "$contexto" -n credora get secret credora-secrets >/dev/null
for svc in postgres redis kafka; do kubectl --context "$contexto" -n credora get svc "$svc"; done
for app in backend frontend; do
 docker build -t "$prefix/credora-$app:$tag" "./$app"
 docker push "$prefix/credora-$app:$tag"
done
sed -e "s|image: credora-backend:1.0.0|image: $prefix/credora-backend:$tag|" -e "s|image: credora-frontend:1.0.0|image: $prefix/credora-frontend:$tag|" infra/k8s/apps.yaml | kubectl --context "$contexto" apply -f -
kubectl --context "$contexto" -n credora rollout status deployment/credora-backend --timeout=300s
kubectl --context "$contexto" -n credora rollout status deployment/credora-frontend --timeout=180s
