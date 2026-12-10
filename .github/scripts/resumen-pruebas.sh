#!/bin/sh
set -eu

directorio="${1:-target/surefire-reports}"
titulo="${2:-Pruebas}"
total=0
fallidas=0
errores=0
omitidas=0

valor() {
    printf '%s' "$1" | sed -n "s/.* $2=\"\([0-9]*\)\".*/\1/p"
}

for reporte in "$directorio"/TEST-*.xml; do
    [ -e "$reporte" ] || continue
    cabecera=$(grep -m1 -o '<testsuite [^>]*>' "$reporte" || true)
    [ -n "$cabecera" ] || continue
    total=$((total + $(valor "$cabecera" tests)))
    fallidas=$((fallidas + $(valor "$cabecera" failures)))
    errores=$((errores + $(valor "$cabecera" errors)))
    omitidas=$((omitidas + $(valor "$cabecera" skipped)))
done

printf '### %s\n\n| Total | Fallidas | Errores | Omitidas |\n|---|---|---|---|\n| %s | %s | %s | %s |\n' \
    "$titulo" "$total" "$fallidas" "$errores" "$omitidas"
