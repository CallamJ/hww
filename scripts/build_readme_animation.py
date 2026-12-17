"""Draw the README's animation: an FTC SDK teleop rewritten with HWW, one step at a time.

Each folder in docs/examples/score/ holds Score.java as it stands after one step, and every one of
them is a complete opmode that compiles and behaves like the first. The script works out which
lines left, arrived or moved between one file and the next, and animates that. The package line
and the imports aren't drawn.

Needs Pillow (pip install pillow). The committed GIF was drawn with Hack; pass --mono for another
font. Compile every Score.java after changing one, run this, then watch the GIF.
"""

import argparse
import difflib
import re
from dataclasses import dataclass
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[1]
FILES = ROOT / "docs/examples/score"
OUT = ROOT / "docs/assets/readme/score.gif"

START = "0-ftc-sdk"
STEPS = ["1-teleopcore", "2-hub-position-control", "3-sequence", "4-hww"]

# Sizes are in the README's pixels; the GIF is drawn at --scale times that so it stays sharp.
WIDTH = 596                  # the README's <img> has the same width
CODE_SIZE, LINE, BASELINE = 12, 16.5, 12
TOP, BOTTOM = 18, 16         # space above the first line of code and below the last
NUMBER_RIGHT, SIGN, CODE_LEFT = 30, 39, 54
RIGHT = 8                    # space right of the tint behind a changing line

# Seconds.
INTRO, MARK, SWAP, SETTLE, OUTRO = 3.0, 1.3, 0.5, 1.8, 5.0
FRAME = 0.05


def rgb(colour: str) -> tuple[int, ...]:
    return tuple(int(colour[i:i + 2], 16) for i in (1, 3, 5))


NAVY = rgb("#171f35")
TEXT, PUNCTUATION, DIM, FAINT, RULER = rgb("#ece9e0"), rgb("#b9bfd4"), rgb("#8792b3"), rgb("#56618a"), rgb("#293353")
KEYWORD, LITERAL, ANNOTATION = rgb("#9fb5ff"), rgb("#f2dc4a"), rgb("#e3b94f")
GREEN, RED = rgb("#56d364"), rgb("#ff6b6b")
GREEN_TINT, RED_TINT = rgb("#1f4a3c"), rgb("#472838")

KEYWORDS = set("private protected public final enum switch case break if new void static return class extends "
               "double int".split())
TOKEN = re.compile(r'(?P<comment>//.*)|(?P<literal>"[^"]*"|\b\d[\d.]*\b)|(?P<annotation>@\w+)|(?P<word>\w+)|(?P<other>\s+|.)')
COLOURS = {"comment": DIM, "literal": LITERAL, "annotation": ANNOTATION, "word": TEXT, "other": PUNCTUATION}


def mix(a: tuple, b: tuple, amount: float) -> tuple[int, ...]:
    """amount 0 gives a, 1 gives b."""
    return tuple(round(x + (y - x) * amount) for x, y in zip(a, b))


def ease(t: float) -> float:
    t = min(max(t, 0.0), 1.0)
    return 4 * t ** 3 if t < 0.5 else 1 - (-2 * t + 2) ** 3 / 2


def whole(folder: str) -> str:
    return (FILES / folder / "Score.java").read_text(encoding="utf-8")


def drawn(folder: str) -> list[str]:
    """The opmode from its annotation on, without the package line and the imports."""
    lines = whole(folder).rstrip("\n").split("\n")
    return lines[next(index for index, line in enumerate(lines) if line.startswith("@")):]


@dataclass
class Line:
    """One line of code on its way from one step's file to the next."""
    text: str
    row: float
    col: float
    to_row: float
    to_col: float
    kind: str = "stay"      # stay, out or in

    @classmethod
    def at(cls, source: str, row: int, to_source: str = None, to_row: int = None, **more) -> "Line":
        """source and to_source are whole lines, with their indentation."""
        to_source, to_row = to_source or source, row if to_row is None else to_row
        indent = len(source) - len(source.lstrip())
        to_indent = len(to_source) - len(to_source.lstrip())
        return cls(source.strip(), row, indent, to_row, to_indent, **more)


