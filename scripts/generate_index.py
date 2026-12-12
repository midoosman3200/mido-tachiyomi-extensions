#!/usr/bin/env python3
"""Generate the legacy Tachiyomi extension repository index.

Reads every extensions/<lang>/<site>/extension.json in this repository,
copies the matching built APK into the output directory, generates
icon/<pkg>.png, and writes index.min.json in the format read by
Tachiyomi 0.15.2+ (Settings > Browse > Extension repos).

The source repository is text-only: it contains no PNG icons. The icon
PNG that Tachiyomi expects on the published "repo" branch is generated
here, at publish time, from the optional text fields in extension.json:

    "iconLetter":     "A"        (default: first letter of the name)
    "iconBackground": "#0F766E"  (default: teal)
    "iconForeground": "#FFFFFF"  (default: white)
    "iconAccent":     "#F59E0B"  (default: amber)

Only the Python standard library is used, so this runs anywhere
python3 exists (including GitHub Actions) with no extra installs.

Usage:
    python3 scripts/generate_index.py --apk-dir build/apks --output repo-output
"""

import argparse
import binascii
import json
import shutil
import struct
import sys
import zlib
from pathlib import Path

REQUIRED_FIELDS = ("name", "pkg", "apk", "lang", "code", "version", "nsfw", "sources")
REQUIRED_SOURCE_FIELDS = ("name", "lang", "id", "baseUrl")

