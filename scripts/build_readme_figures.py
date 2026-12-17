"""Draw the README's anatomy and field figures from docs/examples/MyRobot.java.

Run it after changing that file, then look at the four SVGs it writes to docs/assets/readme/.
It prints the line counts, which the README's alt text repeats. The field figure only knows
straight lineTo segments, and its labels are placed for the example's poses, so check for
overlaps after moving one. The hero banner is edited directly and isn't made here.
"""

import math
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "docs/examples/MyRobot.java"
OUT = ROOT / "docs/assets/readme"

SANS = 'system-ui, -apple-system, "Segoe UI", Roboto, "Helvetica Neue", "Noto Sans", Arial, sans-serif'
MONO = 'ui-monospace, SFMono-Regular, "SF Mono", Menlo, Consolas, "Liberation Mono", monospace'

# Each figure is written twice. The two files differ only in these colours.
PALETTES = {
    "light": dict(ink="#171f35", soft="#5c6370", accent="#d9a400", red="#d1242f", blue="#0969da", mirror="#b08800",
                  card=".035", edge=".14", plain=".26", keyword=".62", comment=".14",
                  wall=".85", tile=".11", floor=".025", robot=".12", wash=".26"),
    "dark": dict(ink="#fff9f3", soft="#9da3ae", accent="#f6e207", red="#ff7b72", blue="#6cb6ff", mirror="#f6e207",
                 card=".04", edge=".16", plain=".3", keyword=".72", comment=".16",
                 wall=".55", tile=".13", floor=".03", robot=".16", wash=".26"),
}


def n(value: float) -> str:
    text = f"{value:.1f}"
    if text.endswith(".0"):
        text = text[:-2]
    return "0" if text == "-0" else text


def write(name: str, scheme: str, svg: str) -> None:
    OUT.mkdir(parents=True, exist_ok=True)
    (OUT / f"{name}-{scheme}.svg").write_text(svg, encoding="utf-8")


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


# Field: the autonomous routine's poses as written for red, and as fromRed() maps them for blue.

SIZE = 596          # the README shows it at this width, the same as its code pictures
MARGIN = 28
INCH = (SIZE - 2 * MARGIN) / 144    # pixels per inch
ROBOT = 18 * INCH                   # an 18 inch robot, to scale

def wrap(heading: float) -> float:
    """Headings read from -180 up to, but not including, 180, as Pose gives them."""
    return (heading + 180) % 360 - 180


SYMMETRIES = {
    "ROTATIONAL": lambda x, y, h: (-x, -y, wrap(h + 180)),
    "MIRROR_X": lambda x, y, h: (-x, y, wrap(180 - h)),
    "MIRROR_Y": lambda x, y, h: (x, -y, wrap(-h)),
}

Pose = tuple[float, float, float]


def px(x: float) -> float:
    return MARGIN + (x + 72) * INCH


def py(y: float) -> float:
    return MARGIN + (72 - y) * INCH


def pose(arguments: str) -> Pose:
    x, y, heading = (float(value) for value in arguments.split(","))
    return x, y, heading


def routine(source: str) -> tuple[list[Pose], dict[int, str], str]:
    """Returns the red poses in order, the robot action that follows each one, and the symmetry's name."""
    start = re.search(r"startPose\(\) \{ return robot\.fromRed\(new Pose\(([^)]*)\)\)", source)
    body = re.search(r"Command routine\(\) \{(.*?)\n        \}", source, re.S)
    symmetry = re.search(r"FieldSymmetry\.(\w+);", source)
    if not (start and body and symmetry):
        raise RuntimeError(f"Couldn't find the start pose, routine or field symmetry in {SOURCE.name}")
    if re.search(r"curveTo|curveThrough|turnTo", body.group(1)):
        raise RuntimeError("The field figure only draws lineTo segments")
    poses, actions = [pose(start.group(1))], {}
    for step in re.finditer(r"lineTo\(new Pose\(([^)]*)\)\)|robot\.(\w+)\(", body.group(1)):
        if step.group(1):
            poses.append(pose(step.group(1)))
        elif len(poses) > 1:
            actions.setdefault(len(poses) - 1, f"{step.group(2)}()")
    return poses, actions, symmetry.group(1)


