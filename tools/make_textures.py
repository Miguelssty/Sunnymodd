#!/usr/bin/env python3
"""
Gera todas as texturas do mod Sunny (nenhum download necessario).
Uso:  python3 tools/make_textures.py
Requer: pip install pillow
Voce pode editar as cores / desenhos aqui e rodar de novo, ou abrir os PNGs
em src/main/resources/assets/sunny/textures e pintar por cima.
"""
import os
from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..",
                    "src", "main", "resources", "assets", "sunny")
ENT = os.path.join(ROOT, "textures", "entity")
ITM = os.path.join(ROOT, "textures", "item")
os.makedirs(ENT, exist_ok=True)
os.makedirs(ITM, exist_ok=True)

# ---------------------------------------------------------------- paleta
Y   = (255, 214, 64, 255)    # amarelo sol
YL  = (255, 241, 150, 255)   # amarelo claro
YD  = (245, 190, 40, 255)    # amarelo sombra
O   = (255, 160, 35, 255)    # laranja
OD  = (226, 112, 20, 255)    # laranja escuro
BR  = (178, 92, 22, 255)     # sapatinho marrom
K   = (70, 40, 25, 255)      # olho
W   = (255, 255, 255, 255)
P   = (255, 140, 140, 255)   # bochecha
R   = (214, 74, 70, 255)     # boquinha
T   = (0, 0, 0, 0)           # transparente

# ------------------------------------------------------- textura da entidade
img = Image.new("RGBA", (64, 64), T)
px = img.load()


def rect(x0, y0, x1, y1, col):
    """retangulo [x0,x1) x [y0,y1)"""
    for x in range(x0, x1):
        for y in range(y0, y1):
            px[x, y] = col


def pattern(x0, y0, rows, palette):
    for j, row in enumerate(rows):
        for i, ch in enumerate(row):
            px[x0 + i, y0 + j] = palette[ch]


# ---- cabeca (u0=0, v0=0, 8x8x8)
rect(8, 0, 16, 8, YL)       # topo
rect(16, 0, 24, 8, OD)      # baixo
rect(0, 8, 8, 16, Y)        # lado direito
rect(16, 8, 24, 16, Y)      # lado esquerdo
rect(24, 8, 32, 16, Y)      # nuca
rect(24, 14, 32, 16, YD)
rect(0, 14, 8, 16, YD)
rect(16, 14, 24, 16, YD)
# topo mais bonito: brilho no meio
rect(10, 2, 14, 6, W)
rect(9, 1, 15, 7, YL)
rect(10, 2, 14, 6, (255, 252, 215, 255))

# ---- rosto (frente em 8,8)
face = {
    "Y": Y, "L": YL, "K": K, "W": W, "P": P, "R": R, "D": YD,
}
pattern(8, 8, [
    "LYYYYYYL",
    "YYYYYYYY",
    "YYWYYWYY",
    "YYKYYKYY",
    "YPYYYYPY",
    "YYRYYRYY",
    "YYYRRYYY",
    "DYYYYYYD",
], face)

# ---- chapeu = coroa de raios (u0=32, v0=0). So a borda de cada face fica
# pintada, o centro transparente: forma uma "coroa solar" em volta do rosto.
def corona(x0, y0, w, h):
    for i in range(w):
        for j in range(h):
            edge = i in (0, w - 1) or j in (0, h - 1)
            if edge:
                corner = i in (0, w - 1) and j in (0, h - 1)
                if corner:
                    px[x0 + i, y0 + j] = OD
                else:
                    px[x0 + i, y0 + j] = O if (i + j) % 2 == 0 else YL
            else:
                px[x0 + i, y0 + j] = T


corona(40, 0, 8, 8)    # topo
corona(48, 0, 8, 8)    # baixo
corona(32, 8, 8, 8)    # direita
corona(40, 8, 8, 8)    # frente
corona(48, 8, 8, 8)    # esquerda
corona(56, 8, 8, 8)    # tras

# ---- corpo (u0=16, v0=16, 8x12x4)
rect(20, 16, 28, 20, O)      # topo
rect(28, 16, 36, 20, OD)     # baixo
rect(16, 20, 20, 32, O)      # direita
rect(28, 20, 32, 32, O)      # esquerda
rect(32, 20, 40, 32, OD)     # costas
rect(20, 20, 28, 32, O)      # frente
# barriguinha clara
belly = [
    "..LLLL..",
    ".LLLLLL.",
    ".LLLLLL.",
    ".LLLLLL.",
    ".LLLLLL.",
    "..LLLL..",
]
for j, row in enumerate(belly):
    for i, ch in enumerate(row):
        if ch == "L":
            px[20 + i, 23 + j] = YL

