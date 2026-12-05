#!/usr/bin/env python3
"""CurseForge art for Exofall, from the in-game captures (./gradlew runClient -PexofallShowcase).

    python3 tools/cf_art.py <capture dir> <out dir>

Writes:
  banner.png              840x210 description header (CurseForge description images must be < 850 px wide;
                          banner2 renders at 2x and halves, so the Minecraft-font title stays crisp)
  gallery/<shot>.jpg      1920x1080 gallery images (JPEG q92, a few hundred KB each)
  logo.gif / logo.png     400x400 project logo (CurseForge crops/resizes logos to 400x400): the Apex Mantis keyed
                          off the magenta backdrop, on a round badge like the in-jar logo; logo.png is a still frame
"""
import io, math, os, shutil, subprocess, sys, zipfile
from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
JAR = os.path.join(ROOT, ".gradle/repositories/ng_dummy_ng/net/minecraft/client/1.21.1/client-1.21.1-client-extra.jar")

# ---------------------------------------------------------------- Minecraft bitmap font
def _font():
    img = Image.open(io.BytesIO(zipfile.ZipFile(JAR).read("assets/minecraft/textures/font/ascii.png"))).convert("RGBA")
    glyphs = {}
    for code in range(32, 127):
        gx, gy = (code % 16) * 8, (code // 16) * 8
        g = img.crop((gx, gy, gx + 8, gy + 8))
        w = 0
        for x in range(8):
            if any(g.getpixel((x, y))[3] for y in range(8)):
                w = x + 1
        glyphs[chr(code)] = (g, 3 if code == 32 else w)
    return glyphs

FONT = None

def mc_text(text, scale, top, bottom, outline=(20, 16, 24), shadow=True):
    """Text in the Minecraft font, scaled, filled with a vertical top->bottom gradient, outlined, with a drop shadow."""
    global FONT
    FONT = FONT or _font()
    w = sum(FONT[c][1] + 1 for c in text)
    mask = Image.new("L", (w, 8))
    x = 0
    for c in text:
        g, gw = FONT[c]
        mask.paste(g.getchannel("A").crop((0, 0, max(gw, 1), 8)), (x, 0))
        x += gw + 1
    mask = mask.resize((w * scale, 8 * scale), Image.NEAREST)
    pad = scale * 2
    W, H = mask.width + pad * 2 + scale, mask.height + pad * 2 + scale
    out = Image.new("RGBA", (W, H))
    m = Image.new("L", (W, H))
    m.paste(mask, (pad, pad))
    if shadow:
        sh = Image.new("L", (W, H))
        sh.paste(m.filter(ImageFilter.MaxFilter(scale // 2 * 2 + 1)), (scale, scale))
        out.paste((0, 0, 0, 150), (0, 0), sh)
    ring = m.filter(ImageFilter.MaxFilter(max(3, scale // 3 * 2 + 1)))
    out.paste((*outline, 255), (0, 0), ring)
    grad = Image.new("RGBA", (W, H))
    for y in range(H):
        t = min(1, max(0, (y - pad) / max(1, mask.height)))
        grad.paste(tuple(round(top[i] + (bottom[i] - top[i]) * t) for i in range(3)) + (255,), (0, y, W, y + 1))
    out.paste(grad, (0, 0), m)
    return out

# ---------------------------------------------------------------- banner
def banner(shot, out, title="BROMAX'S EXOFALL", sub="Meteors  -  Bugs  -  Bosses", size=(1920, 480), focus=0.45):
    im = Image.open(shot).convert("RGB")
    W, H = size
    s = W / im.width
    im = im.resize((W, round(im.height * s)), Image.LANCZOS)
    top = max(0, min(im.height - H, round(im.height * focus - H / 2)))
    im = im.crop((0, top, W, top + H)).convert("RGBA")
    # darken toward the bottom-left so the title reads
    shade = Image.new("L", (W, H))
    for y in range(H):
        for x in range(0, W, 8):
            v = max(0, 1 - x / (W * 0.75)) * 0.55 + (y / H) * 0.35
            shade.paste(round(min(1, v) * 255), (x, y, x + 8, y + 1))
    im = Image.alpha_composite(im, Image.merge("RGBA", (*[Image.new("L", (W, H), 8)] * 3, shade)))
    t = mc_text(title, 11, (190, 255, 220), (60, 190, 150))
    st = mc_text(sub, 5, (240, 240, 240), (190, 190, 200))
    im.alpha_composite(t, (60, H - t.height - st.height - 40))
    im.alpha_composite(st, (66, H - st.height - 34))
    im.convert("RGB").save(out, optimize=True)

# ---------------------------------------------------------------- logo
def key_alpha(frame, key=None):
    """Alpha from "magenta-ness" (red and blue both above green), so the lit floor, the shaded walls and the shadow
    under the mob all key out; green/brown/black mantis pixels stay. Despills the pink fringe."""
    import numpy as np
    a = np.asarray(frame.convert("RGB")).astype(np.float32)
    r, g, b = a[..., 0], a[..., 1], a[..., 2]
    mag = np.minimum(r, b) - g                      # >0 for magenta/purple, <0 for green
    ratio = np.minimum(r, b) / (g + 4)              # brightness-independent: dark wall corners key out too
    alpha = 1 - np.clip((ratio - 1.2) / 0.45, 0, 1)
    spill = np.clip(mag, 0, None) * alpha
    a[..., 0] -= spill * 0.9
    a[..., 2] -= spill * 0.9
    out = np.dstack([np.clip(a, 0, 255), alpha * 255]).astype(np.uint8)
    return Image.fromarray(out, "RGBA")

def badge(size=400):
    """Round badge like the in-jar logo: a navy-violet night with stars (contrasts with the green mantis), a mint rim."""
    import random
    rnd = random.Random(7)
    img = Image.new("RGBA", (size, size))
    d = ImageDraw.Draw(img)
    c = size / 2
    for r in range(int(c), 0, -1):
        t = r / c
        col = (round(18 + 34 * (1 - t)), round(14 + 26 * (1 - t)), round(38 + 52 * (1 - t)), 255)   # navy-violet night, like the in-jar logo
        d.ellipse((c - r, c - r, c + r, c + r), fill=col)
    for _ in range(40):
        x, y = rnd.uniform(40, size - 40), rnd.uniform(40, size * 0.55)
        if (x - c) ** 2 + (y - c) ** 2 < (c - 30) ** 2:
            v = rnd.randint(150, 255)
            d.rectangle((x, y, x + 2, y + 2), fill=(v, v, min(255, v + 20), 255))
    mask = Image.new("L", (size, size))
    ImageDraw.Draw(mask).ellipse((6, 6, size - 6, size - 6), fill=255)
    ring = Image.new("RGBA", (size, size))
    ImageDraw.Draw(ring).ellipse((6, 6, size - 6, size - 6), outline=(110, 230, 180, 255), width=10)
    ImageDraw.Draw(ring).ellipse((14, 14, size - 14, size - 14), outline=(20, 50, 40, 255), width=4)
    return img, mask, ring

def logo(clip_dir, out_dir, crop, fps=15, size=400):
    """crop = (x, y, side) square in the 1920x1080 frame around the mantis."""
    frames = sorted(f for f in os.listdir(clip_dir) if f.endswith(".png"))
    times = {}
    for line in open(os.path.join(clip_dir, "times.txt")):
        i, t = line.split()
        times[int(i)] = int(t)
    first = Image.open(os.path.join(clip_dir, frames[0])).convert("RGB")
    key = first.getpixel((20, 20))
    base, mask, ring = badge(size)
    x0, y0, side = crop
    # resample to a fixed frame rate from the real frame timestamps
    end = max(times.values())
    picks = []
    t = 0
    idx = sorted(times)
    j = 0
    while t <= end:
        while j + 1 < len(idx) and times[idx[j + 1]] <= t:
            j += 1
        picks.append(idx[j])
        t += 1000 / fps
    tmp = os.path.join(out_dir, "logo_frames")
    shutil.rmtree(tmp, ignore_errors=True)
    os.makedirs(tmp)
    for n, i in enumerate(picks):
        f = Image.open(os.path.join(clip_dir, f"{i:05d}.png")).convert("RGB").crop((x0, y0, x0 + side, y0 + side))
        f = key_alpha(f, key).resize((size, size), Image.LANCZOS)
        img = base.copy()
        img.alpha_composite(f)
        img.putalpha(Image.composite(img.getchannel("A"), Image.new("L", (size, size)), mask))
        img.alpha_composite(ring)
        flat = Image.new("RGB", (size, size), (255, 255, 255))   # CurseForge shows logos on light and dark: white corners
        flat.paste(img, (0, 0), img)
        flat.save(os.path.join(tmp, f"{n:04d}.png"))
        if n == len(picks) // 5:
            flat.save(os.path.join(out_dir, "logo.png"))
    gif = os.path.join(out_dir, "logo.gif")
    pattern = os.path.join(tmp, "%04d.png")
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-framerate", str(fps), "-i", pattern, "-vf",
                    "split[a][b];[a]palettegen=max_colors=160:stats_mode=full[p];[b][p]paletteuse=dither=sierra2_4a",
                    "-loop", "0", gif], check=True)
    return gif

def gallery(cap, out_dir, names):
    os.makedirs(out_dir, exist_ok=True)
    for src, name in names:
        Image.open(os.path.join(cap, src)).convert("RGB").save(os.path.join(out_dir, name + ".jpg"), quality=92, optimize=True)

if __name__ == "__main__":
    print(__doc__)

def banner2(meteor_shot, meteor_box, mantis_frame, out, size=(1680, 420), title="BROMAX'S EXOFALL",
            sub="Meteors  -  Bugs  -  Bosses", final=(840, 210)):
    """Title on a violet night (left, like the logo), a meteor screenshot on the right with a feathered edge,
    and the keyed-out Apex Mantis standing in front of it. meteor_box = (x0, y0, x1, y1) in the screenshot."""
    import numpy as np
    W, H = size
    img = Image.new("RGBA", size)
    d = ImageDraw.Draw(img)
    for x in range(W):
        t = x / W
        d.line([(x, 0), (x, H)], fill=(round(16 + 22 * t), round(13 + 16 * t), round(34 + 34 * t), 255))
    import random
    rnd = random.Random(3)
    for _ in range(90):
        x, y = rnd.uniform(0, W * 0.6), rnd.uniform(0, H)
        v = rnd.randint(120, 230)
        d.rectangle((x, y, x + 2, y + 2), fill=(v, v, min(255, v + 25), 255))
    shot = Image.open(meteor_shot).convert("RGBA").crop(meteor_box)
    sw = round(shot.width * H / shot.height)
    shot = shot.resize((sw, H), Image.LANCZOS)
    feather = Image.new("L", shot.size, 255)
    fd = ImageDraw.Draw(feather)
    edge = min(360, sw // 2)
    for x in range(edge):
        fd.line([(x, 0), (x, H)], fill=round(255 * (x / edge) ** 1.6))
    shot.putalpha(feather)
    img.alpha_composite(shot, (W - sw, 0))
    m = key_alpha(Image.open(mantis_frame).convert("RGB"))
    bb = m.getchannel("A").point(lambda v: 255 if v > 40 else 0).getbbox()
    m = m.crop(bb)
    mh = round(H * 0.98)
    m = m.resize((round(m.width * mh / m.height), mh), Image.LANCZOS)
    # soft dark glow so the mantis separates from the meteor behind it
    glow = Image.new("RGBA", m.size, (0, 0, 0, 0))
    glow.putalpha(m.getchannel("A").filter(ImageFilter.GaussianBlur(14)).point(lambda v: min(255, v * 2) * 0.55))
    mx = W - sw + round(sw * 0.40) - m.width // 2
    img.alpha_composite(glow, (mx, H - mh))
    img.alpha_composite(m, (mx, H - mh))
    t = mc_text(title, 10, (190, 255, 220), (60, 190, 150))
    st = mc_text(sub, 5, (240, 240, 240), (190, 190, 200))
    ty = (H - t.height - st.height - 10) // 2
    img.alpha_composite(t, (70, ty))
    img.alpha_composite(st, (78, ty + t.height + 10))
    img = img.convert("RGB")
    if final: img = img.resize(final, Image.LANCZOS)
    img.save(out, optimize=True)