# 5x7 bitmap font (rows top to bottom, '#' = filled pixel).
FONT = {
    "A": [".###.", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"],
    "B": ["####.", "#...#", "#...#", "####.", "#...#", "#...#", "####."],
    "C": [".####", "#....", "#....", "#....", "#....", "#....", ".####"],
    "D": ["####.", "#...#", "#...#", "#...#", "#...#", "#...#", "####."],
    "E": ["#####", "#....", "#....", "####.", "#....", "#....", "#####"],
    "F": ["#####", "#....", "#....", "####.", "#....", "#....", "#...."],
    "G": [".####", "#....", "#....", "#.###", "#...#", "#...#", ".###."],
    "H": ["#...#", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"],
    "I": [".###.", "..#..", "..#..", "..#..", "..#..", "..#..", ".###."],
    "J": ["..###", "...#.", "...#.", "...#.", "...#.", "#..#.", ".##.."],
    "K": ["#...#", "#..#.", "#.#..", "##...", "#.#..", "#..#.", "#...#"],
    "L": ["#....", "#....", "#....", "#....", "#....", "#....", "#####"],
    "M": ["#...#", "##.##", "#.#.#", "#.#.#", "#...#", "#...#", "#...#"],
    "N": ["#...#", "##..#", "#.#.#", "#..##", "#...#", "#...#", "#...#"],
    "O": [".###.", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."],
    "P": ["####.", "#...#", "#...#", "####.", "#....", "#....", "#...."],
    "Q": [".###.", "#...#", "#...#", "#...#", "#.#.#", "#..#.", ".##.#"],
    "R": ["####.", "#...#", "#...#", "####.", "#.#..", "#..#.", "#...#"],
    "S": [".####", "#....", "#....", ".###.", "....#", "....#", "####."],
    "T": ["#####", "..#..", "..#..", "..#..", "..#..", "..#..", "..#.."],
    "U": ["#...#", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."],
    "V": ["#...#", "#...#", "#...#", "#...#", "#...#", ".#.#.", "..#.."],
    "W": ["#...#", "#...#", "#...#", "#.#.#", "#.#.#", "##.##", "#...#"],
    "X": ["#...#", ".#.#.", "..#..", "..#..", "..#..", ".#.#.", "#...#"],
    "Y": ["#...#", "#...#", ".#.#.", "..#..", "..#..", "..#..", "..#.."],
    "Z": ["#####", "....#", "...#.", "..#..", ".#...", "#....", "#####"],
    "0": [".###.", "#..##", "#.#.#", "##..#", "#...#", "#...#", ".###."],
    "1": ["..#..", ".##..", "..#..", "..#..", "..#..", "..#..", ".###."],
    "2": [".###.", "#...#", "....#", "...#.", "..#..", ".#...", "#####"],
    "3": ["#####", "...#.", "..#..", "...#.", "....#", "#...#", ".###."],
    "4": ["...#.", "..##.", ".#.#.", "#..#.", "#####", "...#.", "...#."],
    "5": ["#####", "#....", "####.", "....#", "....#", "#...#", ".###."],
    "6": [".###.", "#....", "#....", "####.", "#...#", "#...#", ".###."],
    "7": ["#####", "....#", "...#.", "..#..", "..#..", "..#..", "..#.."],
    "8": [".###.", "#...#", "#...#", ".###.", "#...#", "#...#", ".###."],
    "9": [".###.", "#...#", "#...#", ".####", "....#", "....#", ".###."],
}


def fail(message: str) -> None:
    print(f"error: {message}", file=sys.stderr)
    sys.exit(1)


def parse_color(value: str, default: tuple) -> tuple:
    """Parse '#RRGGBB' into an (r, g, b) tuple; fall back to default."""
    if isinstance(value, str) and len(value) == 7 and value.startswith("#"):
        try:
            return tuple(int(value[i : i + 2], 16) for i in (1, 3, 5))
        except ValueError:
            pass
    return default


def write_png(path: Path, width: int, height: int, pixels: list) -> None:
    """Write an RGBA PNG using only zlib/struct from the standard library.

    `pixels` is a flat list of (r, g, b, a) tuples, row by row.
    """

    def chunk(tag: bytes, data: bytes) -> bytes:
        return (
            struct.pack(">I", len(data))
            + tag
            + data
            + struct.pack(">I", binascii.crc32(tag + data) & 0xFFFFFFFF)
        )

    raw = bytearray()
    for y in range(height):
        raw.append(0)  # filter type: none
        for x in range(width):
            raw.extend(pixels[y * width + x])
    png = (
        b"\x89PNG\r\n\x1a\n"
        + chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0))
        + chunk(b"IDAT", zlib.compress(bytes(raw), 9))
        + chunk(b"IEND", b"")
    )
    path.write_bytes(png)


def generate_icon(metadata: dict, destination: Path, size: int = 192) -> None:
    """Draw a simple rounded-square letter icon and save it as PNG."""
    name = str(metadata.get("name", "T")).replace("Tachiyomi:", "").strip()
    letter = str(metadata.get("iconLetter") or (name[:1] or "T")).upper()[:1]
    glyph = FONT.get(letter, FONT["T"])
    background = parse_color(metadata.get("iconBackground"), (15, 118, 110))
    foreground = parse_color(metadata.get("iconForeground"), (255, 255, 255))
    accent = parse_color(metadata.get("iconAccent"), (245, 158, 11))

    radius = size // 6
    pixels = []
    for y in range(size):
        for x in range(size):
            # Transparent corners outside the rounded square.
            cx = min(max(x, radius), size - 1 - radius)
            cy = min(max(y, radius), size - 1 - radius)
            if (x - cx) ** 2 + (y - cy) ** 2 > radius**2:
                pixels.append((0, 0, 0, 0))
            elif y >= size - size // 12:
                pixels.append((*accent, 255))
            else:
                pixels.append((*background, 255))

    # Letter, scaled up from the 5x7 glyph and centered.
    scale = size // 12
    glyph_w, glyph_h = 5 * scale, 7 * scale
    origin_x = (size - glyph_w) // 2
    origin_y = (size - glyph_h) // 2 - size // 24
    for row, line in enumerate(glyph):
        for col, cell in enumerate(line):
            if cell != "#":
                continue
            for dy in range(scale):
                for dx in range(scale):
                    px = origin_x + col * scale + dx
                    py = origin_y + row * scale + dy
                    if 0 <= px < size and 0 <= py < size:
                        pixels[py * size + px] = (*foreground, 255)

    write_png(destination, size, size, pixels)


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--apk-dir", required=True, help="directory containing built APKs")
    parser.add_argument("--output", required=True, help="output directory for the repo branch")
    parser.add_argument(
        "--root",
        default=str(Path(__file__).resolve().parent.parent),
        help="repository root (default: parent of scripts/)",
    )
    args = parser.parse_args()

    root = Path(args.root)
    apk_dir = Path(args.apk_dir)
    output = Path(args.output)
    (output / "apk").mkdir(parents=True, exist_ok=True)
    (output / "icon").mkdir(parents=True, exist_ok=True)

    metadata_files = sorted(root.glob("extensions/*/*/extension.json"))
    if not metadata_files:
        fail("no extensions/*/*/extension.json found")

    index = []
    seen_packages = set()
    for metadata_file in metadata_files:
        metadata = json.loads(metadata_file.read_text(encoding="utf-8"))
        for field in REQUIRED_FIELDS:
            if field not in metadata:
                fail(f"{metadata_file}: missing field '{field}'")
        pkg = metadata["pkg"]
        if pkg in seen_packages:
            fail(f"duplicate package: {pkg}")
        seen_packages.add(pkg)

        for source in metadata["sources"]:
            for field in REQUIRED_SOURCE_FIELDS:
                if field not in source:
                    fail(f"{metadata_file}: source missing field '{field}'")
            # Tachiyomi reads the source id as a string in the index.
            source["id"] = str(source["id"])

        apk_source = apk_dir / metadata["apk"]
        if not apk_source.is_file():
            fail(f"APK not found for {pkg}: {apk_source}")
        shutil.copy2(apk_source, output / "apk" / metadata["apk"])

        # No PNG lives in the source repository; generate the icon that
        # Tachiyomi displays from the text fields in extension.json.
        generate_icon(metadata, output / "icon" / f"{pkg}.png")

        index.append(
            {
                "name": metadata["name"],
                "pkg": pkg,
                "apk": metadata["apk"],
                "lang": metadata["lang"],
                "code": int(metadata["code"]),
                "version": metadata["version"],
                "nsfw": int(metadata["nsfw"]),
                "hasReadme": 0,
                "hasChangelog": 0,
                "sources": metadata["sources"],
            }
        )
        print(f"indexed {pkg} v{metadata['version']} ({metadata['apk']})")

    index.sort(key=lambda entry: (entry["lang"], entry["name"].lower()))
    (output / "index.min.json").write_text(
        json.dumps(index, ensure_ascii=False, separators=(",", ":")) + "\n",
        encoding="utf-8",
    )
    (output / "index.json").write_text(
        json.dumps(index, ensure_ascii=False, indent=2) + "\n",
        encoding="utf-8",
    )
    print(f"wrote {output / 'index.min.json'} with {len(index)} extension(s)")


if __name__ == "__main__":
    main()