# ---- bracos (direito u0=40 v0=16 ; esquerdo u0=32 v0=48) 4x12x4
def limb(u0, v0, body, tip):
    rect(u0 + 4, v0, u0 + 8, v0 + 4, body)          # topo
    rect(u0 + 8, v0, u0 + 12, v0 + 4, tip)          # baixo
    rect(u0, v0 + 4, u0 + 16, v0 + 16, body)        # 4 lados
    # maozinha / pezinho (ultimas linhas)
    return


# braco: amarelo com maozinha clara
def arm(u0, v0):
    limb(u0, v0, Y, YL)
    rect(u0, v0 + 13, u0 + 16, v0 + 16, YL)


# perna: laranja com sapatinho marrom
def leg(u0, v0):
    limb(u0, v0, O, BR)
    rect(u0, v0 + 12, u0 + 16, v0 + 16, BR)


arm(40, 16)
arm(32, 48)
leg(0, 16)
leg(16, 48)

img.save(os.path.join(ENT, "sunny.png"))

# icone do mod (cabeca ampliada)
icon = img.crop((8, 8, 16, 16)).resize((128, 128), Image.NEAREST)
bg = Image.new("RGBA", (128, 128), (255, 190, 60, 255))
bg.alpha_composite(icon)
bg.save(os.path.join(ROOT, "icon.png"))

# ------------------------------------------------------------- itens 16x16
PAL = {
    ".": T, "O": O, "D": OD, "Y": Y, "L": YL, "S": YD, "K": K, "W": W,
    "P": P, "R": R, "B": (150, 92, 32, 255), "T": (232, 176, 86, 255),
    "C": (255, 226, 70, 255), "G": (166, 110, 40, 255), "H": (110, 70, 25, 255),
}


def save_item(name, rows):
    assert len(rows) == 16, (name, len(rows))
    im = Image.new("RGBA", (16, 16), T)
    p = im.load()
    for j, row in enumerate(rows):
        assert len(row) == 16, (name, j, len(row))
        for i, ch in enumerate(row):
            p[i, j] = PAL[ch]
    im.save(os.path.join(ITM, name + ".png"))


save_item("sun_shard", [
    "................",
    ".......OO.......",
    "......OLYO......",
    ".....OLLYYO.....",
    "....OLLYYYYO....",
    "...OLLYYYYYYO...",
    "...OLYYYYYYYO...",
    "..OLYYYYYYYYDO..",
    "..OYYYYYYYYYDO..",
    "...OYYYYYYYDO...",
    "...OYYYYYYYDO...",
    "....OYYYYYDO....",
    ".....OYYYDO.....",
    "......OYDO......",
    ".......OO.......",
    "................",
])

save_item("sun_medallion", [
    ".......HH.......",
    "......H..H......",
    "......H..H......",
    ".....OOOOOO.....",
    "...OOYYYYYYOO...",
    "..OYYYYYYYYYYO..",
    "..OYYWYYYYWYYO..",
    ".OYYYKYYYYKYYYO.",
    ".OYYYYYYYYYYYYO.",
    ".OYYPYYYYYYPYYO.",
    ".OYYYRYYYYRYYYO.",
    "..OYYYRRRRYYYO..",
    "..OOYYYYYYYYOO..",
    "...DOOYYYYOOD...",
    ".....DDOODD.....",
    "................",
])

save_item("sunny_cookie", [
    "................",
    ".....GGGGGG.....",
    "...GGTTTTTTGG...",
    "..GTTTTTTTTTTG..",
    "..GTTCTTTTCTTG..",
    ".GTTTTTTTTTTTTG.",
    ".GTTTTTTCTTTTTG.",
    ".GTTCTTTTTTTCTG.",
    ".GTTTTTTTTTTTTG.",
    ".GTTTTCTTTTTTTG.",
    "..GTTTTTTTCTTG..",
    "..GTCTTTTTTTTG..",
    "...GGTTTTTTGG...",
    ".....GGGGGG.....",
    "................",
    "................",
])

save_item("sun_heart", [
    "................",
    "..DDDD....DDDD..",
    ".DYYYYD..DYYYYD.",
    "DYYLLYYDDYYYYYYD",
    "DYYLYYYYYYYYYYYD",
    "DYYYYYYYYYYYYYYD",
    ".DYYYYYYYYYYYYD.",
    "..DYYYYYYYYYYD..",
    "...DYYYYYYYYD...",
    "....DYYYYYYD....",
    ".....DYYYYD.....",
    "......DYYD......",
    ".......DD.......",
    "................",
    "................",
    "................",
])

