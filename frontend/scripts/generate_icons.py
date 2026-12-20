from __future__ import annotations

from pathlib import Path

from PIL import Image, ImageDraw


ROOT = Path(__file__).resolve().parents[1] / "public" / "icons"


def render(size: int) -> Image.Image:
    scale = 4
    canvas = Image.new("RGB", (size * scale, size * scale), "#FAF6EE")
    draw = ImageDraw.Draw(canvas)
    unit = size * scale / 512
    draw.ellipse((28 * unit, 28 * unit, 484 * unit, 484 * unit), fill="#B44325")
    cream = "#FFF8E9"
    draw.rounded_rectangle(
        (326 * unit, 102 * unit, 370 * unit, 354 * unit),
        radius=22 * unit,
        fill=cream,
    )
    draw.ellipse((116 * unit, 96 * unit, 390 * unit, 368 * unit), fill=cream)
    draw.ellipse((116 * unit, 96 * unit, 390 * unit, 232 * unit), fill="#B44325")
    draw.ellipse((150 * unit, 132 * unit, 356 * unit, 244 * unit), fill="#E4AE4B")
    return canvas.resize((size, size), Image.Resampling.LANCZOS)


def main() -> None:
    ROOT.mkdir(parents=True, exist_ok=True)
    for size in (192, 512):
        render(size).save(ROOT / f"icon-{size}.png", optimize=True)


if __name__ == "__main__":
    main()
