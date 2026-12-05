#!/usr/bin/env bash
set -euo pipefail

root=${1:?Usage: deploy-release.sh /absolute/deploy/directory [project-name]}
project=${2:-delivery-system}
[[ $project =~ ^[a-z0-9][a-z0-9_-]*$ ]] || exit 2
[[ $root = /* ]] || { echo 'Deployment directory must be absolute' >&2; exit 2; }
[[ -s $root/app.env ]] || { echo "Create $root/app.env before deploying" >&2; exit 2; }
source_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)
read -r tag < "$source_dir/revision"
[[ $tag =~ ^[0-9a-f]{40}$ ]] || { echo 'Invalid release revision' >&2; exit 2; }

mkdir -p -- "$root/releases"
exec 9>"$root/deploy.lock"
flock 9
release="$root/releases/$tag"
mkdir -p -- "$release"
cp -- "$source_dir/docker-compose.yml" "$source_dir/docker-compose.deploy.yml" "$release/"
previous=''
if [[ -f $root/current ]]; then
    read -r previous < "$root/current"
    [[ $previous =~ ^[0-9a-f]{40}$ ]] || { echo 'Invalid previous revision' >&2; exit 2; }
fi

compose() {
    local revision=$1
    shift
    RELEASE_TAG=$revision docker compose --project-name "$project" --env-file "$root/app.env" \
        -f "$root/releases/$revision/docker-compose.yml" \
        -f "$root/releases/$revision/docker-compose.deploy.yml" "$@"
}

compose "$tag" config --quiet
docker image load -i "$source_dir/images.tar.gz"
if compose "$tag" up -d --no-build --wait --wait-timeout 240; then
    printf '%s\n' "$tag" > "$root/current.next"
    mv -- "$root/current.next" "$root/current"
    compose "$tag" ps
else
    echo "Release $tag failed its health checks." >&2
    compose "$tag" ps --all || true
    if [[ -n $previous && $previous != "$tag" ]]; then
        echo "Restoring release $previous." >&2
        compose "$previous" up -d --no-build --wait --wait-timeout 240
    fi
    exit 1
fi
