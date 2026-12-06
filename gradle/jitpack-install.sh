#!/usr/bin/env bash
set -euo pipefail

root=$(pwd -P)
mkdir -p build
forge_checkout=$(mktemp -d "$root/build/jitpack-forge.XXXXXX")
trap 'rm -rf -- "$forge_checkout"' EXIT

# Give each build its own Stonecutter outputs and Loom cache.
git ls-files -z | tar --null -T - -cf - | tar -xf - -C "$forge_checkout"

args=(--no-daemon --configure-on-demand --parallel --max-workers=2 --console=plain
      "-PjitpackGroup=$GROUP.$ARTIFACT" "-PjitpackVersion=$VERSION" "$@")

# Use qualified tasks so Gradle configures only the requested loader projects.
publish() {
    local loader properties version
    local tasks=()
    for loader in "$@"; do
        for properties in "$loader"/versions/*/gradle.properties; do
            version=${properties%/gradle.properties}
            tasks+=(":$loader:${version##*/}:publishToMavenLocal")
        done
    done
    if [[ $1 != forge ]]; then
        tasks+=(':ecs-processor:publishToMavenLocal')
    fi
    bash gradlew "${args[@]}" "${tasks[@]}"
}

(
    cd "$forge_checkout"
    export GRADLE_USER_HOME="$forge_checkout/.gradle-user-home"
    publish forge
) &
forge_pid=$!

status=0
publish fabric neoforge || status=$?
wait "$forge_pid" || status=$?
exit "$status"
