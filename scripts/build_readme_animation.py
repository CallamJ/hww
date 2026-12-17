"""Draw the README's animation: an FTC SDK teleop rewritten with HWW, one step at a time.

Each folder in docs/examples/score/ holds Score.java as it stands after one step, and every one of
them is a complete opmode that compiles and behaves like the first. The script works out which
lines left, arrived or moved between one file and the next, and animates that. The package line
and the imports aren't drawn.

The code is drawn the way IntelliJ IDEA shows it: its Islands Dark colours and its font, JetBrains
Mono. See Highlighter for what that covers.

Needs Pillow (pip install pillow) and JetBrains Mono, which the script finds inside a JetBrains IDE
or Android Studio if it isn't installed as a font; --mono and --italic take other font files.
Compile every Score.java after changing one, run this, then watch the GIF.
"""

import argparse
import difflib
import re
from collections import Counter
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


def mix(a: tuple, b: tuple, amount: float) -> tuple[int, ...]:
    """amount 0 gives a, 1 gives b."""
    return tuple(round(x + (y - x) * amount) for x, y in zip(a, b))


# IntelliJ IDEA's Islands Dark editor scheme. The values were read from IntelliJ IDEA 2026.3:
# themes/islands/IslandSchemeDark.xml and its parent Darcula in DefaultColorSchemesManager.xml,
# both inside lib/intellij.platform.resources.jar.
BACKGROUND, TEXT = rgb("#191a1c"), rgb("#bcbec4")
KEYWORD, STRING, NUMBER = rgb("#cf8e6d"), rgb("#6aab73"), rgb("#2aacb8")
COMMENT, ANNOTATION = rgb("#7a7e85"), rgb("#b3ae60")
DECLARATION = rgb("#56a8f5")                # the name of a method where it is declared
FIELD, UNUSED = rgb("#c77dbb"), rgb("#6f737a")
LINE_NUMBER = rgb("#4b5059")
RULER = mix(BACKGROUND, LINE_NUMBER, 0.45)  # the numbers of lines that are gone
SELECTION = rgb("#214283")
ADDED_TINT, ADDED = rgb("#294436"), rgb("#549159")      # its diff viewer's inserted lines, its gutter's mark for one
# IntelliJ's diff viewer shows deleted lines in grey. Red is clearer here, so this is its conflict colour.
REMOVED_TINT, REMOVED = rgb("#45302b"), rgb("#db5c5c")

KEYWORDS = set("abstract boolean break byte case catch char class continue default do double else enum extends false "
               "final finally float for if implements import instanceof int interface long new null package private "
               "protected public return short static super switch this throw throws true try void volatile while".split())
# Fields that an opmode or a robot class gets from HWW or the SDK, which no file here declares.
INHERITED_FIELDS = {"gamepad1", "gamepad2", "hardware", "hardwareMap", "telemetry", "display", "robot"}
# The factories of dev.cjomaa.hww.commands.Commands, which the examples import statically.
STATIC_IMPORTS = set("instant run waitSeconds waitUntil sequence parallel race deadline repeat forever either select defer".split())

TOKEN = re.compile(r'(?P<comment>//.*)|(?P<string>"[^"]*")|(?P<annotation>@\w+)|(?P<number>\b\d[\d.]*\b)|(?P<word>\w+)|(?P<other>\s+|.)')
FIELD_LINE = re.compile(r"^ {4}(?:private|protected|public)\s+(?:static\s+)?(?:final\s+)?[\w<>\[\].]+\s+(\w+)\s*(?:=.*)?;")
METHOD_LINE = re.compile(r"^\s*(?:@\w+\s+)*(?:private|protected|public)\s+(?:(?:static|final|abstract)\s+)*(?:[\w<>\[\].]+\s+)?(\w+)\s*\(")
CONSTANT = re.compile(r"[A-Z][A-Z0-9_]+")
ON_A_CLASS = re.compile(r"\b[A-Z]\w*\.$")


@dataclass(frozen=True)
class Span:
    """A run of characters in one colour. start counts characters from the start of the text it came from."""
    start: int
    text: str
    colour: tuple
    italic: bool = False


