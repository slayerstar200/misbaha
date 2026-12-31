"""يقارن مكتبة mihrab-prayer بملف وزارة الأوقاف لشهر دجنبر 2026."""
import json
import re
from pathlib import Path

from mihrab_prayer import Location, PrayerEngine

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "app/src/main/java/com/misbaha/app"
NAMES = ["fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha"]

js = (ROOT / "app/src/test/resources/horaires-2026-12.js").read_text(encoding="utf-8")
data = json.loads(js[js.index(".push(") + 6 : js.rindex(")")])
official = {v["c"]: v["h"] for v in data["villes"]}

codes = {i: int(c) for i, c in re.findall(
    r'"([\w-]+)" to \((\d+) to "', (SRC / "HabousStore.kt").read_text(encoding="utf-8"))}
coords = {i: (float(a), float(b)) for i, a, b in re.findall(
    r'c\("([\w-]+)",\s*"[^"]*",\s*(-?[\d.]+),\s*(-?[\d.]+)',
    (SRC / "PrayerTimes.kt").read_text(encoding="utf-8"))}


def minutes(t):
    h, m = t.split(":")[:2]
    return int(h) * 60 + int(m)


engine = PrayerEngine()
diffs = {n: [] for n in NAMES}
worst = []
missing = [i for i in codes if i not in coords]

for city, code in codes.items():
    if city not in coords:
        continue
    lat, lng = coords[city]
    # ملف الوزارة بتوقيت GMT
    prepared = engine.prepare(Location(lat, lng, "UTC", country_code="MA", city_name=city))
    for d, row in enumerate(official[code], start=1):
        day = prepared.day(2026, 12, d)
        for k, name in enumerate(NAMES):
            diff = minutes(getattr(day, name).time24) - minutes(row[k])
            diffs[name].append(diff)
            worst.append((abs(diff), city, d, name, diff))

print(f"mihrab-prayer: {len(codes) - len(missing)} مدينة، بلا إحداثيات: {missing}")
for name, v in diffs.items():
    exact = 100 * sum(x == 0 for x in v) / len(v)
    near = 100 * sum(abs(x) <= 1 for x in v) / len(v)
    print(f"{name:8} مطابق {exact:6.2f}%  | فرق دقيقة على الأكثر {near:6.2f}%  | أكبر فرق {max(map(abs, v))} د")
print("أكبر الفروق:")
for _, city, d, name, diff in sorted(worst, reverse=True)[:10]:
    print(f"  {city} يوم {d} {name}: {diff:+d} د")
