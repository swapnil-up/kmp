#!/usr/bin/env python3
"""Draw the demo game's sprite sheet.

The sheet is generated rather than hand-drawn so that it can be regenerated
when the design changes, and so that the exact pixel dimensions are known
without anyone having to open an image editor.

The layout is a grid of 32x32 cells:

    row 0: four walk frames, then a coin and a gem
    row 1: four walk frames mirrored, then a wall and a floor tile

The game's `SpriteAtlas.fromGrid` call reads the same layout, so the two
must be changed together.
"""

from pathlib import Path

from PIL import Image, ImageDraw

CELL = 32
COLUMNS = 6
ROWS = 2

INK = (25, 25, 32, 255)
PAPER = (245, 242, 232, 255)
ACCENT = (255, 196, 61, 255)
TEAL = (61, 196, 189, 255)
CORAL = (236, 106, 94, 255)
STONE = (120, 122, 134, 255)


def walk_frame(draw: ImageDraw.ImageDraw, x: int, y: int, leg: int) -> None:
    """A little figure, with the legs in a different position each frame."""
    # Body.
    draw.rectangle([x + 10, y + 10, x + 21, y + 23], fill=INK)
    # Head.
    draw.ellipse([x + 10, y + 3, x + 21, y + 14], fill=ACCENT)
    # Eyes.
    draw.rectangle([x + 13, y + 7, x + 14, y + 9], fill=INK)
    draw.rectangle([x + 17, y + 7, x + 18, y + 9], fill=INK)
    # Arms.
    draw.rectangle([x + 6, y + 11, x + 9, y + 19], fill=INK)
    draw.rectangle([x + 22, y + 11, x + 25, y + 19], fill=INK)
    # Legs. The two frames are mirrored, so the walk reads as a cycle.
    draw.rectangle([x + 10, y + 24, x + 14, y + 30 + leg], fill=INK)
    draw.rectangle([x + 17, y + 24, x + 21, y + 30 - leg], fill=INK)


def coin(draw: ImageDraw.ImageDraw, x: int, y: int) -> None:
    draw.ellipse([x + 6, y + 6, x + 26, y + 26], fill=ACCENT)
    draw.ellipse([x + 10, y + 10, x + 22, y + 22], fill=PAPER)
    draw.rectangle([x + 14, y + 11, x + 18, y + 21], fill=ACCENT)


def gem(draw: ImageDraw.ImageDraw, x: int, y: int) -> None:
    draw.polygon(
        [(x + 16, y + 4), (x + 27, y + 14), (x + 16, y + 28), (x + 5, y + 14)],
        fill=TEAL,
    )
    draw.polygon(
        [(x + 16, y + 4), (x + 16, y + 28), (x + 5, y + 14)],
        fill=(46, 160, 155, 255),
    )


def wall(draw: ImageDraw.ImageDraw, x: int, y: int) -> None:
    draw.rectangle([x + 1, y + 1, x + 30, y + 30], fill=STONE)
    for row in range(4):
        offset = 0 if row % 2 == 0 else 8
        for col in range(2):
            left = x + 1 + offset + col * 16
            if left > x + 30 - 16:
                left -= 16
            draw.rectangle(
                [left, y + 1 + row * 8, left + 14, y + 1 + row * 8 + 6],
                fill=(98, 100, 112, 255),
            )


def floor_tile(draw: ImageDraw.ImageDraw, x: int, y: int) -> None:
    draw.rectangle([x + 1, y + 1, x + 30, y + 30], fill=(224, 218, 202, 255))
    draw.rectangle([x + 1, y + 1, x + 30, y + 30], outline=(196, 188, 170, 255))
    draw.line([x + 16, y + 1, x + 16, y + 30], fill=(196, 188, 170, 255))
    draw.line([x + 1, y + 16, x + 30, y + 16], fill=(196, 188, 170, 255))


def main() -> None:
    image = Image.new("RGBA", (CELL * COLUMNS, CELL * ROWS), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)

    # Row 0: the walk cycle, then the collectibles.
    for frame in range(4):
        walk_frame(draw, frame * CELL, 0, leg=2 if frame % 2 == 0 else -2)
    coin(draw, 4 * CELL, 0)
    gem(draw, 5 * CELL, 0)

    # Row 1: the same walk cycle, mirrored, then the tiles.
    for frame in range(4):
        walk_frame(draw, frame * CELL, CELL, leg=-2 if frame % 2 == 0 else 2)
    wall(draw, 4 * CELL, CELL)
    floor_tile(draw, 5 * CELL, CELL)

    out = Path(__file__).resolve().parent.parent / (
        "app-game-demo/shared/src/commonMain/composeResources/drawable/sprites.png"
    )
    out.parent.mkdir(parents=True, exist_ok=True)
    image.save(out)
    print(f"wrote {out} ({image.width}x{image.height})")


if __name__ == "__main__":
    main()
