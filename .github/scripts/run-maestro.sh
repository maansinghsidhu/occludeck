#!/usr/bin/env bash
set -euo pipefail

APP_ID="io.appfactory.occludeck"
MAIN_ACTIVITY="${APP_ID}/.MainActivity"

mkdir -p maestro-artifacts/buttons maestro-artifacts/i18n

echo "Installing Maestro CLI..."
curl -Ls "https://get.maestro.mobile.dev" | bash
MAESTRO_BIN="${HOME}/.maestro/bin/maestro"
"${MAESTRO_BIN}" --version

APK="$(find app/build/outputs/apk/foss/debug -name '*.apk' | head -n 1)"
echo "Installing ${APK}..."
adb install -r "${APK}"

# Start background screen recording (max 180s) for PR visual review
adb shell screenrecord --time-limit 180 /sdcard/maestro-run.mp4 &
REC_PID=$!

MAESTRO_EXIT=0
if [ -d ".maestro" ] && [ -n "$(find .maestro -maxdepth 1 \( -name '*.yaml' -o -name '*.yml' \))" ]; then
  mapfile -t FLOWS < <(find .maestro -maxdepth 1 \( -name '*.yaml' -o -name '*.yml' \) | sort)
  "${MAESTRO_BIN}" test "${FLOWS[@]}" \
    --format junit \
    --output maestro-artifacts/maestro-report.xml \
    --debug-output maestro-artifacts/debug || MAESTRO_EXIT=$?
else
  echo "No .maestro/*.yaml flows found; capturing launch screenshot only."
  adb shell monkey -p "${APP_ID}" -c android.intent.category.LAUNCHER 1
  sleep 4
fi

if [ "${MAESTRO_EXIT}" -ne 0 ]; then
  adb exec-out screencap -p > maestro-artifacts/failure_screen.png || true
  adb shell uiautomator dump /sdcard/fail.xml >/dev/null 2>&1 || true
  adb pull /sdcard/fail.xml maestro-artifacts/failure_ui.xml || true
fi

# Collect any takeScreenshot PNGs and Maestro debug logs regardless of where Maestro placed them
mkdir -p maestro-artifacts/debug
cp -r "${HOME}/.maestro/tests/"* maestro-artifacts/debug/ 2>/dev/null || true
find .maestro maestro-artifacts/debug -type f -name '*.png' 2>/dev/null | while read -r f; do
  base="$(basename "$f")"
  if [[ "$base" =~ ^[0-9]{2}_ ]]; then
    cp -n "$f" "maestro-artifacts/buttons/${base}" || true
  fi
done

adb shell pkill -2 screenrecord || true
wait "${REC_PID}" || true
sleep 2
adb pull /sdcard/maestro-run.mp4 maestro-artifacts/maestro-run.mp4 || true

# 13-Language Real Emulator Screenshot Sweep
LOCALES=(en es pt-BR fr de it ja ko zh-CN hi id tr ar)
I18N_EXIT=0

