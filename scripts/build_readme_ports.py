"""Draw the README's picture of a robot finding its hardware by hub port.

The picture shows the lines of docs/examples/MyRobot.java that make the claw and the lift, numbered
as they are in that file and drawn like the animation's code, which is how IntelliJ IDEA shows it.
Each port lookup is marked as selected text. The script finds the lines by what they say, so it
stops if MyRobot.java no longer has them.

Needs Pillow and JetBrains Mono, as build_readme_animation.py does, and borrows its drawing code.
Run it after changing MyRobot.java, then look at the picture.
"""

import argparse
import re
from pathlib import Path

from PIL import Image, ImageDraw

from build_readme_animation import (BACKGROUND, BASELINE, CODE_LEFT, LINE, LINE_NUMBER, NUMBER_RIGHT, SELECTION, TOP,
                                    Artist, Highlighter, find_fonts)

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "docs/examples/MyRobot.java"
OUT = ROOT / "docs/assets/readme/ports.png"

WIDTH = 596                                   # the README's <img> has the same width, as the animation's does
FIRST = re.compile(r"hardware\(\)\.\w+Hub\(\)")       # the picture starts at the first line that asks a hub
LAST = ".build();"                                    # and ends where the lift's control is built
LOOKUP = re.compile(r"\w+Hub\(\)\.\w+\(\d+\)")        # controlHub().servo(2)


def excerpt(lines: list[str]) -> tuple[int, list[str]]:
    """Returns the first drawn line's number in MyRobot.java and the drawn lines, without their shared indentation."""
    first = next((index for index, line in enumerate(lines) if FIRST.search(line)), None)
    last = next((index for index, line in enumerate(lines) if first is not None and index > first and line.strip() == LAST), None)
    if last is None:
        raise SystemExit(f"{SOURCE.name} no longer has a hub lookup followed by a line that says {LAST}")
    chosen = lines[first:last + 1]
    indent = min(len(line) - len(line.lstrip()) for line in chosen if line.strip())
    return first + 1, [line[indent:] for line in chosen]


def draw(artist: Artist, style: Highlighter, number: int, lines: list[str]) -> Image.Image:
    widest = max(len(line) for line in lines)
    if CODE_LEFT + widest * artist.char > WIDTH - 8:
        raise SystemExit(f"A line of {widest} characters doesn't fit. Raise WIDTH.")
    image = Image.new("RGB", (artist.px(WIDTH), artist.px(artist.height)), BACKGROUND)
    pen = ImageDraw.Draw(image)
    for row, line in enumerate(lines):
        top = TOP + row * LINE
        for lookup in LOOKUP.finditer(line):
            left, right = (CODE_LEFT + edge * artist.char for edge in lookup.span())
            artist.box(pen, left, top, right, top + LINE, SELECTION)
        artist.write(pen, NUMBER_RIGHT, top + BASELINE, str(number + row), artist.code, LINE_NUMBER, "rs")
        artist.code_line(pen, CODE_LEFT, top + BASELINE, style.spans(line), 1, BACKGROUND)
    return image


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("--mono", help="font file for the code (default: JetBrains Mono)")
    parser.add_argument("--italic", help="font file for italic code (default: the italic beside --mono)")
    parser.add_argument("--scale", type=float, default=2, help="picture pixels per README pixel (default 2)")
    args = parser.parse_args()

    source = SOURCE.read_text(encoding="utf-8").split("\n")
    number, lines = excerpt(source)
    artist = Artist(args.scale, *find_fonts(args.mono, args.italic), len(lines))
    OUT.parent.mkdir(parents=True, exist_ok=True)
    draw(artist, Highlighter(source), number, lines).save(OUT, optimize=True)
    marked = sum(len(LOOKUP.findall(line)) for line in lines)
    print(f"{OUT.relative_to(ROOT)}: {WIDTH} by {artist.height}, lines {number} to {number + len(lines) - 1} of {SOURCE.name}, "
          f"{marked} port lookups marked, {OUT.stat().st_size / 1024:.0f} KB")


if __name__ == "__main__":
    main()
