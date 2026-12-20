# -*- coding: utf-8 -*-
"""Draws the Deepix launcher icon (adaptive + legacy + 512 Play icon) and the wallpaper thumbnail.

Run:  python tools/make_icon.py
Design: three photo layers floating at different depths (the parallax idea); the front layer
shows mountains under a glowing sun, framed by the app's cyan -> violet -> pink gradient.
"""
import math
import os

from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.join(os.path.dirname(__file__), '..')
RES = os.path.join(ROOT, 'app', 'src', 'main', 'res')
SS = 4  # supersampling


def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(len(a)))


def grad3(t):
    c1, c2, c3 = (73, 227, 255), (139, 92, 255), (255, 92, 168)
    return lerp(c1, c2, t * 2) if t < 0.5 else lerp(c2, c3, (t - 0.5) * 2)


def gradient_img(w, h, fn):
    img = Image.new('RGBA', (w, h))
    px = img.load()
    for y in range(h):
        for x in range(w):
            px[x, y] = fn(x / (w - 1), y / (h - 1))
    return img


def rounded_mask(w, h, box, r):
    m = Image.new('L', (w, h), 0)
    ImageDraw.Draw(m).rounded_rectangle(box, r, fill=255)
    return m


def background(S):
    def f(u, v):
        d = math.hypot(u - 0.3, v - 0.25)
        base = lerp((26, 18, 64), (7, 8, 18), min(1, d * 1.2))
        glow = max(0.0, 1 - math.hypot(u - 0.75, v - 0.8) * 1.6)
        c = lerp(base, (90, 30, 110), glow * 0.55)
        return c + (255,)
    return gradient_img(S, S, f)


def front_picture(w, h):
    """Mountains under a glowing sun – the photo on the front card."""
    def sky(u, v):
        return lerp((40, 30, 110), (255, 150, 140), min(1, v * 1.25)) + (255,)
    img = gradient_img(w, h, sky)
    d = ImageDraw.Draw(img)
    # sun + glow
    sun = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    sd = ImageDraw.Draw(sun)
    cx, cy, r = w * 0.64, h * 0.42, w * 0.15
    sd.ellipse((cx - r * 2.2, cy - r * 2.2, cx + r * 2.2, cy + r * 2.2), fill=(255, 200, 150, 110))
    sun = sun.filter(ImageFilter.GaussianBlur(w * 0.06))
    img.alpha_composite(sun)
    d = ImageDraw.Draw(img)
    d.ellipse((cx - r, cy - r, cx + r, cy + r), fill=(255, 240, 215, 255))
    # mountain layers
    layers = [((150, 90, 160), 0.62, 0.22, 2.0), ((80, 50, 120), 0.74, 0.2, 2.8), ((22, 18, 50), 0.88, 0.16, 3.6)]
    for col, base, amp, fr in layers:
        pts = [(0, h)]
        for i in range(0, 101):
            x = w * i / 100
            yv = base - amp * (0.5 + 0.5 * math.sin(i / 100 * math.pi * fr + base * 9) * math.cos(i / 100 * 5.3 + fr))
            pts.append((x, h * yv))
        pts.append((w, h))
        d.polygon(pts, fill=col + (255,))
    return img


