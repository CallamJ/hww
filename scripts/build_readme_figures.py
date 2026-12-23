"""Draw the README's anatomy figure from docs/examples/MyRobot.java.

Run it after changing that file, then look at the two SVGs it writes to docs/assets/readme/.
It prints the line counts, which the README's alt text repeats. The hero banner is edited
directly and isn't made here.
"""

import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "docs/examples/MyRobot.java"
OUT = ROOT / "docs/assets/readme"

SANS = 'system-ui, -apple-system, "Segoe UI", Roboto, "Helvetica Neue", "Noto Sans", Arial, sans-serif'

# The figure is written twice. The two files differ only in these colors.
PALETTES = {
    "light": dict(ink="#171f35", soft="#5c6370", accent="#d9a400",
                  card=".035", edge=".14", plain=".26", keyword=".62", comment=".14"),
    "dark": dict(ink="#fff9f3", soft="#9da3ae", accent="#f6e207",
                 card=".04", edge=".16", plain=".3", keyword=".72", comment=".16"),
}


def n(value: float) -> str:
    text = f"{value:.1f}"
    if text.endswith(".0"):
        text = text[:-2]
    return "0" if text == "-0" else text


# Anatomy: every line of the file as a row of bars, grouped by what the lines do.

WIDTH = 830
GAP = 18            # between cards
PAD = 12            # inside a card
PITCH = 6           # from one line to the next
BAR = 3.4
HEAD = 66           # room for the larger labels on narrow screens

KEYWORDS = set("package import static public private protected final class abstract extends implements return new if "
               "void boolean double int true false".split())

# A group starts at the first line matching its pattern and runs to the next group, so each one
# takes the blank line after it and the counts add up to the file.
GROUPS = [
    ("Imports", r"package "),
    ("Robot", r"public class "),
    ("Auto", r".* extends RobotAuto<"),
    ("Teleop", r".* extends RobotTeleOp<"),
    ("Opmodes", r"\s*@(Autonomous|TeleOp)\("),
]


def groups(lines: list[str]) -> list[tuple[str, int, int]]:
    starts = []
    for title, pattern in GROUPS:
        found = [i for i, line in enumerate(lines) if re.match(pattern, line)]
        if not found:
            raise RuntimeError(f"No line in {SOURCE.name} starts the {title} group")
        starts.append(found[0])
    if starts != sorted(starts):
        raise RuntimeError(f"The groups in {SOURCE.name} are out of order")
    ends = starts[1:] + [len(lines)]
    return [(title, first, last) for (title, _), first, last in zip(GROUPS, starts, ends)]


def tokens(line: str):
    """Yields (column, length, kind) for each run of characters without a space."""
    if line.strip().startswith("//"):
        yield len(line) - len(line.lstrip()), len(line.strip()), "comment"
        return
    for match in re.finditer(r'"[^"]*"|\S+', line):
        word = match.group()
        if word.startswith("@"):
            kind = "accent"
        elif word.startswith('"') or re.fullmatch(r"[-(]*\d[\d.]*[),;]*", word):
            kind = "accent"
        elif re.sub(r"\W", "", word) in KEYWORDS:
            kind = "keyword"
        else:
            kind = "plain"
        yield match.start(), len(word), kind


def anatomy(scheme: str, lines: list[str]) -> str:
    p = PALETTES[scheme]
    found = groups(lines)
    card_width = (WIDTH - GAP * (len(found) - 1)) / len(found)
    column = (card_width - 2 * PAD) / max(len(line) for line in lines)
    parts = []
    for i, (title, first, last) in enumerate(found):
        x = i * (card_width + GAP)
        height = (last - first) * PITCH + 2 * PAD - (PITCH - BAR)
        parts.append(f'  <text class="title" x="{n(x + 1)}" y="27">{title}</text>')
        parts.append(f'  <text class="count" x="{n(x + 1)}" y="53">{last - first} lines</text>')
        parts.append(f'  <rect class="card" x="{n(x + .5)}" y="{HEAD}.5" width="{n(card_width - 1)}" height="{n(height)}" rx="7"/>')
        bars: dict[str, list[str]] = {}
        for row, line in enumerate(lines[first:last]):
            y = HEAD + PAD + row * PITCH + BAR / 2
            for start, length, kind in tokens(line):
                bars.setdefault(kind, []).append(f"M{n(x + PAD + start * column)} {n(y)}h{n(max(length * column - 1.2, 1))}")
        parts += [f'  <path class="{kind}" d="{"".join(d)}"/>' for kind, d in bars.items()]
    height = round(HEAD + max(last - first for _, first, last in found) * PITCH + 2 * PAD + 2)
    counts = ", ".join(f"{title.lower()} {last - first}" for title, first, last in found)
    body = "\n".join(parts)
    return f"""<svg xmlns="http://www.w3.org/2000/svg" width="{WIDTH}" height="{height}" viewBox="0 0 {WIDTH} {height}" role="img" aria-labelledby="t d">
  <title id="t">The {len(lines)} lines of {SOURCE.name}, grouped by what they do</title>
  <desc id="d">Each line of the file is drawn as a row of bars. Lines in each group: {counts}.</desc>
  <!-- Made by scripts/build_readme_figures.py from docs/examples/{SOURCE.name}. Don't edit by hand. -->
  <style>
    text {{ font-family: {SANS}; }}
    .title {{ font-size: 18px; font-weight: 650; fill: {p["ink"]}; }}
    .count {{ font-size: 16px; fill: {p["soft"]}; }}
    @media (max-width: 580px) {{
      .title {{ font-size: 27px; }}
      .count {{ font-size: 24px; }}
    }}
    .card {{ fill: {p["ink"]}; fill-opacity: {p["card"]}; stroke: {p["ink"]}; stroke-opacity: {p["edge"]}; }}
    path {{ fill: none; stroke: {p["ink"]}; stroke-width: {BAR}; stroke-linecap: round; }}
    .plain {{ stroke-opacity: {p["plain"]}; }}
    .keyword {{ stroke-opacity: {p["keyword"]}; }}
    .comment {{ stroke-opacity: {p["comment"]}; }}
    .accent {{ stroke: {p["accent"]}; }}
  </style>
{body}
</svg>
"""


def main() -> None:
    lines = SOURCE.read_text(encoding="utf-8").splitlines()
    OUT.mkdir(parents=True, exist_ok=True)
    for scheme in PALETTES:
        (OUT / f"anatomy-{scheme}.svg").write_text(anatomy(scheme, lines), encoding="utf-8")
    counts = ", ".join(f"{title} {last - first}" for title, first, last in groups(lines))
    print(f"{SOURCE.name}: {len(lines)} lines ({counts})")
    print(f"Wrote the anatomy figure to {OUT.relative_to(ROOT)}")


if __name__ == "__main__":
    main()
