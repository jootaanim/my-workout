#!/usr/bin/env python3
"""초간단운동달력 Play Store 기능 그래픽 (1024x500) 생성 — PIL."""
import os
from PIL import Image, ImageDraw, ImageFont, ImageFilter

OUT = "/workspace/downloads/workout-calendar-store-v1.0.0/feature-graphic-1024x500.png"
ICON = "/workspace/downloads/workout-calendar-store-v1.0.0/icon-512.png"
FONT = "/usr/share/fonts/pickle-hwp/NotoSansCJKkr-Regular.otf"
if not os.path.exists(FONT):
    FONT = "/usr/share/fonts/pickle-hwp/NotoSansCJKkr-Regular.ttf"
W, H = 1024, 500
BLUE = (49, 130, 246)
BLUE_DEEP = (27, 100, 218)
BLUE_SOFT = (232, 243, 255)
TEXT = (25, 31, 40)
SUB = (78, 89, 104)
LINE = (229, 232, 235)
GROUND = (242, 244, 246)


def font(sz):
    return ImageFont.truetype(FONT, sz)


def text(draw, xy, s, size, fill, bold=0, anchor="la", spacing=8):
    f = font(size)
    if "\n" in s:
        y = xy[1]
        for line in s.split("\n"):
            draw.text((xy[0], y), line, font=f, fill=fill, anchor=anchor, stroke_width=bold, stroke_fill=fill)
            y += size + spacing
    else:
        draw.text(xy, s, font=f, fill=fill, anchor=anchor, stroke_width=bold, stroke_fill=fill)


def rounded(draw, box, r, fill, outline=None, width=1):
    draw.rounded_rectangle(box, radius=r, fill=fill, outline=outline, width=width)


img = Image.new("RGB", (W, H), (244, 248, 255))
px = img.load()
for y in range(H):
    for x in range(W):
        t = (x / W) * 0.75 + (y / H) * 0.25
        r = int(244 + (232 - 244) * t)
        g = int(248 + (243 - 248) * t)
        b = int(255 + (255 - 255) * t)
        px[x, y] = (r, g, b)

overlay = Image.new("RGBA", (W, H), (0, 0, 0, 0))
od = ImageDraw.Draw(overlay)
od.ellipse([620, -150, 1120, 350], fill=(49, 130, 246, 30))
od.ellipse([-140, 340, 260, 740], fill=(49, 130, 246, 18))
img = Image.alpha_composite(img.convert("RGBA"), overlay).convert("RGB")
d = ImageDraw.Draw(img)

# 앱 아이콘
icon = Image.open(ICON).resize((116, 116), Image.LANCZOS)
mask = Image.new("L", (116, 116), 0)
ImageDraw.Draw(mask).rounded_rectangle([0, 0, 115, 115], radius=28, fill=255)
img.paste(icon, (56, 50), mask)
d = ImageDraw.Draw(img)

text(d, (56, 196), "초간단운동달력", 64, TEXT, bold=2)
text(d, (60, 286), "날짜를 누르고 운동 기록, 그래프로 변화 확인\n인증샷 카드로 공유까지", 25, SUB, bold=0, spacing=10)

# 기능 칩
def chip(x, label, bg, fg, outline=None):
    w = font(17).getlength(label) + 34
    rounded(d, [x, 404, x + w, 446], 21, bg, outline=outline, width=2)
    text(d, (x + w / 2, 425), label, 17, fg, bold=1, anchor="mm")
    return x + w + 8

cx = 58
cx = chip(cx, "토스 스타일 UI", BLUE_SOFT, BLUE_DEEP, outline=(191, 219, 254))
cx = chip(cx, "운동 알림", (255, 255, 255), SUB, outline=LINE)
cx = chip(cx, "10개 언어", (255, 255, 255), SUB, outline=LINE)

# ───────── 오른쪽 폰 목업 ─────────
px0, py0, px1, py1 = 700, 34, 976, 500
shadow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
sd = ImageDraw.Draw(shadow)
sd.rounded_rectangle([px0 - 4, py0 + 10, px1 + 4, py1 + 10], radius=40, fill=(25, 31, 40, 40))
shadow = shadow.filter(ImageFilter.GaussianBlur(18))
img = Image.alpha_composite(img.convert("RGBA"), shadow).convert("RGB")
d = ImageDraw.Draw(img)
rounded(d, [px0, py0, px1, py1], 38, GROUND, outline=LINE, width=2)
rounded(d, [px0 + 8, py0 + 8, px1 - 8, py1 - 8], 31, GROUND)

