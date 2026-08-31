"""Render dark-mode course color scheme comparison using actual COURSE_COLORS."""
import colorsys
from PIL import Image, ImageDraw, ImageFont

# ── 28 base course colors from MainActivity.kt ──────────────────────────
COURSE_COLORS = [
    (130, 173, 247), (237, 184, 119), (120, 225, 208), (104, 154, 205),
    (232, 138, 117), (231, 121, 151), (118, 181, 238), (184, 167, 246),
    (205, 142, 190), (132, 176, 212), (222, 174, 104), (125, 190, 151),
    (196, 143, 137), (151, 170, 218), (222, 142, 125), (164, 142, 205),
    (111, 183, 198), (211, 157, 116), (145, 193, 151), (191, 151, 210),
    (120, 171, 207), (222, 158, 143), (156, 190, 126), (202, 141, 167),
    (137, 161, 207), (213, 181, 117), (132, 193, 184), (185, 153, 210),
]

COURSE_NAMES = [
    "高等数学 A", "人工智能通识", "大学英语", "大学化学",
    "程序设计基础", "体育", "计算机导论", "线性代数",
]
ROOMS = ["5N201", "5S416", "北校12-310", "E308", "N104", "S514", "图信413", "W205"]
TEACHERS = ["张老师", "高老师", "王老师", "陈老师", "陈老师", "孟老师", "李老师", "高老师"]

# ── Color derivation ────────────────────────────────────────────────────

def rgb_to_hsv(r, g, b):
    return colorsys.rgb_to_hsv(r / 255.0, g / 255.0, b / 255.0)

def hsv_to_rgb(h, s, v):
    r, g, b = colorsys.hsv_to_rgb(h, s, v)
    return (int(r * 255), int(g * 255), int(b * 255))

def lighten_toward_white(r, g, b, factor=0.84):
    return (
        int(r + (255 - r) * factor),
        int(g + (255 - g) * factor),
        int(b + (255 - b) * factor),
    )

def darken_toward_black(r, g, b, factor=0.40):
    """Deep jewel: keep 40% of original, rest toward black."""
    return (int(r * factor), int(g * factor), int(b * factor))

def brighten_for_dark(r, g, b):
    """Vivid: boost value, slightly reduce saturation."""
    h, s, v = rgb_to_hsv(r, g, b)
    new_v = min(1.0, v * 1.10 + 0.12)
    new_s = max(0.40, s * 0.85)
    return hsv_to_rgb(h, new_s, new_v)

def mute_for_dark(r, g, b):
    """Muted: low saturation, medium-dark value."""
    h, s, v = rgb_to_hsv(r, g, b)
    new_s = s * 0.40
    new_v = 0.35 + v * 0.18
    return hsv_to_rgb(h, new_s, new_v)

# ── Font ────────────────────────────────────────────────────────────────

def load_font(size):
    for path in [
        "C:/Windows/Fonts/msyh.ttc",
        "C:/Windows/Fonts/simhei.ttf",
        "C:/Windows/Fonts/arial.ttf",
    ]:
        try:
            return ImageFont.truetype(path, size)
        except Exception:
            continue
    return ImageFont.load_default()

# ── Drawing ─────────────────────────────────────────────────────────────

def draw_card(draw, x, y, w, h, fill, text, sub, font_name, font_sub,
              text_color, sub_color, radius=14, outline=None):
    draw.rounded_rectangle((x, y, x + w, y + h), radius=radius, fill=fill, outline=outline)
    draw.text((x + 14, y + 14), text, fill=text_color, font=font_name)
    name_h = font_name.size if isinstance(font_name.size, int) else font_name.size[1]
    draw.text((x + 14, y + 16 + name_h + 4), sub, fill=sub_color, font=font_sub)

# ── Render comparison ───────────────────────────────────────────────────

