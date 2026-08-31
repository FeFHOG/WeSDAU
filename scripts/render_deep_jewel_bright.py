"""Compare original Deep Jewel vs brighter variants."""
import colorsys
from PIL import Image, ImageDraw, ImageFont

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


def rgb_to_hsv(r, g, b):
    return colorsys.rgb_to_hsv(r / 255.0, g / 255.0, b / 255.0)

def hsv_to_rgb(h, s, v):
    r, g, b = colorsys.hsv_to_rgb(h, s, v)
    return (int(r * 255), int(g * 255), int(b * 255))


def deep_jewel_original(r, g, b):
    """Original: keep 40% toward black."""
    return (int(r * 0.40), int(g * 0.40), int(b * 0.40))


def deep_jewel_bright_a(r, g, b):
    """Brighter A: keep 55% + slight value boost."""
    base = (int(r * 0.55), int(g * 0.55), int(b * 0.55))
    h, s, v = rgb_to_hsv(*base)
    new_v = min(1.0, v * 1.12 + 0.05)
    new_s = max(0.30, s * 0.90)
    return hsv_to_rgb(h, new_s, new_v)


def deep_jewel_bright_b(r, g, b):
    """Brighter B: keep 50% + moderate value boost."""
    base = (int(r * 0.50), int(g * 0.50), int(b * 0.50))
    h, s, v = rgb_to_hsv(*base)
    new_v = min(1.0, v * 1.18 + 0.08)
    new_s = max(0.35, s * 0.88)
    return hsv_to_rgb(h, new_s, new_v)


def deep_jewel_bright_c(r, g, b):
    """Brighter C: HSV approach — darken value to ~0.55, keep saturation rich."""
    h, s, v = rgb_to_hsv(r, g, b)
    new_v = 0.45 + v * 0.20
    new_s = s * 0.75
    return hsv_to_rgb(h, new_s, new_v)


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


def draw_card(draw, x, y, w, h, fill, text, sub, font_name, font_sub,
              text_color, sub_color, radius=14, outline=None):
    draw.rounded_rectangle((x, y, x + w, y + h), radius=radius, fill=fill, outline=outline)
    draw.text((x + 14, y + 14), text, fill=text_color, font=font_name)
    name_h = font_name.size if isinstance(font_name.size, int) else font_name.size[1]
    draw.text((x + 14, y + 16 + name_h + 4), sub, fill=sub_color, font=font_sub)


def render():
    font_name = load_font(22)
    font_sub = load_font(15)
    font_label = load_font(20)
    font_hex = load_font(13)

    card_w, card_h = 230, 100
    gap = 18
    cols = 4

    schemes = [
        ("Deep Jewel 原始 (factor=0.40)", deep_jewel_original,
         (245, 245, 250), (180, 180, 190)),
        ("Bright A (factor=0.55 + value boost)", deep_jewel_bright_a,
         (255, 255, 255), (200, 200, 210)),
        ("Bright B (factor=0.50 + moderate boost)", deep_jewel_bright_b,
         (255, 255, 255), (200, 200, 210)),
        ("Bright C (HSV value 0.45+0.20v)", deep_jewel_bright_c,
         (255, 255, 255), (200, 200, 210)),
    ]

    px = 50
    py_top = 50
    row_gap = 50
    row_h_total = card_h + 36

    section_w = cols * card_w + (cols - 1) * gap
    img_w = px * 2 + section_w
    img_h = py_top + len(schemes) * row_h_total + (len(schemes) - 1) * row_gap + 60

    img = Image.new("RGB", (img_w, img_h), (14, 14, 18))
    draw = ImageDraw.Draw(img)

    for row_idx, (label, transform, text_col, sub_col) in enumerate(schemes):
        y_start = py_top + row_idx * (row_h_total + row_gap)

        if row_idx > 0:
            draw.line((px, y_start - row_gap // 2, img_w - px, y_start - row_gap // 2),
                       fill=(40, 40, 50), width=1)

        draw.text((px, y_start), label, fill=(210, 210, 220), font=font_label)
        y_cards = y_start + 34

        for i in range(8):
            r, g, b = COURSE_COLORS[i]
            fill = transform(r, g, b)
            col = i % cols
            rx = px + col * (card_w + gap)
            ry = y_cards

            draw_card(draw, rx, ry, card_w, card_h, fill,
                      COURSE_NAMES[i], f"{ROOMS[i]}  {TEACHERS[i]}",
                      font_name, font_sub, text_col, sub_col)

            hex_str = f"#{fill[0]:02X}{fill[1]:02X}{fill[2]:02X}"
            draw.text((rx + 14, ry + card_h + 8), hex_str,
                      fill=(100, 100, 115), font=font_hex)

    draw.text((px, img_h - 28),
              "Apple Dark BG: #000000  |  Deep Jewel brightness comparison",
              fill=(80, 80, 95), font=font_hex)

    out = "D:/project/WeSDAU/docs/deep-jewel-brightness-comparison.png"
    img.save(out, "PNG")
    print(f"Saved: {out}")

    # Also save individual brighter versions
    for row_idx, (label, transform, text_col, sub_col) in enumerate(schemes[1:], 1):
        s_w = px * 2 + section_w
        s_h = row_h_total + 80
        s_img = Image.new("RGB", (s_w, s_h), (0, 0, 0))
        s_draw = ImageDraw.Draw(s_img)
        s_draw.text((px, 20), label, fill=(210, 210, 220), font=font_label)
        y_cards = 54
        for i in range(8):
            r, g, b = COURSE_COLORS[i]
            fill = transform(r, g, b)
            col = i % cols
            rx = px + col * (card_w + gap)
            draw_card(s_draw, rx, y_cards, card_w, card_h, fill,
                      COURSE_NAMES[i], f"{ROOMS[i]}  {TEACHERS[i]}",
                      font_name, font_sub, text_col, sub_col)
            hex_str = f"#{fill[0]:02X}{fill[1]:02X}{fill[2]:02X}"
            s_draw.text((rx + 14, y_cards + card_h + 8), hex_str,
                        fill=(100, 100, 115), font=font_hex)

        names = {1: "bright-a", 2: "bright-b", 3: "bright-c"}
        s_out = f"D:/project/WeSDAU/docs/deep-jewel-{names[row_idx]}.png"
        s_img.save(s_out, "PNG")
        print(f"Saved: {s_out}")

    # Print color table
    print("\n=== Deep Jewel Brightness Comparison ===")
    print(f"{'#':>2}  {'Base':>10}  {'Original':>12}  {'Bright A':>12}  {'Bright B':>12}  {'Bright C':>12}")
    for i in range(8):
        r, g, b = COURSE_COLORS[i]
        base = f"#{r:02X}{g:02X}{b:02X}"
        o = deep_jewel_original(r, g, b)
        a = deep_jewel_bright_a(r, g, b)
        bb = deep_jewel_bright_b(r, g, b)
        c = deep_jewel_bright_c(r, g, b)
        print(f"{i+1:>2}  {base:>10}  #{o[0]:02X}{o[1]:02X}{o[2]:02X}     "
              f"#{a[0]:02X}{a[1]:02X}{a[2]:02X}     #{bb[0]:02X}{bb[1]:02X}{bb[2]:02X}     "
              f"#{c[0]:02X}{c[1]:02X}{c[2]:02X}")


if __name__ == "__main__":
    render()
