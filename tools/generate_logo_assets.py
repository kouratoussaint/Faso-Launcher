#!/usr/bin/env python3
"""Génère les ressources d'icône Android à partir du logo maître.

Le logo maître (design/logo_maitre.png) n'est jamais modifié : ce script se limite
à rendre transparents les coins noirs extérieurs (remplissage depuis les 4 coins),
puis à redimensionner l'image pour les différentes densités.

Usage : python3 tools/generate_logo_assets.py
Dépendances : Pillow, numpy.
"""
from collections import deque
from pathlib import Path

import numpy as np
from PIL import Image, ImageFilter

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "design" / "logo_maitre.png"
RES = ROOT / "app" / "src" / "main" / "res"

# Icône adaptative : canevas 108 dp, logo affiché sur 60 dp pour rester lisible
# avec les masques circulaires (zone visible 72 dp, zone sûre 66 dp).
DENSITIES = {"mdpi": 1.0, "hdpi": 1.5, "xhdpi": 2.0, "xxhdpi": 3.0, "xxxhdpi": 4.0}
ADAPTIVE_CANVAS_DP = 108
ADAPTIVE_LOGO_DP = 60


def detoure(path: Path) -> Image.Image:
    im = Image.open(path).convert("RGBA")
    a = np.asarray(im).astype(np.int32)
    h, w = a.shape[:2]
    dark = (a[:, :, 0] + a[:, :, 1] + a[:, :, 2]) < 60
    mask = np.zeros((h, w), bool)
    queue = deque([(0, 0), (0, w - 1), (h - 1, 0), (h - 1, w - 1)])
    while queue:
        y, x = queue.popleft()
        if y < 0 or x < 0 or y >= h or x >= w or mask[y, x] or not dark[y, x]:
            continue
        mask[y, x] = True
        queue.extend(((y + 1, x), (y - 1, x), (y, x + 1), (y, x - 1)))
    alpha = Image.fromarray(np.where(mask, 0, 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(1.2))
    im.putalpha(alpha)
    im = im.crop(im.getbbox())
    side = max(im.size)
    canvas = Image.new("RGBA", (side, side), (0, 0, 0, 0))
    canvas.paste(im, ((side - im.size[0]) // 2, (side - im.size[1]) // 2))
    return canvas


def main() -> None:
    logo = detoure(SRC)
    for name, factor in DENSITIES.items():
        canvas_px = round(ADAPTIVE_CANVAS_DP * factor)
        logo_px = round(ADAPTIVE_LOGO_DP * factor)
        fg = Image.new("RGBA", (canvas_px, canvas_px), (0, 0, 0, 0))
        scaled = logo.resize((logo_px, logo_px), Image.LANCZOS)
        off = (canvas_px - logo_px) // 2
        fg.alpha_composite(scaled, (off, off))
        out = RES / f"mipmap-{name}" / "ic_launcher_foreground.webp"
        out.parent.mkdir(parents=True, exist_ok=True)
        fg.save(out, "WEBP", quality=92, method=6)
    # Logo pour l'interface (écrans de bienvenue, à propos) : 480 px ≈ 120 dp en xxxhdpi.
    ui = RES / "drawable-nodpi" / "logo_faso.webp"
    ui.parent.mkdir(parents=True, exist_ok=True)
    logo.resize((480, 480), Image.LANCZOS).save(ui, "WEBP", quality=92, method=6)
    print("Ressources générées dans", RES)


if __name__ == "__main__":
    main()
