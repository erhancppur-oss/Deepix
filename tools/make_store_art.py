"""Builds Play Store screenshots (en + tr) and the feature graphic from store/raw captures.

Run from the project root:  python tools/make_store_art.py
"""
import os, struct
import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RAW = os.path.join(ROOT, "store", "raw")
OUT = os.path.join(ROOT, "store")
FB = "C:/Windows/Fonts/segoeuib.ttf"
FR = "C:/Windows/Fonts/segoeui.ttf"

CYAN, VIOLET, PINK = (73, 227, 255), (139, 92, 255), (255, 92, 168)
W, H = 1080, 1920

SHOTS = [  # file, (en title, en sub), (tr title, tr sub)
    ("alpine", ("Your photos,\nalive in 3D", "Live wallpaper that moves as you tilt"),
               ("Fotoğrafların\n3D canlanıyor", "Telefonu eğdikçe hareket eden duvar kağıdı")),
    ("depth", ("Real depth,\nbuilt on-device", "Every layer gets its own distance"),
              ("Gerçek derinlik,\ncihazında", "Her katman kendi mesafesini alır")),
    ("space", ("Tilt your phone.\nThe world moves.", "Smooth gyro parallax, up to 60 fps"),
              ("Telefonu eğ,\ndünya hareket etsin", "Akıcı jiroskop paralaks, 60 fps'e kadar")),
    ("neon", ("Rain, snow, fireflies\ninside the scene", "Effects fall behind and in front of objects"),
             ("Yağmur, kar, ateş böceği\nsahnenin içinde", "Efektler nesnelerin önünde ve arkasında")),
    ("fx_ocean", ("Fine-tune\nevery detail", "3D strength, focus, effects, color looks"),
                 ("Her detayı\nsen ayarla", "3D gücü, odak, efektler, renk filtreleri")),
    ("app_home", ("Pick any photo", "Deepix builds the 3D depth in seconds"),
                 ("İstediğin fotoğrafı seç", "Deepix 3D derinliği saniyeler içinde oluşturur")),
    ("forest", ("Hand-crafted\n3D scenes", "Six built-in worlds, ready to apply"),
               ("Hazır\n3D sahneler", "Altı hazır dünya, tek dokunuşla uygula")),
    ("dunes", ("Light on battery", "Smart battery saver and idle frame rate"),
              ("Pil dostu", "Akıllı pil tasarrufu ve boşta düşük kare hızı")),
]


def font(path, size):
    return ImageFont.truetype(path, size)


def gradient_bg(w, h, top=(10, 10, 24), bottom=(22, 12, 40)):
    a = np.linspace(0, 1, h)[:, None]
    c = np.array(top)[None, :] * (1 - a) + np.array(bottom)[None, :] * a
    img = np.repeat(c[:, None, :], w, axis=1).astype(np.uint8)
    return Image.fromarray(img)