def transition(before: list[str], after: list[str]) -> list[Line]:
    """Pairs up the lines of two files and returns every line with where it starts and ends."""
    moving = []
    matcher = difflib.SequenceMatcher(None, [l.strip() for l in before], [l.strip() for l in after], autojunk=False)
    for tag, i1, i2, j1, j2 in matcher.get_opcodes():
        old, new = range(i1, i2), range(j1, j2)
        if tag == "equal":
            moving += [Line.at(before[i], i, after[j], j) for i, j in zip(old, new)]
        else:
            moving += [Line.at(before[i], i, kind="out") for i in old]
            moving += [Line.at(after[j], j, kind="in") for j in new]
    return moving


class Artist:
    def __init__(self, scale: float, mono: str, rows: int):
        """rows is how many lines the first file has, which sets the height."""
        self.scale = scale
        self.rows = rows
        self.height = round(TOP + rows * LINE + BOTTOM)
        self.code = ImageFont.truetype(mono, round(CODE_SIZE * scale))
        self.char = self.code.getlength("M") / scale

    def px(self, value: float) -> int:
        return round(value * self.scale)

    def box(self, draw, x1, y1, x2, y2, fill, radius=0.0):
        draw.rounded_rectangle([self.px(x1), self.px(y1), self.px(x2) - 1, self.px(y2) - 1], self.px(radius), fill=fill)

    def write(self, draw, x, y, text, font, fill, anchor="ls"):
        draw.text((self.px(x), self.px(y)), text, font=font, fill=fill, anchor=anchor)

    def code_line(self, draw, x, baseline, text, strength, background):
        """Draws one line with its syntax colours. strength 0 is invisible, 1 is full."""
        for match in TOKEN.finditer(text):
            kind, word = match.lastgroup, match.group()
            if word.strip():
                colour = KEYWORD if word in KEYWORDS else COLOURS[kind]
                self.write(draw, x + match.start() * self.char, baseline, word, self.code, mix(background, colour, strength))

    def frame(self, moving: list[Line], progress: float = 0) -> Image.Image:
        """progress runs 0 to 1 through a swap."""
        image = Image.new("RGB", (self.px(WIDTH), self.px(self.height)), NAVY)
        draw = ImageDraw.Draw(image)
        leave = 1 - ease(progress / 0.4)             # lines going out fade first,
        slide = ease((progress - 0.3) / 0.4)         # the rest close the gap,
        arrive = ease((progress - 0.6) / 0.4)        # and the new lines fade in.

        # Tints go down before any text, so that a line sliding past a tinted row stays whole.
        placed = []
        for line in moving:
            y = TOP + (line.row + (line.to_row - line.row) * slide) * LINE
            x = CODE_LEFT + (line.col + (line.to_col - line.col) * slide) * self.char
            background, strength = NAVY, 1.0
            if line.kind != "stay":
                strength, tint, sign, colour = (leave, RED_TINT, "−", RED) if line.kind == "out" else (arrive, GREEN_TINT, "+", GREEN)
                if strength <= 0:
                    continue
                background = mix(NAVY, tint, strength)
                self.box(draw, NUMBER_RIGHT + 6, y, WIDTH - RIGHT, y + LINE, background)
                self.write(draw, SIGN, y + BASELINE, sign, self.code, mix(background, colour, strength))
            placed.append((line, x, y, strength, background))
        for line, x, y, strength, background in placed:
            self.code_line(draw, x, y + BASELINE, line.text, strength, background)

        before = sum(line.kind != "in" for line in moving)
        after = sum(line.kind != "out" for line in moving)
        count = before + (after - before) * slide
        for number in range(1, self.rows + 1):
            # Numbers past the last line stay as a faint ruler, so the space saved stays visible.
            strength = min(max(count - number + 1, 0.0), 1.0)
            y = TOP + (number - 1) * LINE + BASELINE
            self.write(draw, NUMBER_RIGHT, y, str(number), self.code, mix(RULER, FAINT, strength), "rs")

        return image


