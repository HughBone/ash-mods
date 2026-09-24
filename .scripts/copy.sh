#!/usr/bin/env bash
# Clone every git project in the current directory into ./out (excluding
# gitignored files), and copy each project's build/libs/*.jar into ./out root.
set -euo pipefail

out="out"
mkdir -p "$out"

shopt -s nullglob
found=0

for gitdir in */.git; do
    proj="${gitdir%/.git}"
    found=1

    if [[ -e "$out/$proj" ]]; then
        echo "skip clone: $out/$proj already exists"
    else
        if [[ -n "$(git -C "$proj" status --porcelain)" ]]; then
            echo "warning: $proj has uncommitted changes; clone reflects last commit only" >&2
        fi
        git clone --quiet "$proj" "$out/$proj"
        echo "cloned $proj"
    fi

    jars=("$proj"/build/libs/*.jar)
    if (( ${#jars[@]} )); then
        cp "${jars[@]}" "$out"/
        echo "  copied ${#jars[@]} jar(s) from $proj/build/libs"
    else
        echo "  no jars in $proj/build/libs"
    fi
done

if (( ! found )); then
    echo "no git projects found in $(pwd)" >&2
    exit 1
fi

echo "done -> $(pwd)/$out"
