"""Run: python3 scripts/make-frost-patterns.py <out dir> <count>; the app uses
res/drawable-nodpi/ny_frost_00..19.webp (copied with the ny_ prefix).

Frost for the New Year decor, as on a frozen window: a soft white bloom
creeping in from a card's edges and corners (two to four, each its own
place, size, stretch and density) and a sprinkle of tiny crystals where it
is thickest. No patterns drawn in it. White on transparent (only alpha
matters; the app tints it). Deterministic: variant k is always the same."""
import math, random, sys
from PIL import Image, ImageChops, ImageDraw, ImageFilter

W, H = 768, 320


def frost(k):
    rnd = random.Random(1000 + k * 7919)
    out = Image.new("L", (W, H), 0)
    spots = []
    for _ in range(rnd.randint(2, 4)):
        if rnd.random() < 0.55:
            fx, fy = rnd.choice([0, 1]), rnd.choice([0, 1])
        elif rnd.random() < 0.5:
            fx, fy = rnd.uniform(0.15, 0.85), rnd.choice([0, 1])
        else:
            fx, fy = rnd.choice([0, 1]), rnd.uniform(0.2, 0.8)
        cx, cy = fx * W, fy * H
        rx = W * rnd.uniform(0.1, 0.24)
        ry = rx * rnd.uniform(0.5, 1.05)
        density = rnd.uniform(0.35, 0.65)
        # A bloom: a radial fall-off, a little uneven at its rim.
        bloom = Image.new("L", (W, H), 0)
        px = bloom.load()
        x0, x1 = int(max(0, cx - rx * 1.3)), int(min(W, cx + rx * 1.3))
        y0, y1 = int(max(0, cy - ry * 1.3)), int(min(H, cy + ry * 1.3))
        wob = [rnd.uniform(0.85, 1.15) for _ in range(12)]
        for y in range(y0, y1):
            for x in range(x0, x1):
                dx, dy = (x - cx) / rx, (y - cy) / ry
                a = math.atan2(dy, dx)
                edge = wob[int((a + math.pi) / (2 * math.pi) * 12) % 12]
                d = math.hypot(dx, dy) / edge
                if d < 1:
                    v = (1 - d) ** 1.6
                    px[x, y] = int(255 * density * v)
        bloom = bloom.filter(ImageFilter.GaussianBlur(6))
        out = ImageChops.lighter(out, bloom)
        spots.append((cx, cy, rx, ry))
    # Tiny crystals where the frost is.
    d = ImageDraw.Draw(out)
    for _ in range(rnd.randint(14, 28)):
        cx, cy, rx, ry = rnd.choice(spots)
        a = rnd.uniform(0, math.tau)
        r = rnd.uniform(0.1, 0.75)
        x, y = cx + math.cos(a) * rx * r, cy + math.sin(a) * ry * r
        s = rnd.uniform(0.7, 1.6)
        d.ellipse([x - s, y - s, x + s, y + s], fill=rnd.randint(150, 240))
    img = Image.new("RGBA", (W, H), (255, 255, 255, 0))
    img.putalpha(out)
    return img


if __name__ == "__main__":
    out_dir, count = sys.argv[1], int(sys.argv[2])
    for k in range(count):
        frost(k).save(f"{out_dir}/ny_frost_{k:02d}.webp", "WEBP", quality=90, method=6)