class Highlighter:
    """Colours Java the way IntelliJ does, as far as names alone can tell.

    IntelliJ resolves every name. This knows only the fields that the file declares in its outer class
    (and the ones in INHERITED_FIELDS), that an ALL_CAPS name is a constant, that a call on a class name or
    of a name in STATIC_IMPORTS is static, and that a field named once is unused. That is enough for the
    README's examples. Look at the picture after changing one of them.
    """

    def __init__(self, lines: list[str]):
        """lines is the whole file, with its indentation."""
        declared = {found.group(1) for found in map(FIELD_LINE.match, lines) if found}
        named = Counter(token.group() for line in lines for token in TOKEN.finditer(line) if token.lastgroup == "word")
        self.fields = declared | INHERITED_FIELDS
        self.unused = {name for name in declared if named[name] == 1}

    def spans(self, text: str) -> list[Span]:
        """text is one line, or a part of one that starts where a line does."""
        method = METHOD_LINE.match(text)
        spans = []
        for token in TOKEN.finditer(text):
            kind, word = token.lastgroup, token.group()
            if not word.strip():
                continue
            before, after = text[:token.start()].rstrip(), text[token.end():].lstrip()
            colour, italic = TEXT, False
            if kind == "comment":
                colour = COMMENT
            elif kind == "string":
                colour = STRING
            elif kind == "number":
                colour = NUMBER
            elif kind == "annotation":
                colour = ANNOTATION
            elif kind == "word" and word in KEYWORDS:
                colour = KEYWORD
            elif kind == "word" and method and token.start() == method.start(1):
                colour = DECLARATION
            elif kind == "word" and after.startswith("("):
                italic = bool(ON_A_CLASS.search(before)) or (word in STATIC_IMPORTS and not before.endswith("."))
            elif kind == "word" and CONSTANT.fullmatch(word) and not after.startswith("."):
                colour, italic = FIELD, True        # a static final field or an enum constant
            elif kind == "word" and word in self.fields:
                colour = UNUSED if word in self.unused else FIELD
            spans.append(Span(token.start(), word, colour, italic))
        return spans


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
    spans: list[Span]       # its colours in the file it comes from
    to_spans: list[Span]    # and in the file it ends up in, where a field may have become unused
    row: float
    col: float
    to_row: float
    to_col: float
    kind: str = "stay"      # stay, out or in

    @classmethod
    def at(cls, style: Highlighter, source: str, row: int, to_style: Highlighter = None, to_source: str = None,
           to_row: int = None, kind: str = "stay") -> "Line":
        """source and to_source are whole lines, with their indentation."""
        to_source, to_row = to_source or source, row if to_row is None else to_row
        indent = len(source) - len(source.lstrip())
        to_indent = len(to_source) - len(to_source.lstrip())
        text = source.strip()
        return cls(style.spans(text), (to_style or style).spans(text), row, indent, to_row, to_indent, kind)


def still(lines: list[str]) -> list[Line]:
    """One file with nothing moving."""
    style = Highlighter(lines)
    return [Line.at(style, text, row) for row, text in enumerate(lines)]


def transition(before: list[str], after: list[str]) -> list[Line]:
    """Pairs up the lines of two files and returns every line with where it starts and ends."""
    moving, old_style, new_style = [], Highlighter(before), Highlighter(after)
    matcher = difflib.SequenceMatcher(None, [l.strip() for l in before], [l.strip() for l in after], autojunk=False)
    for tag, i1, i2, j1, j2 in matcher.get_opcodes():
        old, new = range(i1, i2), range(j1, j2)
        if tag == "equal":
            moving += [Line.at(old_style, before[i], i, new_style, after[j], j) for i, j in zip(old, new)]
        else:
            moving += [Line.at(old_style, before[i], i, kind="out") for i in old]
            moving += [Line.at(new_style, after[j], j, kind="in") for j in new]
    return moving