if [ "${MAESTRO_EXIT}" -eq 0 ]; then
  echo "Starting 13-language real emulator screenshot sweep..."
  # Reset app state cleanly once before i18n sweep so starter deck is fresh
  adb shell pm clear "${APP_ID}" || true

  for LOCALE in "${LOCALES[@]}"; do
    echo "=== Locale sweep: ${LOCALE} ==="
    adb shell am force-stop "${APP_ID}" || true
    adb shell cmd locale set-app-locales "${APP_ID}" --locales "${LOCALE}"
    adb logcat -c
    adb shell am start -W -n "${MAIN_ACTIVITY}"
    sleep 3

    adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_01_home.png"

    # Dump UI hierarchy with retries and tap the localized Settings tab reliably (works in both LTR and Arabic RTL)
    TAP_COORDS=""
    for _ in 1 2 3; do
      adb shell rm -f /sdcard/ui.xml >/dev/null 2>&1 || true
      if adb shell uiautomator dump --compressed /sdcard/ui.xml >/dev/null 2>&1; then
        TAP_COORDS=$(adb exec-out cat /sdcard/ui.xml | python3 - "${LOCALE}" <<'PY' || true
import re, sys, xml.etree.ElementTree as ET
from pathlib import Path

locale = sys.argv[1]
qual_map = {"pt-BR": "pt-rBR", "zh-CN": "zh-rCN", "id": "in"}
qual = qual_map.get(locale, locale)
strings_path = Path("app/src/main/res") / ("values" if qual == "en" else f"values-{qual}") / "strings.xml"
s_root = ET.parse(strings_path).getroot()
nav_settings = next("".join(e.itertext()) for e in s_root.findall("string") if e.attrib.get("name") == "nav_settings")

raw = sys.stdin.read()
start = raw.find("<hierarchy")
if start == -1:
    sys.exit(1)
root = ET.fromstring(raw[start:])
best = None
for node in root.iter("node"):
    txt = node.attrib.get("text", "")
    cd = node.attrib.get("content-desc", "")
    if txt == nav_settings or cd == nav_settings:
        bounds = node.attrib.get("bounds", "")
        m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", bounds)
        if m:
            x1, y1, x2, y2 = map(int, m.groups())
            best = ((x1 + x2) // 2, (y1 + y2) // 2)
            break
if best:
    print(f"{best[0]} {best[1]}")
PY
)
        if [ -n "${TAP_COORDS}" ]; then
          break
        fi
      fi
      sleep 1
    done
    if [ -z "${TAP_COORDS}" ]; then
      # Fallback for Pixel 6 1080x2400 4-tab NavigationBar when uiautomator dump cannot reach idle
      if [ "${LOCALE}" = "ar" ]; then
        TAP_COORDS="135 2270"
      else
        TAP_COORDS="945 2270"
      fi
    fi
    if [ -n "${TAP_COORDS}" ]; then
      read -r TX TY <<< "${TAP_COORDS}"
      adb shell input tap "${TX}" "${TY}"
      sleep 2
      adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_02_settings.png"
    fi

    if adb logcat -d | grep -E "FATAL EXCEPTION|AndroidRuntime: FATAL"; then
      echo "ERROR: Crash detected in logcat for locale ${LOCALE}"
      adb logcat -d > "maestro-artifacts/i18n/${LOCALE}_crash.log" || true
      I18N_EXIT=1
    fi
  done

  # Reset locale back to system default
  adb shell cmd locale set-app-locales "${APP_ID}" --locales "" || true
fi

# Generate contact sheets using Pillow
python3 - <<'PY'
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

def make_sheet(glob_dir: Path, out_path: Path, cols: int = 4, thumb_w: int = 320):
    files = sorted(glob_dir.glob("*.png"))
    if not files:
        print(f"No PNGs found in {glob_dir}, skipping {out_path}")
        return
    thumbs = []
    for f in files:
        try:
            im = Image.open(f).convert("RGB")
            ratio = thumb_w / im.width
            thumb_h = int(im.height * ratio)
            im = im.resize((thumb_w, thumb_h), Image.Resampling.LANCZOS)
            thumbs.append((f.name, im))
        except Exception as e:
            print(f"Failed to load {f}: {e}")
    if not thumbs:
        return
    cell_w = thumb_w + 16
    cell_h = max(im.height for _, im in thumbs) + 34
    rows = (len(thumbs) + cols - 1) // cols
    sheet = Image.new("RGB", (cols * cell_w + 16, rows * cell_h + 16), (245, 243, 238))
    draw = ImageDraw.Draw(sheet)
    font = ImageFont.load_default()
    for idx, (name, im) in enumerate(thumbs):
        r, c = divmod(idx, cols)
        x = 16 + c * cell_w
        y = 16 + r * cell_h
        draw.text((x, y), name[:38], fill=(25, 28, 32), font=font)
        sheet.paste(im, (x, y + 18))
    sheet.save(out_path)
    print(f"Saved contact sheet: {out_path} ({len(thumbs)} images)")

make_sheet(Path("maestro-artifacts/buttons"), Path("maestro-artifacts/buttons_contact_sheet.png"), cols=5)
make_sheet(Path("maestro-artifacts/i18n"), Path("maestro-artifacts/i18n_contact_sheet.png"), cols=4)
PY

if [ "${MAESTRO_EXIT}" -ne 0 ]; then
  exit "${MAESTRO_EXIT}"
fi
exit "${I18N_EXIT}"
