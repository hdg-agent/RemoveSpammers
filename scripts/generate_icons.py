#!/usr/bin/env python3
"""Generate RemoveSpammers launcher WebP icons and Docs logo assets.

Uses 4x supersampling with Pillow C-level gradient and alpha compositing
for crisp antialiased output across all Android mipmap densities.
"""

from __future__ import annotations

import math
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
RES_DIR = ROOT / "app" / "src" / "main" / "res"
DOCS_ASSETS_DIR = ROOT / "Docs" / "assets"

DENSITIES = {
    "mdpi": (48, 108),
    "hdpi": (72, 162),
    "xhdpi": (96, 216),
    "xxhdpi": (144, 324),
    "xxxhdpi": (192, 432),
}

INNER_P0, INNER_P1, INNER_P2, INNER_P3 = (13.90, 17.03), (11.07, 15.68), (8.42, 13.13), (7.01, 10.20)
OUTER_P0, OUTER_P1, OUTER_P2, OUTER_P3 = (3.00, 3.99), (3.00, 13.28), (10.73, 21.00), (20.01, 21.00)


def eval_cubic(p0, p1, p2, p3, t):
    mt = 1.0 - t
    return (
        mt**3 * p0[0] + 3 * mt**2 * t * p1[0] + 3 * mt * t**2 * p2[0] + t**3 * p3[0],
        mt**3 * p0[1] + 3 * mt**2 * t * p1[1] + 3 * mt * t**2 * p2[1] + t**3 * p3[1],
    )


def split_cubic(p0, p1, p2, p3, t):
    def lerp(a, b, ratio):
        return (a[0] + (b[0] - a[0]) * ratio, a[1] + (b[1] - a[1]) * ratio)

    q0, q1, q2 = lerp(p0, p1, t), lerp(p1, p2, t), lerp(p2, p3, t)
    r0, r1 = lerp(q0, q1, t), lerp(q1, q2, t)
    s = lerp(r0, r1, t)
    return (p0, q0, r0, s), (s, r1, q2, p3)


def find_t_sum(p0, p1, p2, p3, target_sum):
    lo, hi = 0.0, 1.0
    inc = (p3[0] + p3[1]) > (p0[0] + p0[1])
    for _ in range(60):
        mid = 0.5 * (lo + hi)
        pt = eval_cubic(p0, p1, p2, p3, mid)
        if ((pt[0] + pt[1]) < target_sum) == inc:
            lo = mid
        else:
            hi = mid
    return 0.5 * (lo + hi)


def compute_split_handset(gap_sum=3.75):
    t_out_u = find_t_sum(OUTER_P0, OUTER_P1, OUTER_P2, OUTER_P3, 24.0 - gap_sum)
    t_out_l = find_t_sum(OUTER_P0, OUTER_P1, OUTER_P2, OUTER_P3, 24.0 + gap_sum)
    t_in_u = find_t_sum(INNER_P0, INNER_P1, INNER_P2, INNER_P3, 24.0 - gap_sum)
    t_in_l = find_t_sum(INNER_P0, INNER_P1, INNER_P2, INNER_P3, 24.0 + gap_sum)
    outer_u, _ = split_cubic(OUTER_P0, OUTER_P1, OUTER_P2, OUTER_P3, t_out_u)
    _, outer_l = split_cubic(OUTER_P0, OUTER_P1, OUTER_P2, OUTER_P3, t_out_l)
    _, inner_u = split_cubic(INNER_P0, INNER_P1, INNER_P2, INNER_P3, t_in_u)
    inner_l, _ = split_cubic(INNER_P0, INNER_P1, INNER_P2, INNER_P3, t_in_l)
    return outer_u, outer_l, inner_u, inner_l


def sample_quad(p0, p1, p2, n=20):
    return [
        (
            (1 - t) ** 2 * p0[0] + 2 * (1 - t) * t * p1[0] + t**2 * p2[0],
            (1 - t) ** 2 * p0[1] + 2 * (1 - t) * t * p1[1] + t**2 * p2[1],
        )
        for t in (i / n for i in range(n + 1))
    ]


