"""生成 HGhub 片源插件查找器 的启动图标（方形 ic_launcher + 圆形 ic_launcher_round）。"""
from PIL import Image, ImageDraw
import os

BASE = os.path.join(
    os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "app", "src", "main", "res"
)
SIZES = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}

TOP = (94, 53, 177)      # 深紫
BOTTOM = (0, 172, 193)   # 青蓝


def gradient(size):
    img = Image.new("RGB", (size, size), TOP)
    d = ImageDraw.Draw(img)
    for y in range(size):
        t = y / max(1, size - 1)
        r = int(TOP[0] + (BOTTOM[0] - TOP[0]) * t)
        g = int(TOP[1] + (BOTTOM[1] - TOP[1]) * t)
        b = int(TOP[2] + (BOTTOM[2] - TOP[2]) * t)
        d.line([(0, y), (size, y)], fill=(r, g, b))
    return img


def draw_glyph(img, size, scale=1.0):
    """白色播放三角 + 一圈放大镜（表示"查找片源"）。"""
    overlay = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(overlay)

    # 播放三角
    cx, cy = size * 0.46, size * 0.5
    r = size * 0.20 * scale
    tri = [
        (cx - r * 0.62, cy - r),
        (cx - r * 0.62, cy + r),
        (cx + r * 1.05, cy),
    ]
    d.polygon(tri, fill=(255, 255, 255, 235))

    # 放大镜圆环
    ring_r = size * 0.15 * scale
    ring_cx, ring_cy = size * 0.70, size * 0.70
    w = max(2, int(size * 0.045 * scale))
    d.ellipse(
        [ring_cx - ring_r, ring_cy - ring_r, ring_cx + ring_r, ring_cy + ring_r],
        outline=(255, 255, 255, 220),
        width=w,
    )
    # 手柄
    d.line(
        [
            (ring_cx + ring_r * 0.72, ring_cy + ring_r * 0.72),
            (ring_cx + ring_r * 1.45, ring_cy + ring_r * 1.45),
        ],
        fill=(255, 255, 255, 220),
        width=w,
    )
    return Image.alpha_composite(img.convert("RGBA"), overlay)


def rounded_mask(size, radius_ratio=0.22):
    mask = Image.new("L", (size, size), 0)
    d = ImageDraw.Draw(mask)
    d.rounded_rectangle([0, 0, size - 1, size - 1], radius=int(size * radius_ratio), fill=255)
    return mask


def circle_mask(size):
    mask = Image.new("L", (size, size), 0)
    d = ImageDraw.Draw(mask)
    d.ellipse([0, 0, size - 1, size - 1], fill=255)
    return mask


for density, size in SIZES.items():
    out_dir = os.path.join(BASE, f"mipmap-{density}")
    os.makedirs(out_dir, exist_ok=True)
    base = draw_glyph(gradient(size), size)

    square = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    square.paste(base, (0, 0), rounded_mask(size))
    square.save(os.path.join(out_dir, "ic_launcher.png"), "PNG")

    rnd = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    rnd.paste(base, (0, 0), circle_mask(size))
    rnd.save(os.path.join(out_dir, "ic_launcher_round.png"), "PNG")

# 自适应图标前景（108dp 画布，图形收在中央安全区）
fg_size = 432
fg_dir = os.path.join(BASE, "drawable-nodpi")
os.makedirs(fg_dir, exist_ok=True)
fg = Image.new("RGBA", (fg_size, fg_size), (0, 0, 0, 0))
inner_size = int(fg_size * 0.66)
glyph = draw_glyph(Image.new("RGBA", (inner_size, inner_size), (0, 0, 0, 0)), inner_size, scale=1.0)
off = (fg_size - inner_size) // 2
fg.paste(glyph, (off, off), glyph)
fg.save(os.path.join(fg_dir, "ic_launcher_foreground.png"), "PNG")

print("icons written:", sorted(SIZES), "foreground:", fg_size)
