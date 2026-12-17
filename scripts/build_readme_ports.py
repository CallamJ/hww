"""Draw the README's picture of a robot finding its hardware by hub port.

The picture shows the lines of docs/examples/MyRobot.java that make the claw and the lift, numbered
as they are in that file and drawn like the animation's code. Each port lookup is marked. The
script finds the lines by what they say, so it stops if MyRobot.java no longer has them.

Needs Pillow, as build_readme_animation.py does, and borrows its drawing code. Run it after
changing MyRobot.java, then look at the picture.
"""

import argparse
import re
from pathlib import Path

from PIL import Image, ImageDraw

from build_readme_animation import BASELINE, CODE_LEFT, FAINT, LINE, NAVY, NUMBER_RIGHT, TOP, Artist, find_font, mix, rgb

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "docs/examples/MyRobot.java"
OUT = ROOT / "docs/assets/readme/ports.png"

WIDTH = 596                                   # the README's <img> has the same width, as the animation's does
FIRST = re.compile(r"hardware\(\)\.\w+Hub\(\)")       # the picture starts at the first line that asks a hub
LAST = ".build();"                                    # and ends where the lift's control is built
LOOKUP = re.compile(r"\w+Hub\(\)\.\w+\(\d+\)")        # controlHub().servo(2)
MARK = mix(NAVY, rgb("#f6e207"), 0.2)


def excerpt() -> tuple[int, list[str]]:
    """Returns the first line's number in MyRobot.java and the lines, without their shared indentation."""
    lines = SOURCE.read_text(encoding="utf-8").split("\n")
    first = next((index for index, line in enumerate(lines) if FIRST.search(line)), None)
    last = next((index for index, line in enumerate(lines) if first is not None and index > first and line.strip() == LAST), None)
    if last is None:
        raise SystemExit(f"{SOURCE.name} no longer has a hub lookup followed by a line that says {LAST}")
    chosen = lines[first:last + 1]
    indent = min(len(line) - len(line.lstrip()) for line in chosen if line.strip())
    return first + 1, [line[indent:] for line in chosen]


def draw(artist: Artist, number: int, lines: list[str]) -> Image.Image:
    widest = max(len(line) for line in lines)
    if CODE_LEFT + widest * artist.char > WIDTH - 8:
        raise SystemExit(f"A line of {widest} characters doesn't fit. Raise WIDTH.")
    image = Image.new("RGB", (artist.px(WIDTH), artist.px(artist.height)), NAVY)
    pen = ImageDraw.Draw(image)
    for row, line in enumerate(lines):
        top = TOP + row * LINE
        for lookup in LOOKUP.finditer(line):
            left, right = (CODE_LEFT + edge * artist.char for edge in lookup.span())
            artist.box(pen, left - 2, top + 1, right + 2, top + LINE - 1, MARK, radius=3)
        artist.write(pen, NUMBER_RIGHT, top + BASELINE, str(number + row), artist.code, FAINT, "rs")
        artist.code_line(pen, CODE_LEFT, top + BASELINE, line, 1, NAVY)
    return image


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("--mono", help="font file for the code")
    parser.add_argument("--scale", type=float, default=2, help="picture pixels per README pixel (default 2)")
    args = parser.parse_args()

    number, lines = excerpt()
    mono = args.mono or find_font("Hack-Regular.ttf", "DejaVuSansMono.ttf", "LiberationMono-Regular.ttf", "Menlo.ttc", "consola.ttf")
    artist = Artist(args.scale, mono, len(lines))
    OUT.parent.mkdir(parents=True, exist_ok=True)
    draw(artist, number, lines).save(OUT, optimize=True)
    marked = sum(len(LOOKUP.findall(line)) for line in lines)
    print(f"{OUT.relative_to(ROOT)}: {WIDTH} by {artist.height}, lines {number} to {number + len(lines) - 1} of {SOURCE.name}, "
          f"{marked} port lookups marked, {OUT.stat().st_size / 1024:.0f} KB")


if __name__ == "__main__":
    main()