def sample_cubic(p0, p1, p2, p3, n=28):
    return [eval_cubic(p0, p1, p2, p3, i / n) for i in range(n + 1)]


def shield_poly_108():
    pts = []
    pts += sample_quad((52.6, 26.5), (54.0, 26.0), (55.4, 26.5), 12)
    pts.append((74.4, 32.5))
    pts += sample_quad((74.4, 32.5), (76.8, 33.3), (76.8, 36.0), 14)
    pts += sample_cubic((76.8, 36.0), (76.8, 53.8), (71.5, 68.4), (55.6, 80.8), 40)
    pts += sample_quad((55.6, 80.8), (54.0, 82.0), (52.4, 80.8), 12)
    pts += sample_cubic((52.4, 80.8), (36.5, 68.4), (31.2, 53.8), (31.2, 36.0), 40)
    pts += sample_quad((31.2, 36.0), (31.2, 33.3), (33.6, 32.5), 14)
    pts.append((52.6, 26.5))
    return pts


def build_emblem_108(cx=53.5, cy=51.8, sc=1.34, gap_sum=3.75, slash_r=1.10, slash_end=4.8):
    outer_u, outer_l, inner_u, inner_l = compute_split_handset(gap_sum)

    def mp(pt):
        return (cx + (pt[0] - 12.0) * sc, cy + (pt[1] - 12.0) * sc)

    up = [mp((8.96, 8.54))]
    up += [mp(p) for p in sample_cubic((8.96, 8.54), (9.23, 8.26), (9.31, 7.87), (9.20, 7.52), 10)]
    up += [mp(p) for p in sample_cubic((9.20, 7.52), (8.83, 6.41), (8.64, 5.22), (8.64, 3.99), 10)]
    up += [mp(p) for p in sample_cubic((8.64, 3.99), (8.64, 3.45), (8.19, 3.00), (7.65, 3.00), 8)]
    up.append(mp((4.19, 3.00)))
    up += [mp(p) for p in sample_cubic((4.19, 3.00), (3.65, 3.00), (3.00, 3.24), (3.00, 3.99), 8)]
    up += [mp(p) for p in sample_cubic(*outer_u, 22)]
    up += [mp(p) for p in sample_cubic(*inner_u, 16)]
    up.append(mp((8.96, 8.54)))

    lo = [mp((20.01, 15.38))]
    lo += [mp(p) for p in sample_cubic((20.01, 15.38), (18.78, 15.38), (17.59, 15.18), (16.48, 14.82), 10)]
    lo += [mp(p) for p in sample_cubic((16.48, 14.82), (16.13, 14.70), (15.74, 14.79), (15.47, 15.06), 10)]
    lo.append(mp((13.90, 17.03)))
    lo += [mp(p) for p in sample_cubic(*inner_l, 16)]
    lo += [mp(p) for p in sample_cubic(*outer_l, 22)]
    lo += [mp(p) for p in sample_cubic((20.01, 21.00), (20.72, 21.00), (21.00, 20.37), (21.00, 19.82), 8)]
    lo.append(mp((21.00, 16.37)))
    lo += [mp(p) for p in sample_cubic((21.00, 16.37), (21.00, 15.83), (20.55, 15.38), (20.01, 15.38), 8)]

    p1 = mp((slash_end, 24.0 - slash_end))
    p2 = mp((24.0 - slash_end, slash_end))
    r = slash_r * sc
    dx, dy = p2[0] - p1[0], p2[1] - p1[1]
    length = math.hypot(dx, dy)
    ux, uy = dx / length, dy / length
    nx, ny = -uy, ux
    slash = []
    for i in range(17):
        a = math.atan2(ny, nx) + math.pi * i / 16.0
        slash.append((p1[0] + r * math.cos(a), p1[1] + r * math.sin(a)))
    for i in range(17):
        a = math.atan2(-ny, -nx) + math.pi * i / 16.0
        slash.append((p2[0] + r * math.cos(a), p2[1] + r * math.sin(a)))

    return up, lo, slash


