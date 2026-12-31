#!/usr/bin/env bash
# Starts a real Paper server three times with BedrockBridge.jar and checks the logs.
# Usage: paper-smoke-test.sh <26.3|latest> <path to BedrockBridge.jar>
set -uo pipefail
PREFIX="$1"; JAR="$(realpath "$2")"
WORK="$(mktemp -d)"; cd "$WORK"
FAILS=0
pass() { echo "PASS: $*"; }
fail() { echo "FAIL: $*"; FAILS=$((FAILS+1)); }

# ---- pick the Paper version and download it
info="$(curl -fsSL https://fill.papermc.io/v3/projects/paper)"
all="$(jq -r '.versions | if type=="object" then [.[][]] else . end | .[]' <<<"$info" | grep -v -- '-')"
if [ "$PREFIX" = latest ]; then
  ver="$(sort -V <<<"$all" | tail -1)"
else
  ver="$(grep -E "^${PREFIX//./\\.}(\.|$)" <<<"$all" | sort -V | tail -1)"
fi
echo "Paper version: $ver"
[ -n "$ver" ] || { echo "no Paper version matches $PREFIX"; exit 1; }
url="$(curl -fsSL "https://fill.papermc.io/v3/projects/paper/versions/$ver/builds/latest" | jq -r '.downloads["server:default"].url')"
echo "Paper download: $url"
curl -fsSL -o paper.jar "$url" || exit 1

echo "eula=true" > eula.txt
printf 'server-port=25565\nonline-mode=false\n' > server.properties
mkdir -p plugins && cp "$JAR" plugins/BedrockBridge.jar

# ---- run one server session. $1=label  $2=commands (separated by ;)
session() {
  label="$1"; cmds="$2"
  rm -f in; mkfifo in; exec 3<>in
  java -Xmx2G -jar paper.jar --nogui < in > "log-$label.txt" 2>&1 &
  pid=$!
  for _ in $(seq 1 240); do grep -q 'Done (' "log-$label.txt" && break; kill -0 $pid 2>/dev/null || break; sleep 1; done
  grep -q 'Done (' "log-$label.txt" && pass "[$label] server started" || fail "[$label] server did not finish starting"
  sleep 30   # time for BedrockBridge's background setup
  IFS=';' read -ra list <<<"$cmds"
  for c in "${list[@]}"; do echo "$c" >&3; sleep 6; done
  ss -lunp 2>/dev/null | grep -E ':19132\b' > "udp-$label.txt" || true
  echo stop >&3
  for _ in $(seq 1 60); do kill -0 $pid 2>/dev/null || break; sleep 1; done
  kill $pid 2>/dev/null || true
  exec 3>&-
}

session start1 "bedrockbridge status"
echo "--- files after start 1"; ls -l plugins
session start2 "plugins;bedrockbridge status;bedrockbridge tune"
echo "--- Geyser auth-type after tune:"; grep -n "auth-type" plugins/Geyser-Spigot/config.yml || echo "(no config yet)"
session start3 "plugins;bedrockbridge status"

# ---- checks
for f in Geyser-Spigot.jar floodgate-spigot.jar ViaVersion.jar; do
  [ -s "plugins/$f" ] && pass "plugins/$f present ($(du -h plugins/$f | cut -f1))" || fail "plugins/$f missing"
done
grep -q "Enabling BedrockBridge" log-start1.txt && pass "BedrockBridge enabled" || fail "BedrockBridge did not enable"
grep -qiE "Error occurred while enabling BedrockBridge|Could not load 'plugins/BedrockBridge" log-start*.txt && fail "BedrockBridge threw an error" || pass "no BedrockBridge load error"
for p in Geyser-Spigot floodgate ViaVersion; do
  grep -q "Enabling $p" log-start3.txt && pass "$p enabled on 3rd start" || fail "$p not enabled on 3rd start"
done
grep -qiE "Started Geyser on UDP port|Geyser.*started" log-start3.txt && pass "Geyser reports it started" || fail "no Geyser 'started' line"
[ -s udp-start3.txt ] && pass "UDP 19132 is listening" || fail "nothing listening on UDP 19132"
grep -n "auth-type" plugins/Geyser-Spigot/config.yml | grep -qi floodgate && pass "auth-type is floodgate" || fail "auth-type is not floodgate"

echo; echo "===== interesting log lines ====="
for l in start1 start2 start3; do
  echo "----- $l"
  grep -iE "BedrockBridge|Geyser|floodgate|ViaVersion|ERROR|WARN|Exception|Enabling|Done \(" "log-$l.txt" | head -80
done
echo; echo "FAILED CHECKS: $FAILS"
mkdir -p "$GITHUB_WORKSPACE/test-logs-$PREFIX" 2>/dev/null && cp log-*.txt "$GITHUB_WORKSPACE/test-logs-$PREFIX/" 2>/dev/null || true
exit $((FAILS>0))
