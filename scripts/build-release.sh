#!/usr/bin/env bash
set -euo pipefail

tag=${1:?Usage: build-release.sh COMMIT_SHA OUTPUT_ARCHIVE}
output=${2:?Missing output archive path}
[[ $tag =~ ^[0-9a-f]{40}$ ]] || { echo 'Expected a full Git commit SHA' >&2; exit 2; }
workspace=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)
output=$(realpath -m -- "$output")
temp=$(mktemp -d)
trap 'rm -rf -- "$temp"' EXIT
cd "$workspace"

services=(auth-service catalog-service order-service delivery-service payment-service)
options=()
images=()
for service in "${services[@]}"; do
    image="delivery-system/$service:$tag"
    options+=(--set "$service.tags=$image")
    images+=("$image")
done
docker buildx bake -f docker-compose.yml --load "${options[@]}" "${services[@]}"
docker image save "${images[@]}" | gzip -1 > "$temp/images.tar.gz"
cp docker-compose.yml docker-compose.deploy.yml scripts/deploy-release.sh "$temp/"
printf '%s\n' "$tag" > "$temp/revision"
tar --force-local -cf "$output.part" -C "$temp" revision docker-compose.yml docker-compose.deploy.yml deploy-release.sh images.tar.gz
mv -- "$output.part" "$output"