def glow(img, xy, r, color, alpha):
    layer = Image.new("RGBA", img.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    x, y = xy
    d.ellipse([x - r, y - r, x + r, y + r], fill=color + (alpha,))
    layer = layer.filter(ImageFilter.GaussianBlur(r * 0.6))
    img.alpha_composite(layer)


def grad_text(img, xy, text, fnt, colors, anchor="la", spacing=10):
    mask = Image.new("L", img.size, 0)
    ImageDraw.Draw(mask).multiline_text(xy, text, font=fnt, fill=255, anchor=anchor, spacing=spacing, align="center")
    bbox = mask.getbbox()
    if not bbox:
        return
    x0, _, x1, _ = bbox
    g = np.zeros((img.size[1], img.size[0], 3), np.float32)
    t = np.clip((np.arange(img.size[0]) - x0) / max(1, x1 - x0), 0, 1)
    stops = np.array(colors, np.float32)
    seg = t * (len(stops) - 1)
    i = np.minimum(seg.astype(int), len(stops) - 2)
    f = (seg - i)[:, None]
    row = stops[i] * (1 - f) + stops[i + 1] * f
    g[:] = row[None, :, :]
    col = Image.fromarray(g.astype(np.uint8)).convert("RGBA")
    col.putalpha(mask)
    img.alpha_composite(col)


def rounded(im, r):
    m = Image.new("L", im.size, 0)
    ImageDraw.Draw(m).rounded_rectangle([0, 0, im.size[0] - 1, im.size[1] - 1], r, fill=255)
    out = im.convert("RGBA")
    out.putalpha(m)
    return out


def depth_shot():
    """Photo on one side, its depth map on the other, split diagonally."""
    photo = Image.open(os.path.join(RAW, "ocean_photo.jpg")).convert("RGB")
    with open(os.path.join(RAW, "ocean_depth.bin"), "rb") as f:
        magic, w, h = struct.unpack(">iii", f.read(12))
        d = np.frombuffer(f.read(w * h * 2), dtype=">u2").reshape(h, w).astype(np.float32) / 65535.0
    d = np.array(Image.fromarray((d * 255).astype(np.uint8)).resize(photo.size, Image.BILINEAR)).astype(np.float32) / 255
    # far = black-blue, near = bright cyan/white (reads as a depth map)
    stops = np.array([(4, 6, 18), (16, 40, 110), (30, 140, 220), (73, 227, 255), (235, 252, 255)], np.float32)
    seg = d * (len(stops) - 1)
    i = np.minimum(seg.astype(int), len(stops) - 2)
    f = (seg - i)[..., None]
    cm = stops[i] * (1 - f) + stops[i + 1] * f
    pw, ph = photo.size
    yy, xx = np.mgrid[0:ph, 0:pw]
    split = (xx / pw + (1 - yy / ph) * 0.35) > 0.62
    out = np.array(photo).astype(np.float32)
    out[split] = cm[split]
    img = Image.fromarray(out.astype(np.uint8))
    # thin glowing seam
    dr = ImageDraw.Draw(img)
    x_top = (0.62 - 0.35) * pw
    x_bot = 0.62 * pw
    dr.line([(x_top, 0), (x_bot, ph)], fill=(255, 255, 255), width=6)
    return img.resize((W, int(W * ph / pw)))


def phone_shot(name):
    if name == "depth":
        return depth_shot()
    return Image.open(os.path.join(RAW, name + ".png")).convert("RGB")


def make_screenshot(name, title, sub, lang):
    base = gradient_bg(W, H).convert("RGBA")
    glow(base, (180, 380), 360, VIOLET, 90)
    glow(base, (950, 1500), 420, PINK, 60)
    glow(base, (900, 300), 260, CYAN, 50)
    lines = title.count("\n") + 1
    tsize = 92 if max(len(l) for l in title.split("\n")) < 20 else 80
    grad_text(base, (W // 2, 120), title, font(FB, tsize), [CYAN, VIOLET, PINK], anchor="ma", spacing=12)
    ty = 120 + lines * (tsize + 14) + 18
    ImageDraw.Draw(base).text((W // 2, ty), sub, font=font(FR, 40), fill=(214, 212, 236), anchor="ma")
    top = ty + 90
    shot = phone_shot(name)
    ph = H - top - 40
    pw = int(ph * shot.size[0] / shot.size[1])
    if pw > W - 160:
        pw = W - 160
        ph = int(pw * shot.size[1] / shot.size[0])
    shot = shot.resize((pw, ph), Image.LANCZOS)
    frame_pad = 14
    fx, fy = (W - pw) // 2, top
    # shadow + bezel
    sh = Image.new("RGBA", base.size, (0, 0, 0, 0))
    ImageDraw.Draw(sh).rounded_rectangle([fx - frame_pad, fy - frame_pad + 24, fx + pw + frame_pad, fy + ph + frame_pad + 24], 70, fill=(0, 0, 0, 160))
    base.alpha_composite(sh.filter(ImageFilter.GaussianBlur(30)))
    bez = Image.new("RGBA", base.size, (0, 0, 0, 0))
    ImageDraw.Draw(bez).rounded_rectangle([fx - frame_pad, fy - frame_pad, fx + pw + frame_pad, fy + ph + frame_pad], 70, fill=(18, 18, 30, 255), outline=(90, 80, 140, 255), width=3)
    base.alpha_composite(bez)
    base.alpha_composite(rounded(shot, 58), (fx, fy))
    return base.convert("RGB")


def feature_graphic():
    fw, fh = 1024, 500
    base = gradient_bg(fw, fh, (8, 8, 22), (26, 12, 44)).convert("RGBA")
    glow(base, (200, 120), 220, VIOLET, 110)
    glow(base, (880, 420), 260, PINK, 80)
    glow(base, (760, 80), 180, CYAN, 70)
    cards = [("space", -10, 610, 70), ("alpine", 0, 735, 40), ("neon", 10, 860, 70)]
    for name, ang, cx, cy in cards:
        im = Image.open(os.path.join(RAW, name + ".png")).convert("RGB")
        im = im.crop((0, 230, im.size[0], im.size[1] - 560))  # sky-rich slice, no dock
        ch = 400 if ang == 0 else 360
        cw = int(ch * im.size[0] / im.size[1])
        im = rounded(im.resize((cw, ch), Image.LANCZOS), 28)
        bord = Image.new("RGBA", (cw + 8, ch + 8), (0, 0, 0, 0))
        ImageDraw.Draw(bord).rounded_rectangle([0, 0, cw + 7, ch + 7], 32, fill=(255, 255, 255, 60))
        bord.alpha_composite(im, (4, 4))
        rot = bord.rotate(ang, expand=True, resample=Image.BICUBIC)
        shadow = Image.new("RGBA", base.size, (0, 0, 0, 0))
        sm = rot.split()[3].point(lambda a: int(a * 0.6))
        shadow.paste((0, 0, 0, 255), (cx - rot.size[0] // 2 + 10, cy + 16), sm)
        base.alpha_composite(shadow.filter(ImageFilter.GaussianBlur(14)))
        base.alpha_composite(rot, (cx - rot.size[0] // 2, cy))
    grad_text(base, (60, 150), "Deepix", font(FB, 120), [CYAN, VIOLET, PINK])
    d = ImageDraw.Draw(base)
    d.text((64, 300), "3D Parallax Live Wallpaper", font=font(FB, 34), fill=(240, 238, 255))
    d.text((64, 350), "Your photos, alive in 3D", font=font(FR, 30), fill=(190, 186, 220))
    return base.convert("RGB")


if __name__ == "__main__":
    for lang in ("en", "tr"):
        os.makedirs(os.path.join(OUT, "screens_" + lang), exist_ok=True)
        for i, (name, en, tr) in enumerate(SHOTS):
            title, sub = en if lang == "en" else tr
            make_screenshot(name, title, sub, lang).save(os.path.join(OUT, "screens_" + lang, f"{i + 1:02d}_{name}.png"))
    feature_graphic().save(os.path.join(OUT, "feature-graphic.png"))
    print("done")
