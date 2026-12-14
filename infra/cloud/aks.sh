#!/usr/bin/env bash
# Uso: bash infra/cloud/aks.sh GRUPO_RECURSOS CLUSTER ACR TAG
# Todos os recursos devem existir. Nenhum recurso é criado automaticamente.
set -euo pipefail
group=${1:?}; cluster=${2:?}; acr=${3:?}; tag=${4:?}
registry=$(az acr show --name "$acr" --query loginServer -o tsv)
az acr login --name "$acr"
context="credora-aks-$cluster"
az aks get-credentials --resource-group "$group" --name "$cluster" --context "$context" --overwrite-existing
bash "$(dirname "$0")/deploy-existente.sh" "$registry" "$tag" "$context"