def render():
    font_name = load_font(22)
    font_sub = load_font(15)
    font_label = load_font(20)
    font_hex = load_font(13)

    card_w, card_h = 230, 100
    gap = 18
    cols = 4
    row_gap = 50  # space between rows

    rows = [
        ("Light Mode (当前浅色)", lighten_toward_white,
         (42, 52, 68), (102, 111, 133), (238, 242, 250)),
        ("Deep Jewel 深邃宝石", darken_toward_black,
         (245, 245, 250), (180, 180, 190), (0, 0, 0)),
        ("Vivid Bright 鲜明亮色", brighten_for_dark,
         (255, 255, 255), (210, 210, 220), (0, 0, 0)),
        ("Muted Pastel 柔和灰调", mute_for_dark,
         (245, 245, 250), (175, 175, 185), (0, 0, 0)),
    ]

    section_w = cols * card_w + (cols - 1) * gap
    px = 50  # padding x
    py_top = 50
    row_h_total = card_h + 36  # card + hex label space

    img_w = px * 2 + section_w
    img_h = py_top + len(rows) * row_h_total + (len(rows) - 1) * row_gap + 60

    img = Image.new("RGB", (img_w, img_h), (14, 14, 18))
    draw = ImageDraw.Draw(img)

    for row_idx, (label, transform, text_col, sub_col, bg) in enumerate(rows):
        y_start = py_top + row_idx * (row_h_total + row_gap)

        # Section divider line
        if row_idx > 0:
            draw.line((px, y_start - row_gap // 2, img_w - px, y_start - row_gap // 2),
                       fill=(40, 40, 50), width=1)

        # Row label
        draw.text((px, y_start), label, fill=(210, 210, 220), font=font_label)
        y_cards = y_start + 34

        for i in range(min(8, len(COURSE_COLORS))):
            r, g, b = COURSE_COLORS[i]
            fill = transform(r, g, b)
            col = i % cols
            rx = px + col * (card_w + gap)
            ry = y_cards

            outline = None
            if row_idx == 3:  # muted gets subtle border
                outline = (55, 55, 65)

            draw_card(draw, rx, ry, card_w, card_h, fill,
                      COURSE_NAMES[i], f"{ROOMS[i]}  {TEACHERS[i]}",
                      font_name, font_sub, text_col, sub_col, outline=outline)

            hex_str = f"#{fill[0]:02X}{fill[1]:02X}{fill[2]:02X}"
            draw.text((rx + 14, ry + card_h + 8), hex_str,
                      fill=(100, 100, 115), font=font_hex)

    draw.text((px, img_h - 28),
              "Apple Dark BG: #000000  |  8 cards shown, 28 colors total",
              fill=(80, 80, 95), font=font_hex)

    out = "D:/project/WeSDAU/docs/dark-course-colors-comparison.png"
    img.save(out, "PNG")
    print(f"Saved: {out}")

    # ── Individual scheme images ────────────────────────────────────────
    for row_idx, (label, transform, text_col, sub_col, bg) in enumerate(rows[1:], 1):
        s_w = px * 2 + section_w
        s_h = row_h_total + 80
        s_img = Image.new("RGB", (s_w, s_h), (0, 0, 0))
        s_draw = ImageDraw.Draw(s_img)
        s_draw.text((px, 20), label, fill=(210, 210, 220), font=font_label)
        y_cards = 54

        for i in range(min(8, len(COURSE_COLORS))):
            r, g, b = COURSE_COLORS[i]
            fill = transform(r, g, b)
            col = i % cols
            rx = px + col * (card_w + gap)
            outline = (50, 50, 60) if row_idx == 3 else None
            draw_card(s_draw, rx, y_cards, card_w, card_h, fill,
                      COURSE_NAMES[i], f"{ROOMS[i]}  {TEACHERS[i]}",
                      font_name, font_sub, text_col, sub_col, outline=outline)
            hex_str = f"#{fill[0]:02X}{fill[1]:02X}{fill[2]:02X}"
            s_draw.text((rx + 14, y_cards + card_h + 8), hex_str,
                        fill=(100, 100, 115), font=font_hex)

        names = {1: "deep-jewel", 2: "vivid-bright", 3: "muted-pastel"}
        s_out = f"D:/project/WeSDAU/docs/dark-course-{names[row_idx]}.png"
        s_img.save(s_out, "PNG")
        print(f"Saved: {s_out}")

    # ── Print color table for reference ─────────────────────────────────
    print("\n=== Color Token Table ===")
    print(f"{'#':>2}  {'Base':>10}  {'Deep Jewel':>12}  {'Vivid':>12}  {'Muted':>12}")
    for i in range(8):
        r, g, b = COURSE_COLORS[i]
        base = f"#{r:02X}{g:02X}{b:02X}"
        d = darken_toward_black(r, g, b)
        v = brighten_for_dark(r, g, b)
        m = mute_for_dark(r, g, b)
        print(f"{i+1:>2}  {base:>10}  #{d[0]:02X}{d[1]:02X}{d[2]:02X}     #{v[0]:02X}{v[1]:02X}{v[2]:02X}     #{m[0]:02X}{m[1]:02X}{m[2]:02X}")


if __name__ == "__main__":
    render()