def make_linear_gradient_rgba(size, c0, c1, angle_deg):
    diag = int(math.ceil(size * 1.6))
    ramp = Image.linear_gradient("L").resize((diag, diag), Image.Resampling.BILINEAR)
    ramp = ramp.rotate(angle_deg, resample=Image.Resampling.BILINEAR)
    left = (diag - size) // 2
    ramp = ramp.crop((left, left, left + size, left + size))
    r_ch = ramp.point(lambda v: int(c0[0] + (c1[0] - c0[0]) * v / 255.0))
    g_ch = ramp.point(lambda v: int(c0[1] + (c1[1] - c0[1]) * v / 255.0))
    b_ch = ramp.point(lambda v: int(c0[2] + (c1[2] - c0[2]) * v / 255.0))
    a_ch = Image.new("L", (size, size), 255)
    return Image.merge("RGBA", (r_ch, g_ch, b_ch, a_ch))


def make_radial_glow_rgba(size, color, center_px, radius_px, max_alpha=185):
    d = int(radius_px * 2)
    rg = Image.radial_gradient("L").resize((d, d), Image.Resampling.BILINEAR)
    alpha_patch = rg.point(lambda v: int(max_alpha * ((1.0 - v / 255.0) ** 1.7)))
    alpha = Image.new("L", (size, size), 0)
    alpha.paste(alpha_patch, (int(center_px[0] - radius_px), int(center_px[1] - radius_px)))
    return Image.merge(
        "RGBA",
        (
            Image.new("L", (size, size), color[0]),
            Image.new("L", (size, size), color[1]),
            Image.new("L", (size, size), color[2]),
            alpha,
        ),
    )


def render_shield_foreground(s, scale, ox, oy):
    def to_px(pt):
        return ((pt[0] - ox) * scale, (pt[1] - oy) * scale)

    sp = [to_px(p) for p in shield_poly_108()]
    smask = Image.new("L", (s, s), 0)
    ImageDraw.Draw(smask).polygon(sp, fill=255)

    shield_grad = make_linear_gradient_rgba(s, (0, 229, 160), (0, 180, 216), angle_deg=28.0)

    facet_layer = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    fd = ImageDraw.Draw(facet_layer)
    fd.polygon(
        [to_px((54.0, 24.0)), to_px((80.0, 24.0)), to_px((80.0, 84.0)), to_px((54.0, 84.0))],
        fill=(4, 28, 51, 38),
    )
    fd.polygon(
        [to_px((29.0, 36.0)), to_px((31.2, 32.0)), to_px((54.0, 25.0)), to_px((54.0, 41.5))],
        fill=(255, 255, 255, 46),
    )
    fd.polygon(
        [to_px((54.0, 25.0)), to_px((76.8, 32.0)), to_px((79.0, 36.0)), to_px((54.0, 41.5))],
        fill=(255, 255, 255, 20),
    )
    shield_grad.alpha_composite(facet_layer)

    # Top inner highlight bevel (drawn on facet_layer so it alpha-blends into shield_grad)
    bevel_pts = (
        [to_px(p) for p in sample_quad((31.6, 35.6), (31.6, 33.6), (33.8, 32.9), 8)]
        + [to_px((52.7, 26.9))]
        + [to_px(p) for p in sample_quad((52.7, 26.9), (54.0, 26.4), (55.3, 26.9), 8)]
        + [to_px((74.2, 32.9))]
        + [to_px(p) for p in sample_quad((74.2, 32.9), (76.4, 33.6), (76.4, 35.6), 8)]
    )
    bevel_layer = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    ImageDraw.Draw(bevel_layer).line(
        bevel_pts, fill=(255, 255, 255, 64), width=max(1, int(round(0.65 * scale)))
    )
    shield_grad.alpha_composite(bevel_layer)

    shield_layer = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    shield_layer.paste(shield_grad, (0, 0), smask)

    # White phone handset + diagonal block slash
    up, lo, sl = build_emblem_108()
    ed = ImageDraw.Draw(shield_layer)
    for poly in (up, lo, sl):
        ed.polygon([to_px(p) for p in poly], fill=(255, 255, 255, 255))

    return shield_layer


