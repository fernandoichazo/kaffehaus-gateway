#!/usr/bin/env bash
set -euo pipefail

repositorio="${1:?Uso: configurar-repositorio.sh <dueno/repositorio>}"
aprobaciones_develop="${APROBACIONES_DEVELOP:-0}"
aprobaciones_production="${APROBACIONES_PRODUCTION:-0}"
verificaciones=("Politica de ramas" "Pruebas" "Imagen Docker" "Seguridad")

rama_base=$(gh api "repos/$repositorio" --jq .default_branch)
sha_base=$(gh api "repos/$repositorio/git/ref/heads/$rama_base" --jq .object.sha)

for rama in production develop; do
    if ! gh api "repos/$repositorio/git/ref/heads/$rama" > /dev/null 2>&1; then
        gh api -X POST "repos/$repositorio/git/refs" -f ref="refs/heads/$rama" -f sha="$sha_base" > /dev/null
        echo "Rama creada: $rama"
    fi
done

gh api -X PATCH "repos/$repositorio" \
    -f default_branch=develop \
    -F allow_squash_merge=true \
    -F allow_merge_commit=true \
    -F allow_rebase_merge=false \
    -F delete_branch_on_merge=true > /dev/null
echo "Rama por defecto: develop"

verificaciones_json=$(printf '%s\n' "${verificaciones[@]}" | jq -R '{context: .}' | jq -s .)

regla_de_rama() {
    local rama="$1" aprobaciones="$2" metodo="$3" estricta="$4"
    jq -n \
        --arg nombre "Proteccion de $rama" \
        --arg ref "refs/heads/$rama" \
        --argjson aprobaciones "$aprobaciones" \
        --arg metodo "$metodo" \
        --argjson estricta "$estricta" \
        --argjson verificaciones "$verificaciones_json" \
        '{
            name: $nombre,
            target: "branch",
            enforcement: "active",
            conditions: {ref_name: {include: [$ref], exclude: []}},
            rules: [
                {type: "deletion"},
                {type: "non_fast_forward"},
                {type: "pull_request", parameters: {
                    required_approving_review_count: $aprobaciones,
                    dismiss_stale_reviews_on_push: true,
                    require_code_owner_review: false,
                    require_last_push_approval: false,
                    required_review_thread_resolution: true,
                    allowed_merge_methods: [$metodo]
                }},
                {type: "required_status_checks", parameters: {
                    strict_required_status_checks_policy: $estricta,
                    required_status_checks: $verificaciones
                }}
            ]
        }'
}

aplicar_regla() {
    local rama="$1" cuerpo="$2" existente
    existente=$(gh api "repos/$repositorio/rulesets" --jq ".[] | select(.name == \"Proteccion de $rama\") | .id")
    if [ -n "$existente" ]; then
        printf '%s' "$cuerpo" | gh api -X PUT "repos/$repositorio/rulesets/$existente" --input - > /dev/null
    else
        printf '%s' "$cuerpo" | gh api -X POST "repos/$repositorio/rulesets" --input - > /dev/null
    fi
    echo "Reglas aplicadas a $rama"
}

aplicar_regla develop "$(regla_de_rama develop "$aprobaciones_develop" squash true)"
aplicar_regla production "$(regla_de_rama production "$aprobaciones_production" merge false)"