def build(artist: Artist) -> tuple[list[Image.Image], list[int]]:
    """Returns the frames and how long each one stays up, in milliseconds."""
    frames, durations = [], []

    def show(image: Image.Image, seconds: float):
        frames.append(image)
        durations.append(round(seconds * 1000))

    states = [drawn(folder) for folder in [START] + STEPS]
    widest = max(len(line) for state in states for line in state)
    if CODE_LEFT + widest * artist.char > WIDTH - RIGHT:
        raise SystemExit(f"A line of {widest} characters doesn't fit. Shorten it or raise WIDTH.")
    show(artist.frame([Line.at(text, row) for row, text in enumerate(states[0])]), INTRO)

    for before, after in zip(states, states[1:]):
        moving = transition(before, after)
        show(artist.frame(moving, 0), MARK)          # what is about to go, in red
        between = round(SWAP / FRAME)
        for step in range(1, between):
            show(artist.frame(moving, step / between), FRAME)
        show(artist.frame(moving, 1), SETTLE)        # what replaced it, in green

    show(artist.frame([Line.at(text, row) for row, text in enumerate(states[-1])]), OUTRO)
    return frames, durations


def save(frames: list[Image.Image], durations: list[int], path: Path) -> None:
    """A GIF holds 256 colours. Sharing one palette lets each frame store only the part that changed."""
    colours = {}
    for frame in frames:
        for count, colour in frame.getcolors(maxcolors=1 << 24):
            colours[colour] = colours.get(colour, 0) + count
    # Weigh a colour by the square root of its area, so text edges aren't crowded out by the background.
    sample = [colour for colour, count in colours.items() for _ in range(max(1, round(count ** 0.5 / 8)))]
    strip = Image.new("RGB", (len(sample), 1))
    strip.putdata(sample)
    # The + and − signs cover too little to win a place that way, and came out olive and brown.
    # So they are given their own places: each sign's colour and its blends into the tint behind it.
    signs = [mix(tint, colour, part / 4) for tint, colour in ((GREEN_TINT, GREEN), (RED_TINT, RED)) for part in (1, 2, 3, 4)]
    found = strip.quantize(255 - len(signs), method=Image.Quantize.MEDIANCUT, dither=Image.Dither.NONE)
    palette = Image.new("P", (1, 1))
    palette.putpalette(found.getpalette()[:3 * (255 - len(signs))] + [part for colour in signs for part in colour])
    indexed = [frame.quantize(palette=palette, dither=Image.Dither.NONE) for frame in frames]
    path.parent.mkdir(parents=True, exist_ok=True)
    indexed[0].save(path, save_all=True, append_images=indexed[1:], duration=durations, loop=0, disposal=1)


def find_font(*names: str) -> str:
    folders = ["/usr/share/fonts", "/usr/local/share/fonts", "~/.local/share/fonts", "~/.fonts",
               "/Library/Fonts", "/System/Library/Fonts", "~/Library/Fonts", "C:/Windows/Fonts"]
    for name in names:
        for folder in map(Path, folders):
            found = sorted(folder.expanduser().rglob(name)) if folder.expanduser().is_dir() else []
            if found:
                return str(found[0])
    raise SystemExit(f"None of these fonts are installed: {', '.join(names)}. Pass a font file instead.")


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("--mono", help="font file for the code")
    parser.add_argument("--scale", type=float, default=2, help="GIF pixels per README pixel (default 2)")
    args = parser.parse_args()

    mono = args.mono or find_font("Hack-Regular.ttf", "DejaVuSansMono.ttf", "LiberationMono-Regular.ttf", "Menlo.ttc", "consola.ttf")
    artist = Artist(args.scale, mono, len(drawn(START)))
    frames, durations = build(artist)
    save(frames, durations, OUT)
    counts = " → ".join(str(len(drawn(folder))) for folder in [START] + STEPS)
    print(f"{OUT.relative_to(ROOT)}: {WIDTH} by {artist.height}, {len(frames)} frames, {sum(durations) / 1000:.1f} s, "
          f"{OUT.stat().st_size / 1024:.0f} KB. Lines: {counts}")


if __name__ == "__main__":
    main()