def side(scheme_class: str, poses: list[Pose], actions: dict[int, str], thin: bool = False) -> str:
    """Draws one alliance's path, robots and labels. A thin side has a smaller dot and arrowhead to suit its thinner lines."""
    half = ROBOT / 2
    dot, tip, back, wing = (3, 6, 4, 5.5) if thin else (4, 7, 5, 7)
    points = "L".join(f"{n(px(x))} {n(py(y))}" for x, y, _ in poses)
    parts = [f'<path class="{scheme_class} line" d="M{points}"/>']
    for i, (x, y, heading) in enumerate(poses):
        ends = i in (0, len(poses) - 1)     # the robot is drawn solid where the routine starts and stops
        parts.append(f'<circle class="{scheme_class} dot" cx="{n(px(x))}" cy="{n(py(y))}" r="{dot}"/>')
        parts.append(
            f'<g class="{scheme_class}{"" if ends else " ghost"}" transform="translate({n(px(x))} {n(py(y))}) rotate({n(-heading)})">'
            f'<rect x="{n(-half)}" y="{n(-half)}" width="{n(ROBOT)}" height="{n(ROBOT)}" rx="6"/>'
            # An arrow from the centre shows which way the robot faces. Its head pokes out of the front edge.
            f'<path class="nose" d="M0 0H{n(half - 4)}"/>'
            f'<path class="head" d="M{n(half + tip)} 0L{n(half - back)} {n(-wing)}L{n(half - back)} {n(wing)}Z"/></g>')
        text = f"({n(x)}, {n(y)}, {n(heading)}°)".replace("-", "−")
        if i == 0:      # the start pose sits by the wall, so its label goes above or below the robot
            lx, ly = px(x) - half, py(y) + (-half - 26 if y >= 0 else half + 36)
        else:           # the others go to the right, clear of the turned robot
            turn = math.radians(heading)
            lx, ly = px(x) + half * (abs(math.cos(turn)) + abs(math.sin(turn))) + 14, py(y) + 4
        parts.append(f'<text class="{scheme_class}" x="{n(lx)}" y="{n(ly)}">{text}</text>')
        if i in actions:
            parts.append(f'<text class="soft" x="{n(lx)}" y="{n(ly + 19)}">{actions[i]}</text>')
    return "\n  ".join(parts)


