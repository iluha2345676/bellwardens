"""Складає docs/BALANCE.md з чисел здібностей і вимірів. Запуск: python3 tools/generate_balance.py"""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
STATS = ROOT / "src/main/resources/data/bellwardens/ability_stats"
LANG = json.loads((ROOT / "src/main/resources/assets/bellwardens/lang/uk_ua.json").read_text(encoding="utf8"))
ORDER = {
    "tide": "shore_wave anchor shallows drowned_bell footsteps",
    "glass": "shard_fan pane lens bubble singing_glass",
    "clay": "clay_lump makitra kiln potters_wheel clay_coat",
    "knot": "lasso trip_line net swing cinch",
    "post": "letters parcel mailbox tube forwarding",
    "clock": "gear pendulum conveyor alarm cuckoo",
    "hive": "sting swarming smoker comb harvest",
    "rime": "fern icebreaker eaves blizzard hoarfrost",
    "rust": "magnet beam corrosion crane oil",
    "voiceless": "heavy_step sidestep wool_ball nook great_hush",
}
HEAD = """# Баланс: усі здібності

Цей файл складає `tools/generate_balance.py` з файлів `data/bellwardens/ability_stats/*.json`. Змінити будь-яке число можна датапаком, без збирання моду.

**Як читати.** Ціна вказана у відгоні (безголосі платять тишею), перезарядка, жест і тривалість у секундах, радіус у блоках. Шкода вказана в очках здоров'я (2 очки дорівнюють одному серцю) для першого рівня дзвонаря. Якщо здібність б'є кілька разів, це шкода одного удару. Кожен рівень дзвонаря додає 3% сили.

**Виміряна шкода за секунду.** Здібність повторювали щоразу після перезарядки впродовж 40 секунд. Перше число стосується однієї цілі, друге трьох цілей разом. Риска означає, що прямої шкоди в цьому бою не було: здібність допоміжна або потребує підготовки, наприклад двох глиняних шарів чи марки на ворогові.
"""
TABLE = "\n| Здібність | Ціна | Перезарядка | Жест | Шкода | Радіус | Тривалість | Виміряно за секунду |\n|---|---|---|---|---|---|---|---|\n"


def number(value):
    return f"{value:g}".replace(".", ",") if value else "–"


def seconds(ticks):
    return number(round(ticks / 20, 2))


def row(key, name, measured):
    stats = json.loads((STATS / f"{key}.json").read_text(encoding="utf8"))
    single, group = measured.get(key, (0, 0))
    shown = f"{number(single)} / {number(group)}" if single or group else "–"
    cells = (name, number(stats["cost"]), seconds(stats["cooldown"]), seconds(stats["cast_time"]), number(stats.get("damage", 0)),
             number(stats.get("radius", 0)), seconds(stats.get("duration", 0)), shown)
    return "| " + " | ".join(cells) + " |\n"


def main():
    measured = {}
    for line in (ROOT / "docs/balance_measured.csv").read_text(encoding="utf8").splitlines()[1:]:
        key, single, group = line.split(",")
        measured[key] = (float(single), float(group))
    text = HEAD
    for attunement, keys in ORDER.items():
        text += f"\n## {LANG['attunement.bellwardens.' + attunement]} (`{attunement}`)\n" + TABLE
        for key in keys.split():
            text += row(key, LANG["ability.bellwardens." + key], measured)
    text += "\n## Обшири\n" + TABLE
    for attunement in list(ORDER)[:-1]:
        text += row("expanse_" + attunement, LANG[f"attunement.bellwardens.{attunement}.expanse"], {})
    text += "\nБезголосі обширу не мають: їхня сила в тиші.\n"
    listed = {key for keys in ORDER.values() for key in keys.split()} | {"expanse_" + key for key in list(ORDER)[:-1]}
    present = {path.stem for path in STATS.glob("*.json")}
    if listed != present:
        raise SystemExit(f"Розбіжність зі списком здібностей: {sorted(listed ^ present)}")
    (ROOT / "docs/BALANCE.md").write_text(text, encoding="utf8")


if __name__ == "__main__":
    main()