class Artist:
    def __init__(self, scale: float, mono: str, italic: str, rows: int):
        """rows is how many lines the first file has, which sets the height."""
        self.scale = scale
        self.rows = rows
        self.height = round(TOP + rows * LINE + BOTTOM)
        # The basic layout leaves out the font's ligatures, which IntelliJ also has turned off.
        self.code = ImageFont.truetype(mono, round(CODE_SIZE * scale), layout_engine=ImageFont.Layout.BASIC)
        self.italic = ImageFont.truetype(italic, round(CODE_SIZE * scale), layout_engine=ImageFont.Layout.BASIC)
        self.char = self.code.getlength("M") / scale

    def px(self, value: float) -> int:
        return round(value * self.scale)

    def box(self, draw, x1, y1, x2, y2, fill, radius=0.0):
        draw.rounded_rectangle([self.px(x1), self.px(y1), self.px(x2) - 1, self.px(y2) - 1], self.px(radius), fill=fill)

    def write(self, draw, x, y, text, font, fill, anchor="ls"):
        draw.text((self.px(x), self.px(y)), text, font=font, fill=fill, anchor=anchor)

    def code_line(self, draw, x, baseline, spans, strength, background):
        """Draws one line with its syntax colours. strength 0 is invisible, 1 is full."""
        for span in spans:
            font = self.italic if span.italic else self.code
            self.write(draw, x + span.start * self.char, baseline, span.text, font, mix(background, span.colour, strength))

    def frame(self, moving: list[Line], progress: float = 0) -> Image.Image:
        """progress runs 0 to 1 through a swap."""
        image = Image.new("RGB", (self.px(WIDTH), self.px(self.height)), BACKGROUND)
        draw = ImageDraw.Draw(image)
        leave = 1 - ease(progress / 0.4)             # lines going out fade first,
        slide = ease((progress - 0.3) / 0.4)         # the rest close the gap,
        arrive = ease((progress - 0.6) / 0.4)        # and the new lines fade in.

        # Tints go down before any text, so that a line sliding past a tinted row stays whole.
        placed = []
        for line in moving:
            y = TOP + (line.row + (line.to_row - line.row) * slide) * LINE
            x = CODE_LEFT + (line.col + (line.to_col - line.col) * slide) * self.char
            background, strength = BACKGROUND, 1.0
            if line.kind != "stay":
                strength, tint, sign, colour = (leave, REMOVED_TINT, "−", REMOVED) if line.kind == "out" else (arrive, ADDED_TINT, "+", ADDED)
                if strength <= 0:
                    continue
                background = mix(BACKGROUND, tint, strength)
                self.box(draw, NUMBER_RIGHT + 6, y, WIDTH - RIGHT, y + LINE, background)
                self.write(draw, SIGN, y + BASELINE, sign, self.code, mix(background, colour, strength))
            placed.append((line, x, y, strength, background))
        for line, x, y, strength, background in placed:
            self.code_line(draw, x, y + BASELINE, line.spans if progress < 0.5 else line.to_spans, strength, background)

        before = sum(line.kind != "in" for line in moving)
        after = sum(line.kind != "out" for line in moving)
        count = before + (after - before) * slide
        for number in range(1, self.rows + 1):
            # Numbers past the last line stay as a faint ruler, so the space saved stays visible.
            strength = min(max(count - number + 1, 0.0), 1.0)
            y = TOP + (number - 1) * LINE + BASELINE
            self.write(draw, NUMBER_RIGHT, y, str(number), self.code, mix(RULER, LINE_NUMBER, strength), "rs")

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
    show(artist.frame(still(states[0])), INTRO)

    for before, after in zip(states, states[1:]):
        moving = transition(before, after)
        show(artist.frame(moving, 0), MARK)          # what is about to go, in red
        between = round(SWAP / FRAME)
        for step in range(1, between):
            show(artist.frame(moving, step / between), FRAME)
        show(artist.frame(moving, 1), SETTLE)        # what replaced it, in green

    show(artist.frame(still(states[-1])), OUTRO)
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
    # That alone shifts the colours that cover little, and the + and − signs came out olive and brown.
    # So the scheme's colours get places of their own, and so does each sign with its blends into its tint.
    kept = [mix(tint, colour, part / 4) for tint, colour in ((ADDED_TINT, ADDED), (REMOVED_TINT, REMOVED)) for part in (1, 2, 3, 4)]
    kept += [BACKGROUND, TEXT, KEYWORD, STRING, NUMBER, ANNOTATION, DECLARATION, FIELD, UNUSED, LINE_NUMBER, RULER, ADDED_TINT, REMOVED_TINT]
    found = strip.quantize(255 - len(kept), method=Image.Quantize.MEDIANCUT, dither=Image.Dither.NONE).getpalette()
    found = [tuple(found[at:at + 3]) for at in range(0, 3 * (255 - len(kept)), 3)]
    # Pillow matches a pixel to the palette in steps of four, so a found colour right beside a kept one could win.
    found = [colour for colour in found if all(max(abs(x - y) for x, y in zip(colour, other)) > 8 for other in kept)]
    palette = Image.new("P", (1, 1))
    palette.putpalette([part for colour in found + kept for part in colour])
    indexed = [frame.quantize(palette=palette, dither=Image.Dither.NONE) for frame in frames]
    path.parent.mkdir(parents=True, exist_ok=True)
    indexed[0].save(path, save_all=True, append_images=indexed[1:], duration=durations, loop=0, disposal=1)