def field(scheme: str, source: str) -> str:
    p = PALETTES[scheme]
    red, actions, symmetry = routine(source)
    blue = [SYMMETRIES[symmetry](*each) for each in red]
    edge, far = n(px(-72)), n(px(72))
    tiles = "".join(f"M{n(px(v))} {edge}V{far}M{edge} {n(py(v))}H{far}" for v in (-48, -24, 0, 24, 48))
    # The half that the mapped routine starts in is drawn as a reflection, to show which side HWW
    # worked out: a blue wash that is strongest at the mirror line, with the mapped path, robots and
    # labels fading as they get further from it. The symmetry's name sits in that half, by the line.
    whole, half = n(144 * INCH), n(72 * INCH)
    name_y = py(0) - 9
    if symmetry == "MIRROR_Y":
        below = blue[0][1] < 0
        mirror = f'<path class="mirror" d="M{edge} {n(py(0))}H{far}"/>'
        area = f'x="{edge}" y="{n(py(0) if below else py(72))}" width="{whole}" height="{half}"'
        away = f'x1="0" y1="{n(py(0))}" x2="0" y2="{n(py(-72) if below else py(72))}"'
        name_y = py(0) + 19 if below else name_y
    elif symmetry == "MIRROR_X":
        right = blue[0][0] > 0
        mirror = f'<path class="mirror" d="M{n(px(0))} {edge}V{far}"/>'
        area = f'x="{n(px(0) if right else px(-72))}" y="{edge}" width="{half}" height="{whole}"'
        away = f'x1="{n(px(0))}" y1="0" x2="{n(px(72) if right else px(-72))}" y2="0"'
    else:       # a rotation has no line with a side each, so nothing is washed or faded
        mirror = f'<circle class="mirror" cx="{n(px(0))}" cy="{n(py(0))}" r="7"/>'
        area = away = ""
    mapped = side("blue", blue, actions, thin=bool(area))
    wash = ""
    if area:
        wash = f"""<linearGradient id="wash" gradientUnits="userSpaceOnUse" {away}><stop offset="0" stop-color="{p["blue"]}" stop-opacity="{p["wash"]}"/><stop offset="1" stop-color="{p["blue"]}" stop-opacity=".02"/></linearGradient>
  <linearGradient id="fade" gradientUnits="userSpaceOnUse" {away}><stop offset="0" stop-color="#fff" stop-opacity=".6"/><stop offset="1" stop-color="#fff" stop-opacity=".28"/></linearGradient>
  <mask id="reflection" maskUnits="userSpaceOnUse" x="0" y="0" width="{SIZE}" height="{SIZE}"><rect width="{SIZE}" height="{SIZE}" fill="url(#fade)"/></mask>
  <rect clip-path="url(#floor)" fill="url(#wash)" {area}/>"""
        mapped = f'<g class="mapped" mask="url(#reflection)">\n  {mapped}\n  </g>'

    def listed(poses: list[Pose]) -> str:
        return ", ".join(f"({n(x)}, {n(y)}, {n(h)})" for x, y, h in poses)

    return f"""<svg xmlns="http://www.w3.org/2000/svg" width="{SIZE}" height="{SIZE}" viewBox="0 0 {SIZE} {SIZE}" role="img" aria-labelledby="t d">
  <title id="t">One autonomous routine on both alliances</title>
  <desc id="d">A top view of the field. The red path runs through the poses written in {SOURCE.name}: {listed(red)}. The blue path is the same routine mapped by FieldSymmetry.{symmetry}: {listed(blue)}.{" It is drawn as a reflection: its half is washed blue, and it fades away from the mirror line." if area else ""}</desc>
  <!-- Made by scripts/build_readme_figures.py from docs/examples/{SOURCE.name}. Don't edit by hand. -->
  <style>
    text {{ font-family: {MONO}; font-size: 14px; fill: {p["ink"]}; }}
    .soft {{ fill: {p["soft"]}; }}
    .floor {{ fill: {p["ink"]}; fill-opacity: {p["floor"]}; stroke: {p["ink"]}; stroke-opacity: {p["wall"]}; stroke-width: 2; }}
    .tiles {{ fill: none; stroke: {p["ink"]}; stroke-opacity: {p["tile"]}; }}
    .mirror {{ fill: none; stroke: {p["mirror"]}; stroke-width: 2; stroke-dasharray: 7 6; }}
    .mirror-text {{ fill: {p["mirror"]}; font-weight: 600; }}
    .line {{ fill: none; stroke-width: 3; stroke-linecap: round; stroke-linejoin: round; }}
    .red {{ stroke: {p["red"]}; }}
    .blue {{ stroke: {p["blue"]}; }}
    .dot {{ stroke: none; }}
    circle.red, text.red {{ fill: {p["red"]}; stroke: none; }}
    circle.blue, text.blue {{ fill: {p["blue"]}; stroke: none; }}
    g.red rect {{ fill: {p["red"]}; fill-opacity: {p["robot"]}; stroke-width: 2; }}
    g.blue rect {{ fill: {p["blue"]}; fill-opacity: {p["robot"]}; stroke-width: 2; }}
    g.ghost rect {{ fill-opacity: 0; stroke-dasharray: 4 4; stroke-width: 1.5; }}
    .nose {{ fill: none; stroke-width: 2.5; stroke-linecap: round; }}
    .head {{ stroke-width: 1.5; stroke-linejoin: round; }}
    g.red .head {{ fill: {p["red"]}; }}
    g.blue .head {{ fill: {p["blue"]}; }}
    .mapped .line {{ stroke-width: 1.75; }}
    .mapped g rect {{ stroke-width: 1.25; }}
    .mapped g.ghost rect {{ stroke-width: 1; }}
    .mapped .nose {{ stroke-width: 1.5; }}
    .mapped .head {{ stroke-width: 1; }}
  </style>

  <!-- The field: 144 x 144 inches with the origin in the centre and 24 inch tiles. One inch is {n(INCH)} px. -->
  <clipPath id="floor"><rect x="{edge}" y="{edge}" width="{whole}" height="{whole}" rx="4"/></clipPath>
  <rect class="floor" x="{edge}" y="{edge}" width="{whole}" height="{whole}" rx="4"/>
  {wash}
  <path class="tiles" d="{tiles}"/>
  {mirror}
  <text class="mirror-text" x="{n(px(64))}" y="{n(name_y)}" text-anchor="end">{symmetry}</text>

  <!-- Red: the poses as {SOURCE.name} writes them. -->
  {side("red", red, actions)}

  <!-- Blue: the same poses through FieldSymmetry.{symmetry}. -->
  {mapped}
</svg>
"""


def main() -> None:
    source = SOURCE.read_text(encoding="utf-8")
    lines = source.splitlines()
    for scheme in PALETTES:
        write("anatomy", scheme, anatomy(scheme, lines))
        write("field", scheme, field(scheme, source))
    counts = ", ".join(f"{title} {last - first}" for title, first, last in groups(lines))
    print(f"{SOURCE.name}: {len(lines)} lines ({counts})")
    print(f"Wrote the anatomy and field figures to {OUT.relative_to(ROOT)}")


if __name__ == "__main__":
    main()