# 헤더
text(d, (px0 + 22, py0 + 24), "12", 44, TEXT, bold=2)
text(d, (px0 + 84, py0 + 30), "2026 · 12월", 13, TEXT, bold=1)
text(d, (px0 + 84, py0 + 50), "운동 달력", 11, (139, 149, 161), bold=0)
rounded(d, [px1 - 88, py0 + 28, px1 - 48, py0 + 54], 13, (255, 255, 255))
text(d, (px1 - 68, py0 + 41), "오늘", 11, TEXT, bold=1, anchor="mm")

# 달력 카드
rounded(d, [px0 + 14, py0 + 78, px1 - 14, py0 + 322], 20, (255, 255, 255))
gx0 = px0 + 26
gw = (px1 - 14 - (px0 + 26)) / 7.0
for i, lab in enumerate(["일", "월", "화", "수", "목", "금", "토"]):
    col = (240, 68, 82) if i == 0 else ((49, 130, 246) if i == 6 else (107, 118, 132))
    text(d, (gx0 + gw * i + gw / 2, py0 + 92), lab, 9, col, bold=1, anchor="mm")

# 12월 1일 = 화요일
marked = {1: [(227, 244, 236), (30, 158, 106)], 2: [(227, 244, 236), (30, 158, 106)],
          5: [(255, 232, 227), (232, 85, 61)], 7: [(227, 244, 236), (30, 158, 106)],
          9: [(227, 244, 236), (30, 158, 106)], 11: [(227, 244, 236), (30, 158, 106)],
          13: [(228, 238, 250), (59, 111, 212)], 18: [(255, 240, 214), (224, 148, 11)],
          21: [(227, 244, 236), (30, 158, 106)], 24: [(255, 232, 227), (232, 85, 61)],
          26: [(255, 232, 227), (232, 85, 61)], 27: [None, None]}
start = 2  # 일요일 시작 그리드에서 12/1 위치
for day in range(1, 32):
    idx = start + day - 1
    row, col = idx // 7, idx % 7
    cx0 = gx0 + gw * col + 2
    cy0 = py0 + 104 + row * 40
    cellw, cellh = gw - 4, 37
    is_today = day == 27
    if day in marked:
        bg = marked[day][0]
        if bg is not None:
            rounded(d, [cx0, cy0, cx0 + cellw, cy0 + cellh], 9, bg)
    dc = (255, 255, 255) if is_today else ((49, 130, 246) if col == 6 else ((240, 68, 82) if col == 0 else TEXT))
    if is_today:
        d.ellipse([cx0 + cellw / 2 - 9, cy0 + 3, cx0 + cellw / 2 + 9, cy0 + 21], fill=BLUE)
    text(d, (cx0 + cellw / 2, cy0 + 12), str(day), 11, dc, bold=1 if is_today else 0, anchor="mm")
    if day in marked and marked[day][1] is not None:
        d.ellipse([cx0 + cellw / 2 - 5, cy0 + 24, cx0 + cellw / 2 + 5, cy0 + 34], fill=marked[day][1])

# 요약 카드
rounded(d, [px0 + 14, py0 + 334, px1 - 14, py0 + 448], 20, (255, 255, 255))
text(d, (px0 + 28, py0 + 346), "12월 운동 기록", 12, TEXT, bold=1)
text(d, (px1 - 28, py0 + 346), "12일 완료", 11, TEXT, bold=1, anchor="ra")
pill_colors = [((255, 232, 227), (232, 85, 61)), ((227, 244, 236), (30, 158, 106)),
               ((228, 238, 250), (59, 111, 212)), ((255, 240, 214), (224, 148, 11))]
names = ["철봉", "필라테스", "러닝", "걷기"]
counts = ["2회", "7회", "2회", "1회"]
for i in range(4):
    bx = px0 + 26 + i * 57
    bg, ac = pill_colors[i]
    rounded(d, [bx, py0 + 372, bx + 50, py0 + 436], 12, bg)
    rounded(d, [bx + 13, py0 + 380, bx + 37, py0 + 404], 8, ac)
    # 이름·횟수 자리 (작은 막대 두 줄)
    rounded(d, [bx + 12, py0 + 412, bx + 38, py0 + 417], 2, (120, 128, 140))
    rounded(d, [bx + 14, py0 + 422, bx + 36, py0 + 427], 2, ac)

os.makedirs(os.path.dirname(OUT), exist_ok=True)
img.save(OUT)
print("saved", OUT, img.size)
