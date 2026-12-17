#!/usr/bin/env python3
"""Нарезка фона приложения на 3 сегмента (Adaptive Background Engine, ui/Backdrop.kt).

    python3 tools/backdrop_slices.py <тема> <картинка>:<id> [<картинка>:<id> ...]

Пишет в moneta/src/main/res/drawable-nodpi/ файлы bg_<тема>_<id>_{top,center,bottom,thumb}.webp:
  top    — от верха до конца украшений + 170 px плавного перехода в прозрачность;
  bottom — 170 px перехода из прозрачности + низ с украшениями;
  center — полоса 16 px: середина картинки, усреднённая по высоте и сглаженная по ширине (тянется без полос);
  thumb  — миниатюра 180×320 для выбора в «Внешний вид».
Границы украшений: строка «украшена», если в ней > 0,4 % пикселей заметно отличаются от фона середины.
После нарезки — добавить набор в Backdrop.SETS и проверить склейку длинной страницы.
"""
import sys
from pathlib import Path

import numpy as np
from PIL import Image

FADE = 170
# качество webp для верха и низа; для детальных неоновых картинок (Cyber) — ниже, чтобы APK не раздувался
QUALITY = int(__import__("os").environ.get("BG_QUALITY", "88"))
OUT = Path(__file__).resolve().parent.parent / "moneta/src/main/res/drawable-nodpi"


def bounds(im: np.ndarray) -> tuple[int, int]:
    h = im.shape[0]
    mid = np.median(im[h // 2 - 100:h // 2 + 100].reshape(-1, 3), axis=0)
    busy = (np.abs(im - mid).sum(2) > 40).mean(1)
    rows = np.where(busy > 0.004)[0]
    top = rows[rows < h / 2]; bot = rows[rows > h / 2]
    return (int(top.max()) if len(top) else h // 4), (int(bot.min()) if len(bot) else h * 3 // 4)


def slice_one(theme: str, path: str, name: str) -> None:
    img = Image.open(path).convert("RGB")
    im = np.asarray(img).astype(float)
    h, w, _ = im.shape
    t, b = bounds(im)
    th = min(t + FADE, h // 2); bs = max(b - FADE, h // 2)

    top = np.asarray(img.crop((0, 0, w, th)).convert("RGBA")).copy()
    a = np.full(th, 255.0); a[th - FADE:] = np.linspace(255, 0, FADE); top[..., 3] = a[:, None]
    Image.fromarray(top.astype(np.uint8)).save(OUT / f"bg_{theme}_{name}_top.webp", quality=QUALITY, method=6)

    bot = np.asarray(img.crop((0, bs, w, h)).convert("RGBA")).copy()
    a = np.full(h - bs, 255.0); a[:FADE] = np.linspace(0, 255, FADE); bot[..., 3] = a[:, None]
    Image.fromarray(bot.astype(np.uint8)).save(OUT / f"bg_{theme}_{name}_bottom.webp", quality=QUALITY, method=6)

    band = im[th:bs].mean(0)
    k = np.exp(-np.linspace(-3, 3, 121) ** 2); k /= k.sum()
    band = np.stack([np.convolve(np.pad(band[:, c], 60, mode="edge"), k, "valid") for c in range(3)], 1)
    Image.fromarray(np.repeat(band[None], 16, 0).astype(np.uint8)).save(OUT / f"bg_{theme}_{name}_center.webp", quality=92, method=6)

    img.resize((180, 320), Image.LANCZOS).save(OUT / f"bg_{theme}_{name}_thumb.webp", quality=85, method=6)
    print(f"{name}: верх {th} px, низ {h - bs} px")


if __name__ == "__main__":
    if len(sys.argv) < 3:
        sys.exit(__doc__)
    for arg in sys.argv[2:]:
        p, n = arg.rsplit(":", 1)
        slice_one(sys.argv[1], p, n)