def foreground(S):
    img = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    # card geometry (inside the adaptive safe zone ~ 66% of 108dp)
    cw, ch = S * 0.40, S * 0.48
    r = S * 0.06
    offsets = [(-0.105, -0.095, 0.30), (-0.05, -0.045, 0.6), (0.02, 0.025, 1.0)]
    for i, (ox, oy, a) in enumerate(offsets):
        x0 = S * 0.5 - cw / 2 + S * ox
        y0 = S * 0.5 - ch / 2 + S * oy
        box = (int(x0), int(y0), int(x0 + cw), int(y0 + ch))
        if i < 2:
            layer = Image.new('RGBA', (S, S), (0, 0, 0, 0))
            col = grad3(0.0 if i == 0 else 0.5)
            ImageDraw.Draw(layer).rounded_rectangle(box, r, fill=col + (int(70 * a + 25),), outline=col + (int(255 * a),), width=int(S * 0.012))
            img.alpha_composite(layer)
        else:
            # drop shadow
            sh = Image.new('RGBA', (S, S), (0, 0, 0, 0))
            ImageDraw.Draw(sh).rounded_rectangle((box[0] + S * 0.01, box[1] + S * 0.03, box[2] + S * 0.01, box[3] + S * 0.03), r, fill=(0, 0, 0, 150))
            img.alpha_composite(sh.filter(ImageFilter.GaussianBlur(S * 0.025)))
            # gradient frame
            frame = gradient_img(box[2] - box[0], box[3] - box[1], lambda u, v: grad3((u + v) / 2) + (255,))
            fm = rounded_mask(frame.width, frame.height, (0, 0, frame.width - 1, frame.height - 1), r)
            img.paste(frame, box[:2], fm)
            inset = int(S * 0.016)
            pic = front_picture(frame.width - inset * 2, frame.height - inset * 2)
            pm = rounded_mask(pic.width, pic.height, (0, 0, pic.width - 1, pic.height - 1), r - inset)
            img.paste(pic, (box[0] + inset, box[1] + inset), pm)
    # sparkle
    sp = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(sp)
    cx, cy, L = S * 0.71, S * 0.27, S * 0.055
    d.polygon([(cx, cy - L), (cx + L * 0.22, cy - L * 0.22), (cx + L, cy), (cx + L * 0.22, cy + L * 0.22), (cx, cy + L), (cx - L * 0.22, cy + L * 0.22), (cx - L, cy), (cx - L * 0.22, cy - L * 0.22)], fill=(255, 255, 255, 255))
    glow = sp.filter(ImageFilter.GaussianBlur(S * 0.015))
    img.alpha_composite(glow)
    img.alpha_composite(sp)
    return img


def main():
    base = 432
    S = base * SS
    bg = background(S // 4).resize((S, S), Image.LANCZOS)
    fg = foreground(S)
    full = bg.copy()
    full.alpha_composite(fg)
    sizes = {'mdpi': 1, 'hdpi': 1.5, 'xhdpi': 2, 'xxhdpi': 3, 'xxxhdpi': 4}
    for name, k in sizes.items():
        d = os.path.join(RES, 'mipmap-' + name)
        os.makedirs(d, exist_ok=True)
        a = int(108 * k)
        bg.resize((a, a), Image.LANCZOS).save(os.path.join(d, 'ic_launcher_background.png'))
        fg.resize((a, a), Image.LANCZOS).save(os.path.join(d, 'ic_launcher_foreground.png'))
        # legacy: full square with rounded corners (crop the central 72dp of 108dp)
        l = int(48 * k)
        crop = full.crop((S * 18 // 108, S * 18 // 108, S * 90 // 108, S * 90 // 108)).resize((l, l), Image.LANCZOS)
        m = rounded_mask(l, l, (0, 0, l - 1, l - 1), int(l * 0.22))
        out = Image.new('RGBA', (l, l), (0, 0, 0, 0)); out.paste(crop, (0, 0), m)
        out.save(os.path.join(d, 'ic_launcher.png'))
        mr = Image.new('L', (l, l), 0); ImageDraw.Draw(mr).ellipse((0, 0, l - 1, l - 1), fill=255)
        outr = Image.new('RGBA', (l, l), (0, 0, 0, 0)); outr.paste(crop, (0, 0), mr)
        outr.save(os.path.join(d, 'ic_launcher_round.png'))
    any_dir = os.path.join(RES, 'mipmap-anydpi-v26')
    os.makedirs(any_dir, exist_ok=True)
    xml = '''<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@mipmap/ic_launcher_background" />
    <foreground android:drawable="@mipmap/ic_launcher_foreground" />
</adaptive-icon>
'''
    for n in ('ic_launcher.xml', 'ic_launcher_round.xml'):
        open(os.path.join(any_dir, n), 'w').write(xml)
    store = os.path.join(ROOT, 'store')
    os.makedirs(store, exist_ok=True)
    full.crop((S * 9 // 108, S * 9 // 108, S * 99 // 108, S * 99 // 108)).resize((512, 512), Image.LANCZOS).convert('RGB').save(os.path.join(store, 'icon-512.png'))
    # wallpaper picker thumbnail
    thumb = background(160).resize((480, 480), Image.LANCZOS)
    thumb.alpha_composite(foreground(480 * 2).resize((480, 480), Image.LANCZOS))
    os.makedirs(os.path.join(RES, 'drawable-nodpi'), exist_ok=True)
    thumb.convert('RGB').save(os.path.join(RES, 'drawable-nodpi', 'wallpaper_thumb.png'))
    print('icons written')


if __name__ == '__main__':
    main()