FONTS = ["JetBrainsMono-Regular.ttf", "Hack-Regular.ttf", "DejaVuSansMono.ttf", "LiberationMono-Regular.ttf", "Menlo.ttc", "consola.ttf"]
FONT_FOLDERS = ["/usr/share/fonts", "/usr/local/share/fonts", "~/.local/share/fonts", "~/.fonts",
                "/Library/Fonts", "/System/Library/Fonts", "~/Library/Fonts", "C:/Windows/Fonts"]
# JetBrains IDEs and Android Studio carry JetBrains Mono with their Java runtime.
IDE_FONT_FOLDERS = ["~/.local/share/JetBrains/Toolbox/apps/*/jbr/lib/fonts", "/opt/*/jbr/lib/fonts", "~/*/jbr/lib/fonts",
                    "/Applications/*.app/Contents/jbr/Contents/Home/lib/fonts", "~/Applications/*.app/Contents/jbr/Contents/Home/lib/fonts",
                    "~/AppData/Local/Programs/*/jbr/lib/fonts", "C:/Program Files/JetBrains/*/jbr/lib/fonts",
                    "C:/Program Files/Android/Android Studio/jbr/lib/fonts"]


def find_fonts(mono: str = None, italic: str = None) -> tuple[str, str]:
    """Returns the font files for upright and italic code. Without an italic one, italics are drawn upright."""
    if not mono:
        for name in FONTS:
            found = [path for folder in map(Path, FONT_FOLDERS) if folder.expanduser().is_dir()
                     for path in sorted(folder.expanduser().rglob(name))]
            for pattern in IDE_FONT_FOLDERS:
                start = Path(pattern).expanduser()
                found += sorted(Path(start.anchor).glob(str(start.relative_to(start.anchor) / name)))
            if found:
                mono = str(found[0])
                break
        else:
            raise SystemExit(f"None of these fonts were found: {', '.join(FONTS)}. Pass a font file with --mono.")
    if not italic:
        beside = Path(mono).with_name(Path(mono).name.replace("-Regular", "-Italic"))
        italic = str(beside) if beside != Path(mono) and beside.is_file() else mono
    return mono, italic


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("--mono", help="font file for the code (default: JetBrains Mono)")
    parser.add_argument("--italic", help="font file for italic code (default: the italic beside --mono)")
    parser.add_argument("--scale", type=float, default=2, help="GIF pixels per README pixel (default 2)")
    args = parser.parse_args()

    artist = Artist(args.scale, *find_fonts(args.mono, args.italic), len(drawn(START)))
    frames, durations = build(artist)
    save(frames, durations, OUT)
    counts = " → ".join(str(len(drawn(folder))) for folder in [START] + STEPS)
    print(f"{OUT.relative_to(ROOT)}: {WIDTH} by {artist.height}, {len(frames)} frames, {sum(durations) / 1000:.1f} s, "
          f"{OUT.stat().st_size / 1024:.0f} KB, drawn with {artist.code.getname()[0]}. Lines: {counts}")


if __name__ == "__main__":
    main()
