#!/usr/bin/env bash
# Counts how much of Raven's C API compose-raven calls, for docs/api-coverage.md.
#
#   compose/tools/api-coverage.sh [-u HEADER | -g HEADER] [REV]
#
# REV is a commit (default: the working tree). It prints the totals, the coverage of each header as
# Markdown table rows, and the widget types; with -u, only HEADER's unbound functions
# (-u raven_window.h), for the reasons in the table; with -g, only those of them that aren't
# never mapped: the gaps left.
#
# - Declared: every function declared `RAVEN_API` (or `RAVEN_MCP_API`, libraven_mcp's) in
#   include/raven/*.h and include/Raven.h, under its header. A header-only file's `static inline`
#   helpers (raven_test.h) aren't Raven's API, and a name only called or mentioned in a header
#   isn't counted there.
# - Used: a declared name that appears as an identifier in compose-raven's main sources
#   (compose/*/src/*Main/**/*.kt), samples and spikes left out. Appearing once counts, so a
#   function bound for one case counts as used.
# - Widget types: the R_WIDGET_* constants of raven_widget.h, R_WIDGET_LAST_ left out, against
#   those the main sources name.
# - Adjusted: what compose-raven will never map, listed in tools/never-mapped.txt (a header there is
#   all it declares that is unused), left out: used / (declared - never mapped). A listed function that is used is
#   named on stderr, to be taken out of the list.
set -euo pipefail

unbound=
gaps=false
if [[ ${1:-} == -u || ${1:-} == -g ]]; then
    [[ $1 == -g ]] && gaps=true
    unbound=$2
    shift 2
fi

root=$(git -C "$(dirname "$0")" rev-parse --show-toplevel)
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

if [[ $# -gt 0 ]]; then
    git -C "$root" archive "$1" include compose | tar -x -C "$work"
    tree=$work
else
    tree=$root
fi

# A declaration can span lines, so each header is joined into one line and cut at its semicolons.
for header in "$tree"/include/raven/*.h "$tree"/include/Raven.h; do
    tr '\n' ' ' < "$header" | tr ';' '\n' | grep -oE 'RAVEN_(MCP_)?API[^(]*\(' |
        grep -oE '\bR[a-z][A-Za-z0-9_]*[[:space:]]*\($' | sed -E 's/[[:space:]]*\($//' | sort -u |
        sed "s|^|$(basename "$header") |" || true # a header-only file declares none
done | awk '!seen[$2]++' > "$work/declared"

find "$tree/compose" -path '*/src/*Main/*' -name '*.kt' \
    -not -path "$tree/compose/samples/*" -not -path "$tree/compose/spikes/*" -not -path '*/build/*' -print0 |
    xargs -0 cat > "$work/sources"
grep -ohE '\bR[a-z][A-Za-z0-9_]*\b' "$work/sources" | sort -u > "$work/identifiers"
awk 'NR == FNR { used[$1] = 1; next } ($2 in used)' "$work/identifiers" "$work/declared" > "$work/used"

# The functions never mapped: the list's headers expanded to what they declare, and its functions.
list="$tree/compose/tools/never-mapped.txt"
touch "$work/never"
if [[ -f $list ]]; then
    sed -E 's/#.*//; s/[[:space:]]+$//; /^$/d' "$list" > "$work/listed"
    awk 'NR == FNR { listed[$1] = 1; next } ($1 in listed) || ($2 in listed) { print $2 }' "$work/listed" "$work/declared" | sort -u > "$work/never"
    # (a header listed is what it declares that is unused: only functions listed by name are named)
    awk 'NR == FNR { listed[$1] = 1; next } ($2 in listed) { print "never-mapped.txt lists " $2 ", which is used" > "/dev/stderr" }' "$work/listed" "$work/used"
fi

if [[ -n $unbound ]]; then
    comm -23 <(awk -v h="$unbound" '$1 == h { print $2 }' "$work/declared" | sort) \
        <(awk -v h="$unbound" '$1 == h { print $2 }' "$work/used" | sort) |
        if $gaps; then comm -23 - "$work/never"; else cat; fi
    exit 0
fi

declared=$(wc -l < "$work/declared" | tr -d ' ')
used=$(wc -l < "$work/used" | tr -d ' ')
# Per header: used, declared, and never mapped (unused), for the raw and the adjusted figures.
awk 'FILENAME == ARGV[1] { never[$1] = 1; next }
     FILENAME == ARGV[2] { used[$2] = 1; u[$1]++; next }
     { d[$1]++; if (($2 in never) && !($2 in used)) n[$1]++ }
     END { for (h in d) printf "%s %d %d %d\n", h, u[h], d[h], n[h] }' \
    "$work/never" "$work/used" "$work/declared" > "$work/headers"
mappable=$(awk '{ m += $3 - $4 } END { print m }' "$work/headers")
echo "Functions: $used of $declared used ($((100 * used / declared))%)"
echo "Of what compose-raven can map: $used of $mappable ($(( (200 * used / mappable + 1) / 2 ))%)"
echo
echo "| Header | Used | Declared | Coverage | Adjusted |"
echo "|---|---:|---:|---:|---:|"
# By the adjusted figure, highest first; a header with nothing to map (—) last.
awk '{ m = $3 - $4; a = m > 0 ? 100 * $2 / m : -1; printf "%s %d %d %d %.4f\n", $1, $2, $3, m, a }' "$work/headers" |
    sort -k5,5nr -k2,2nr -k3,3nr -k1,1 |
    awk '{ printf "| `%s` | %d | %d | %d%% | %s |\n", $1, $2, $3, int(100 * $2 / $3 + 0.5), ($4 > 0 ? int(100 * $2 / $4 + 0.5) "%" : "—") }'
echo

grep -ohE '\bR_WIDGET_[A-Z0-9_]+\b' "$tree/include/raven/raven_widget.h" | grep -v '^R_WIDGET_LAST_$' | sort -u > "$work/types"
grep -ohE '\bR_WIDGET_[A-Z0-9_]+\b' "$work/sources" | sort -u > "$work/types_used"
echo "Widget types: $(comm -12 "$work/types" "$work/types_used" | wc -l | tr -d ' ') of $(wc -l < "$work/types" | tr -d ' ') bound"
echo "Unbound: $(comm -23 "$work/types" "$work/types_used" | sed 's/^R_WIDGET_//' | paste -sd ' ' -)"