def render_icon(size, crop_72=True, mask_mode="squircle", include_background=True):
    ss = 4
    s = size * ss
    if crop_72:
        scale = s / 72.0
        ox, oy = 18.0, 18.0
    else:
        scale = s / 108.0
        ox, oy = 0.0, 0.0

    def to_px(pt):
        return ((pt[0] - ox) * scale, (pt[1] - oy) * scale)

    if include_background:
        canvas = make_linear_gradient_rgba(s, (11, 21, 38), (19, 43, 76), angle_deg=32.0)
        glow = make_radial_glow_rgba(s, (27, 62, 107), to_px((54.0, 52.0)), 44.0 * scale, max_alpha=185)
        canvas.alpha_composite(glow)
        canvas.alpha_composite(render_shield_foreground(s, scale, ox, oy))
    else:
        canvas = render_shield_foreground(s, scale, ox, oy)

    if mask_mode == "squircle":
        m = Image.new("L", (s, s), 0)
        ImageDraw.Draw(m).rounded_rectangle([0, 0, s - 1, s - 1], radius=s * 0.24, fill=255)
        canvas.putalpha(m)
    elif mask_mode == "round":
        m = Image.new("L", (s, s), 0)
        ImageDraw.Draw(m).ellipse([0, 0, s - 1, s - 1], fill=255)
        canvas.putalpha(m)

    return canvas.resize((size, size), Image.Resampling.LANCZOS)


