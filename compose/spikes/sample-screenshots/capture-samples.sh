#!/bin/sh
# Spike for ticket 0540 (Docs: screenshots of the samples): photographs every compose-raven sample
# headless, with no change to its code, through Raven's environment variables (RAVEN_HEADLESS,
# RAVEN_SNAP...: "Driving any application headlessly" in the repository's README.md), and times each.
#
#   capture-samples.sh OUT_DIR [BACKEND] [SCALE] [THEME]
#
# BACKEND is metal (the default) or vulkan (MoltenVK); SCALE is pixels per UI unit (default 2);
# THEME, when given, is a Raven theme or look (RAVEN_THEME, "Light"). The samples must be linked
# first (each sample's launch-<name>, or :samples:<name>:linkReleaseExecutableMacosArm64). Each
# sample runs in OUT_DIR, so files it writes land there. A sample that runs longer than 60 s is
# killed. Prints one line per sample: name, exit code, seconds, and the PNGs written.
set -u

out=${1:?usage: capture-samples.sh OUT_DIR [BACKEND] [SCALE] [THEME]}
backend=${2:-metal}
scale=${3:-2}
theme=${4:-}
compose=$(cd "$(dirname "$0")/../.." && pwd)
mkdir -p "$out"
out=$(cd "$out" && pwd)

for launcher in "$compose"/samples/*/launch-*; do
    name=$(basename "$(dirname "$launcher")")
    exe="$compose/samples/$name/build/bin/macosArm64/releaseExecutable/$name.kexe"
    if [ ! -x "$exe" ]; then
        echo "$name: not linked"
        continue
    fi
    start=$(python3 -c 'import time; print(time.time())')
    (
        cd "$out" || exit 1
        env RAVEN_HEADLESS=1 RAVEN_BACKEND=$backend RAVEN_SCALE=$scale ${theme:+RAVEN_THEME=$theme} \
            RAVEN_SNAP="$out/$name.png" "$exe" > "$out/$name.log" 2>&1 &
        pid=$!
        ( sleep 60 && kill -9 $pid 2> /dev/null ) &
        watchdog=$!
        wait $pid
        code=$?
        { pkill -P $watchdog; kill $watchdog; wait $watchdog; } 2> /dev/null
        exit $code
    ) 2> /dev/null
    code=$?
    seconds=$(python3 -c "import time; print(round(time.time() - $start, 2))")
    pngs=$(cd "$out" && ls "$name".png "$name".*.png 2> /dev/null | tr '\n' ' ')
    echo "$name exit=$code ${seconds}s $pngs"
done
