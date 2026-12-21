"""스토어 등록 이미지 생성: 스크린샷 6장(1080x1920), 대표 이미지(1024x500), 아이콘(512x512).
사용: python3 scripts/store_assets.py <원본 화면 폴더> <글꼴 폴더> <출력 폴더>"""
import sys, os
from PIL import Image, ImageDraw, ImageFont, ImageFilter

raw, fonts, out = sys.argv[1:4]
B = os.path.join(fonts, "NotoSansKR-800.ttf")
M = os.path.join(fonts, "NotoSansKR-500.ttf")
os.makedirs(os.path.join(out, "screenshots"), exist_ok=True)

def gradient(w, h, top, bottom):
    im = Image.new("RGB", (w, h))
    d = ImageDraw.Draw(im)
    for y in range(h):
        t = y / max(1, h - 1)
        d.line([(0, y), (w, y)], fill=tuple(int(top[i] + (bottom[i] - top[i]) * t) for i in range(3)))
    return im

def glow(im, xy, r, color, alpha):
    layer = Image.new("RGBA", im.size, (0, 0, 0, 0))
    ImageDraw.Draw(layer).ellipse((xy[0]-r, xy[1]-r, xy[0]+r, xy[1]+r), fill=color + (alpha,))
    layer = layer.filter(ImageFilter.GaussianBlur(r // 2))
    return Image.alpha_composite(im.convert("RGBA"), layer)

def centered(d, y, text, font, fill):
    w = d.textlength(text, font=font)
    d.text(((1080 - w) / 2, y), text, font=font, fill=fill)

SHOTS = [
    ("원터치로 가장 빠른 서버에", "빠른 국가만 골라 자동으로 연결해요"),
    ("연결 상태를 한눈에", "연결 시간 · 속도 · 핑을 실시간으로"),
    ("빠른 국가만 모았어요", "속도순 · 핑순 정렬, 서버 직접 선택"),
    ("응답하는 서버를 자동으로", "연결 전에 휴대폰에서 서버 응답을 확인해요"),
    ("필요한 설정만 간단하게", "자동 연결 · 끊김 시 재연결 · 앱별 제외"),
    ("회원가입 없이 바로 사용", "이름·연락처 같은 개인정보를 수집하지 않아요"),
]
for i, (title, sub) in enumerate(SHOTS, 1):
    bg = gradient(1080, 1920, (24, 22, 92), (8, 9, 36))
    bg = glow(bg, (200, 140), 260, (123, 77, 255), 90)
    bg = glow(bg, (900, 260), 240, (61, 107, 255), 80)
    d = ImageDraw.Draw(bg)
    centered(d, 92, title, ImageFont.truetype(B, 76), (242, 243, 255))
    centered(d, 200, sub, ImageFont.truetype(M, 40), (176, 184, 235))
    shot = Image.open(os.path.join(raw, f"{i:02d}.png")).convert("RGB")
    h = 1920 - 300 - 40
    w = int(shot.width * h / shot.height)
    shot = shot.resize((w, h), Image.LANCZOS)
    x = (1080 - w) // 2
    y = 300
    # 휴대폰 화면 느낌의 둥근 모서리 + 테두리
    mask = Image.new("L", (w, h), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, w - 1, h - 1), radius=56, fill=255)
    frame = Image.new("RGBA", (w + 16, h + 16), (0, 0, 0, 0))
    ImageDraw.Draw(frame).rounded_rectangle((0, 0, w + 15, h + 15), radius=64, fill=(90, 98, 200, 255))
    bg = bg.convert("RGBA")
    bg.alpha_composite(frame, (x - 8, y - 8))
    bg.paste(shot, (x, y), mask)
    bg.convert("RGB").save(os.path.join(out, "screenshots", f"{i:02d}.png"))

# 대표 이미지 1024x500
fg = gradient(1024, 500, (28, 24, 110), (10, 10, 40))
fg = glow(fg, (250, 250), 230, (123, 77, 255), 110)
fg = glow(fg, (800, 120), 200, (61, 107, 255), 90)
icon = Image.open(os.path.join(raw, "icon-full.png")).convert("RGBA").resize((300, 300), Image.LANCZOS)
m = Image.new("L", (300, 300), 0); ImageDraw.Draw(m).rounded_rectangle((0, 0, 299, 299), radius=70, fill=255)
fg = fg.convert("RGBA"); fg.paste(icon, (90, 100), m)
d = ImageDraw.Draw(fg)
d.text((440, 130), "번개 VPN", font=ImageFont.truetype(B, 96), fill=(242, 243, 255))
d.text((444, 270), "빠른 국가만 골라 원터치로 연결", font=ImageFont.truetype(M, 38), fill=(176, 184, 235))
d.text((444, 325), "회원가입 없이 바로 연결", font=ImageFont.truetype(M, 38), fill=(255, 200, 61))
fg.convert("RGB").save(os.path.join(out, "feature-1024x500.png"))

# 아이콘 512x512 (스토어가 모서리를 둥글게 처리하므로 꽉 채운 정사각형)
Image.open(os.path.join(raw, "icon-full.png")).convert("RGB").resize((512, 512), Image.LANCZOS).save(os.path.join(out, "icon-512.png"))
print("ok")