def write_logo_svg(path: Path):
    svg = """<svg xmlns="http://www.w3.org/2000/svg" width="512" height="512" viewBox="18 18 72 72">
  <defs>
    <clipPath id="iconClip">
      <rect x="18" y="18" width="72" height="72" rx="17.28" ry="17.28" />
    </clipPath>
    <linearGradient id="bgGrad" x1="14" y1="12" x2="94" y2="96" gradientUnits="userSpaceOnUse">
      <stop offset="0" stop-color="#0B1526" />
      <stop offset="0.52" stop-color="#10223D" />
      <stop offset="1" stop-color="#132B4C" />
    </linearGradient>
    <radialGradient id="bgGlow" cx="54" cy="52" r="44" gradientUnits="userSpaceOnUse">
      <stop offset="0" stop-color="#1B3E6B" stop-opacity="0.72" />
      <stop offset="0.58" stop-color="#1B3E6B" stop-opacity="0.30" />
      <stop offset="1" stop-color="#1B3E6B" stop-opacity="0" />
    </radialGradient>
    <linearGradient id="shieldGrad" x1="34" y1="28" x2="74" y2="80" gradientUnits="userSpaceOnUse">
      <stop offset="0" stop-color="#00E5A0" />
      <stop offset="0.5" stop-color="#00CEBA" />
      <stop offset="1" stop-color="#00B4D8" />
    </linearGradient>
  </defs>

  <g clip-path="url(#iconClip)">
    <rect x="18" y="18" width="72" height="72" fill="url(#bgGrad)" />
    <circle cx="54" cy="52" r="44" fill="url(#bgGlow)" />

    <path fill="url(#shieldGrad)" d="M52.6,26.5 Q54.0,26.0 55.4,26.5 L74.4,32.5 Q76.8,33.3 76.8,36.0 C76.8,53.8 71.5,68.4 55.6,80.8 Q54.0,82.0 52.4,80.8 C36.5,68.4 31.2,53.8 31.2,36.0 Q31.2,33.3 33.6,32.5 Z" />
    <path fill="#041C33" fill-opacity="0.15" d="M54.0,26.25 Q54.7,26.25 55.4,26.5 L74.4,32.5 Q76.8,33.3 76.8,36.0 C76.8,53.8 71.5,68.4 55.6,80.8 Q54.8,81.4 54.0,81.4 Z" />
    <path fill="#FFFFFF" fill-opacity="0.18" d="M54.0,26.25 L54.0,41.5 L31.2,36.0 Q31.2,33.3 33.6,32.5 L52.6,26.5 Q53.3,26.25 54.0,26.25 Z" />
    <path fill="#FFFFFF" fill-opacity="0.08" d="M54.0,26.25 Q54.7,26.25 55.4,26.5 L74.4,32.5 Q76.8,33.3 76.8,36.0 L54.0,41.5 Z" />
    <path fill="none" stroke="#FFFFFF" stroke-opacity="0.25" stroke-width="0.65" stroke-linecap="round" d="M31.6,35.6 Q31.6,33.6 33.8,32.9 L52.7,26.9 Q54.0,26.4 55.3,26.9 L74.2,32.9 Q76.4,33.6 76.4,35.6" />

    <path fill="#FFFFFF" d="M49.43,47.16 C49.79,46.79 49.90,46.27 49.75,45.80 C49.25,44.31 49.00,42.71 49.00,41.07 C49.00,40.34 48.39,39.74 47.67,39.74 L43.03,39.74 C42.31,39.74 41.44,40.06 41.44,41.07 C41.44,46.03 43.08,50.65 45.85,54.42 L48.33,51.95 C47.75,51.13 47.24,50.27 46.81,49.39 Z" />
    <path fill="#FFFFFF" d="M64.23,56.33 C62.59,56.33 60.99,56.06 59.50,55.58 C59.03,55.42 58.51,55.54 58.15,55.90 L56.05,58.54 C55.13,58.10 54.23,57.57 53.36,56.96 L50.88,59.45 C54.65,62.22 59.28,63.86 64.23,63.86 C65.18,63.86 65.56,63.02 65.56,62.28 L65.56,57.66 C65.56,56.93 64.96,56.33 64.23,56.33 Z" />
    <path fill="#FFFFFF" d="M42.81,60.41 L62.11,41.11 A1.47,1.47 0 0,1 64.19,43.19 L44.89,62.49 A1.47,1.47 0 0,1 42.81,60.41 Z" />
  </g>
</svg>
"""
    path.write_text(svg, encoding="utf-8")


def main():
    generated = []
    for density, (launcher_px, fg_px) in DENSITIES.items():
        out_dir = RES_DIR / f"mipmap-{density}"
        out_dir.mkdir(parents=True, exist_ok=True)

        sq_path = out_dir / "ic_launcher.webp"
        rd_path = out_dir / "ic_launcher_round.webp"
        fg_path = out_dir / "ic_launcher_foreground.webp"

        render_icon(launcher_px, crop_72=True, mask_mode="squircle", include_background=True).save(
            sq_path, format="WEBP", lossless=True, method=6
        )
        render_icon(launcher_px, crop_72=True, mask_mode="round", include_background=True).save(
            rd_path, format="WEBP", lossless=True, method=6
        )
        render_icon(fg_px, crop_72=False, mask_mode="none", include_background=False).save(
            fg_path, format="WEBP", lossless=True, method=6
        )
        generated.extend([sq_path, rd_path, fg_path])

    DOCS_ASSETS_DIR.mkdir(parents=True, exist_ok=True)
    logo_png = DOCS_ASSETS_DIR / "logo.png"
    logo_svg = DOCS_ASSETS_DIR / "logo.svg"

    render_icon(512, crop_72=True, mask_mode="squircle", include_background=True).save(
        logo_png, format="PNG", optimize=True
    )
    write_logo_svg(logo_svg)
    generated.extend([logo_png, logo_svg])

    for p in generated:
        size_bytes = p.stat().st_size
        assert size_bytes > 0, f"Generated file is empty: {p}"
        print(f"OK {p.relative_to(ROOT)} ({size_bytes} bytes)")


if __name__ == "__main__":
    main()
