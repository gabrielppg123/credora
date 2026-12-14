#!/usr/bin/env bash
# Uso: bash infra/cloud/gke.sh PROJETO REGIAO_AR REPOSITORIO CLUSTER LOCALIZACAO_CLUSTER TAG
# Todos os recursos devem existir. Nenhum recurso é criado automaticamente.
set -euo pipefail
project=${1:?}; region=${2:?}; repo=${3:?}; cluster=${4:?}; location=${5:?}; tag=${6:?}
gcloud artifacts repositories describe "$repo" --location "$region" --project "$project" >/dev/null
gcloud auth configure-docker "$region-docker.pkg.dev" --quiet
gcloud container clusters get-credentials "$cluster" --location "$location" --project "$project"
bash "$(dirname "$0")/deploy-existente.sh" "$region-docker.pkg.dev/$project/$repo" "$tag" "gke_${project}_${location}_${cluster}"