# cajado: haste diagonal + sol na ponta (desenhado por codigo)
st = Image.new("RGBA", (16, 16), T)
d = ImageDraw.Draw(st)
# haste
for k in range(0, 10):
    x, y = 2 + k, 13 - k
    d.point((x, y), fill=(150, 92, 32, 255))
    d.point((x + 1, y), fill=(110, 70, 25, 255))
# sol
cx, cy = 11, 4
for dx in range(-3, 4):
    for dy in range(-3, 4):
        if dx * dx + dy * dy <= 8:
            st.putpixel((cx + dx, cy + dy), Y)
for dx in range(-2, 3):
    for dy in range(-2, 3):
        if dx * dx + dy * dy <= 2:
            st.putpixel((cx + dx, cy + dy), YL)
for (dx, dy) in [(0, -4), (0, 4), (-4, 0), (4, 0), (-3, -3), (3, -3), (-3, 3), (3, 3)]:
    x, y = cx + dx, cy + dy
    if 0 <= x < 16 and 0 <= y < 16:
        st.putpixel((x, y), O)
st.putpixel((cx - 1, cy - 1), W)
st.save(os.path.join(ITM, "sun_staff.png"))

print("texturas geradas em", os.path.abspath(ROOT))


# ================= itens novos (v1.1) =================
import math

BLK = os.path.join(ROOT, "textures", "block")
os.makedirs(BLK, exist_ok=True)

# ---- Lampada Solar (bloco 16x16)
lamp = Image.new("RGBA", (16, 16), T)
lp = lamp.load()
for x in range(16):
    for y in range(16):
        edge = min(x, y, 15 - x, 15 - y)
        d = math.hypot(x - 7.5, y - 7.5)
        if edge == 0:
            c = OD
        elif edge == 1:
            c = O
        elif d <= 2.2:
            c = W
        elif d <= 3.6:
            c = YL
        else:
            c = Y if (x + y) % 5 else YL
        lp[x, y] = c
# raios em cruz
for k in range(3, 7):
    for (x, y) in [(7, k), (8, k), (7, 15 - k), (8, 15 - k), (k, 7), (k, 8), (15 - k, 7), (15 - k, 8)]:
        lp[x, y] = YL
lamp.save(os.path.join(BLK, "solar_lamp.png"))
lamp.save(os.path.join(ITM, "solar_lamp_preview.png"))
os.remove(os.path.join(ITM, "solar_lamp_preview.png"))

# ---- Torta Solar
pie = Image.new("RGBA", (16, 16), T)
pp = pie.load()
for x in range(16):
    for y in range(16):
        d = math.hypot(x - 7.5, y - 8.5)
        if d <= 6.6:
            pp[x, y] = (150, 92, 32, 255)           # borda
        if d <= 5.4:
            pp[x, y] = (255, 170, 40, 255)          # recheio
        if d <= 3.2:
            pp[x, y] = Y
        if d <= 1.6:
            pp[x, y] = YL
for (x, y) in [(7, 3), (8, 3), (7, 14), (8, 14), (2, 8), (2, 9), (13, 8), (13, 9)]:
    pp[x, y] = (150, 92, 32, 255)
pie.save(os.path.join(ITM, "solar_pie.png"))

# ---- Amuleto Solar
am = Image.new("RGBA", (16, 16), T)
ap = am.load()
for (x, y) in [(7, 0), (8, 0), (6, 1), (9, 1), (6, 2), (9, 2), (7, 3), (8, 3)]:
    ap[x, y] = (110, 70, 25, 255)
for x in range(16):
    for y in range(16):
        d = math.hypot(x - 7.5, y - 9.5)
        if d <= 5.6:
            ap[x, y] = OD
        if d <= 4.6:
            ap[x, y] = O
        if d <= 3.4:
            ap[x, y] = Y
        if d <= 1.5:
            ap[x, y] = W
am.save(os.path.join(ITM, "sun_amulet.png"))

# ---- Sonar Solar (bussola dourada)
sn = Image.new("RGBA", (16, 16), T)
sp = sn.load()
for x in range(16):
    for y in range(16):
        d = math.hypot(x - 7.5, y - 7.5)
        if d <= 6.8:
            sp[x, y] = OD
        if d <= 5.8:
            sp[x, y] = O
        if d <= 4.8:
            sp[x, y] = (62, 48, 38, 255)
# agulha amarela apontando para cima/direita
for k in range(0, 5):
    sp[8 + k // 2 + 0, 7 - k] = Y
    sp[7 + k // 2, 7 - k] = YL
sp[7, 8] = O
sp[8, 8] = O
sp[7, 9] = OD
for (x, y) in [(7, 3), (8, 3), (7, 12), (8, 12), (3, 7), (3, 8), (12, 7), (12, 8)]:
    sp[x, y] = YD
sn.save(os.path.join(ITM, "sun_sonar.png"))

print("texturas novas geradas")
