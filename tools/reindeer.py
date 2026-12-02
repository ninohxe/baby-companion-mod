# Generates the reindeer model code (Java) and its texture (PNG) from one table, so UVs always match.
import random, sys
from PIL import Image

random.seed(7)
W = H = 64
# part, parent, pivot, [cubes], initial rotation
# cube: (name, x, y, z, w, h, d, inflate, painter)
PARTS = [
 ("body", "root", (0, 18, 0.5), [("body", -2.5, -2, -4, 5, 4, 8, 0, "body")], (0, 0, 0)),
 ("tail", "body", (0, -1.5, 4), [("tail", -1, -0.5, -0.5, 2, 2, 1, 0, "tail")], (0.5, 0, 0)),
 ("harness", "body", (0, 0, 0), [("band", -2.5, -2, -2.5, 5, 4, 1, 0.25, "strap"), ("chest", -2.5, -0.5, -4, 5, 1, 2, 0.26, "strap")], (0, 0, 0)),
 ("bell", "body", (0, 0.9, -4.3), [("bell", -1, 0, -1, 2, 2, 2, -0.15, "bell")], (0, 0, 0)),
 ("blanket", "body", (0, 0, 0), [("blanket", -2.5, -2, -1, 5, 3, 4, 0.3, "blanket")], (0, 0, 0)),
 ("head", "root", (0, 16.5, -3), [
   ("neck", -1.5, -3.5, -1.5, 3, 4, 3, 0, "neck"),
   ("skull", -2.5, -7.5, -4, 5, 4, 5, 0, "skull"),
   ("snout", -1.5, -6.5, -7, 3, 3, 3, 0, "snout")], (0, 0, 0)),
 ("nose", "head", (0, 0, 0), [("nose", -1, -6.4, -7.6, 2, 1, 1, 0, "nose")], (0, 0, 0)),
 ("red_nose", "head", (0, 0, 0), [("red_nose", -1, -6.8, -8.0, 2, 2, 1, 0.05, "red_nose")], (0, 0, 0)),
 ("nose_light", "head", (0, 0, 0), [("nose_light", -1, -6.8, -8.0, 2, 2, 1, 0.1, "red_nose")], (0, 0, 0)),
 ("nose_halo", "head", (0, 0, 0), [("nose_halo", -1, -6.8, -8.0, 2, 2, 1, 0.6, "halo")], (0, 0, 0)),
 ("eyelids", "head", (0, 0, 0), [("lid_r", -2.5, -6.5, -4.02, 1, 1, 0, 0, "lid"), ("lid_l", 1.5, -6.5, -4.02, 1, 1, 0, 0, "lid")], (0, 0, 0)),
 ("scarf", "head", (0, 0, 0), [("ring", -1.5, -1.2, -1.5, 3, 2, 3, 0.35, "scarf"), ("end", 0.3, 0.6, -2.3, 2, 3, 1, 0, "scarf_end")], (0, 0, 0)),
 ("left_ear", "head", (2.5, -7, -1.5), [("ear", 0, -0.5, -1, 3, 1, 2, 0, "ear")], (0, 0, 0.45)),
 ("right_ear", "head", (-2.5, -7, -1.5), [("ear", -3, -0.5, -1, 3, 1, 2, 0, "ear")], (0, 0, -0.45)),
 ("left_antler", "head", (1.5, -7.5, -2), [("stem", -0.5, -3, -0.5, 1, 3, 1, 0, "antler"), ("tine", -0.5, -2.2, -1.5, 1, 1, 1, 0, "antler_tip"), ("top", -0.5, -4, -0.5, 1, 1, 1, -0.05, "antler_tip")], (0, 0, 0.3)),
 ("right_antler", "head", (-1.5, -7.5, -2), [("stem", -0.5, -3, -0.5, 1, 3, 1, 0, "antler"), ("tine", -0.5, -2.2, -1.5, 1, 1, 1, 0, "antler_tip"), ("top", -0.5, -4, -0.5, 1, 1, 1, -0.05, "antler_tip")], (0, 0, -0.3)),
 ("left_lights", "left_antler", (0, 0, 0), [("wire", -0.5, -1.6, -0.5, 1, 1, 1, 0.12, "wire")], (0, 0, 0)),
 ("right_lights", "right_antler", (0, 0, 0), [("wire", -0.5, -1.6, -0.5, 1, 1, 1, 0.12, "wire")], (0, 0, 0)),
 ("left_bulbs", "left_antler", (0, 0, 0), [("b1", 0.35, -1.55, -0.5, 1, 1, 1, -0.3, "bulb_red"), ("b2", -0.5, -2.75, -1.2, 1, 1, 1, -0.3, "bulb_yellow")], (0, 0, 0)),
 ("right_bulbs", "right_antler", (0, 0, 0), [("b1", -1.35, -1.55, -0.5, 1, 1, 1, -0.3, "bulb_green"), ("b2", -0.5, -2.75, -1.2, 1, 1, 1, -0.3, "bulb_blue")], (0, 0, 0)),
 ("left_bulb_glow", "left_antler", (0, 0, 0), [("b1", 0.35, -1.55, -0.5, 1, 1, 1, -0.22, "bulb_red"), ("b2", -0.5, -2.75, -1.2, 1, 1, 1, -0.22, "bulb_yellow")], (0, 0, 0)),
 ("right_bulb_glow", "right_antler", (0, 0, 0), [("b1", -1.35, -1.55, -0.5, 1, 1, 1, -0.22, "bulb_green"), ("b2", -0.5, -2.75, -1.2, 1, 1, 1, -0.22, "bulb_blue")], (0, 0, 0)),
 ("left_front_leg", "root", (1.4, 20, -2.5), [("leg", -1, 0, -1, 2, 4, 2, 0, "leg")], (0, 0, 0)),
 ("right_front_leg", "root", (-1.4, 20, -2.5), [("leg", -1, 0, -1, 2, 4, 2, 0, "leg")], (0, 0, 0)),
 ("left_hind_leg", "root", (1.4, 20, 3.5), [("leg", -1, 0, -1, 2, 4, 2, 0, "leg")], (0, 0, 0)),
 ("right_hind_leg", "root", (-1.4, 20, 3.5), [("leg", -1, 0, -1, 2, 4, 2, 0, "leg")], (0, 0, 0)),
]

import math
def isz(v): return int(math.floor(v))

# --- pack UVs (shelf packing)
cubes = []
for part in PARTS:
    for c in part[3]:
        name, x, y, z, w, h, d, inf, painter = c
        uw = 2 * isz(d) + 2 * isz(w); uh = isz(d) + isz(h)
        cubes.append([part[0], c, max(uw, 1), max(uh, 1)])
order = sorted(range(len(cubes)), key=lambda i: -cubes[i][3])
x = y = rowh = 0
uv = {}
for i in order:
    _, c, uw, uh = cubes[i]
    if x + uw > W:
        x = 0; y += rowh; rowh = 0
    uv[i] = (x, y); x += uw; rowh = max(rowh, uh)
assert y + rowh <= H, "texture too small"

img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
px = img.load()
def jitter(c, a=10):
    r = random.randint(-a, a)
    return tuple(max(0, min(255, v + r)) for v in c[:3]) + (255,)
BROWN = (128, 86, 58); DARK = (96, 62, 42); CREAM = (222, 200, 170); LIGHT = (176, 136, 100)
def fill(x0, y0, w, h, f):
    for yy in range(h):
        for xx in range(w):
            px[x0 + xx, y0 + yy] = f(xx, yy, w, h)

def faces(u, v, w, h, d):
    # name -> (x, y, w, h)
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "side_a": (u, v + d, d, h),
            "front": (u + d, v + d, w, h), "side_b": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}

def paint(painter, u, v, w, h, d):
    F = faces(u, v, w, h, d)
    def all_faces(f):
        for k, (x0, y0, fw, fh) in F.items():
            if fw > 0 and fh > 0: fill(x0, y0, fw, fh, lambda xx, yy, ww, hh, k=k: f(k, xx, yy, ww, hh))
    if painter == "body":
        def f(k, xx, yy, ww, hh):
            if k == "top": return jitter(DARK if 1 <= xx <= ww - 2 else BROWN)
            if k == "bottom": return jitter(CREAM, 6)
            if k == "front": return jitter(CREAM if yy >= 1 else BROWN, 6)
            if k == "back": return jitter(CREAM if 1 <= xx <= ww - 2 and yy <= 2 else BROWN)
            return jitter(LIGHT if yy == hh - 1 else BROWN)
        all_faces(f)
    elif painter == "tail":
        all_faces(lambda k, xx, yy, ww, hh: jitter((240, 232, 220), 5) if k in ("bottom", "back", "front") else jitter(BROWN))
    elif painter == "neck":
        all_faces(lambda k, xx, yy, ww, hh: jitter(CREAM, 6) if k == "front" or (k in ("side_a", "side_b") and yy >= 2) else jitter(BROWN))
    elif painter == "skull":
        def f(k, xx, yy, ww, hh):
            if k == "front":
                if yy == 1 and xx in (0, ww - 1): return (24, 16, 14, 255)
                if yy == 0 and xx in (0, ww - 1): return jitter(DARK, 4)
                return jitter(BROWN)
            if k == "top": return jitter(DARK if 1 <= xx <= ww - 2 and yy <= 2 else BROWN)
            if k == "bottom": return jitter(CREAM, 6)
            return jitter(BROWN)
        all_faces(f)
    elif painter == "snout":
        def f(k, xx, yy, ww, hh):
            if k == "bottom": return jitter(CREAM, 6)
            if k == "front" and yy == hh - 1: return jitter((150, 118, 92), 4)
            return jitter((164, 126, 96), 6)
        all_faces(f)
    elif painter == "nose":
        all_faces(lambda *a: jitter((40, 30, 28), 4))
    elif painter == "red_nose":
        def f(k, xx, yy, ww, hh):
            if k == "front" and xx == 0 and yy == 0: return (255, 160, 150, 255)
            return jitter((214, 34, 34), 8)
        all_faces(f)
    elif painter == "halo":
        all_faces(lambda *a: (255, 80, 60, 255))
    elif painter == "lid":
        all_faces(lambda k, xx, yy, ww, hh: (82, 52, 36, 255))
    elif painter == "ear":
        all_faces(lambda k, xx, yy, ww, hh: jitter((212, 160, 140), 5) if k == "bottom" else jitter(BROWN))
    elif painter in ("antler", "antler_tip"):
        base = (122, 100, 80) if painter == "antler" else (168, 148, 122)
        all_faces(lambda *a: jitter(base, 6))
    elif painter == "leg":
        all_faces(lambda k, xx, yy, ww, hh: (52, 38, 30, 255) if k == "bottom" or (k not in ("top",) and yy == hh - 1)
                  else jitter(LIGHT if yy >= hh - 2 and k == "front" else BROWN))
    elif painter == "strap":
        all_faces(lambda k, xx, yy, ww, hh: (150, 150, 150, 255) if (k in ("top", "bottom") or yy in (0, hh - 1) and hh > 2) else (225, 225, 225, 255))
    elif painter == "blanket":
        def f(k, xx, yy, ww, hh):
            if k in ("side_a", "side_b", "front", "back") and yy == hh - 1: return (250, 250, 250, 255)
            if (xx + yy) % 3 == 0: return (196, 196, 196, 255)
            return (228, 228, 228, 255)
        all_faces(f)
    elif painter == "scarf":
        all_faces(lambda k, xx, yy, ww, hh: (200, 200, 200, 255) if xx % 2 == 0 else (236, 236, 236, 255))
    elif painter == "scarf_end":
        all_faces(lambda k, xx, yy, ww, hh: (250, 250, 250, 255) if yy == hh - 1 else ((200, 200, 200, 255) if xx % 2 == 0 else (236, 236, 236, 255)))
    elif painter == "wire":
        all_faces(lambda *a: (90, 120, 90, 255))
    elif painter == "bell":
        def f(k, xx, yy, ww, hh):
            if k == "bottom": return (110, 78, 16, 255)
            if xx == 0 and yy == 0: return (255, 244, 170, 255)
            return (232, 184, 48, 255)
        all_faces(f)
    elif painter.startswith("bulb_"):
        col = {"red": (255, 70, 60), "yellow": (255, 222, 70), "green": (80, 230, 100), "blue": (80, 140, 255)}[painter[5:]]
        all_faces(lambda *a: col + (255,))
    else:
        raise SystemExit("unknown painter " + painter)

for i, (pname, c, uw, uh) in enumerate(cubes):
    name, cx, cy, cz, w, h, d, inf, painter = c
    u, v = uv[i]
    paint(painter, u, v, isz(w), isz(h), isz(d))
img.save(sys.argv[1])

# --- java
def f(v):
    s = repr(float(v))
    return s + "F"
lines = []
lines.append("\t\tMeshDefinition mesh = new MeshDefinition();")
lines.append("\t\tPartDefinition root = mesh.getRoot();")
idx = 0
for part in PARTS:
    pname, parent, (pxv, pyv, pzv), cs, (rx, ry, rz) = part
    b = "CubeListBuilder.create()"
    for c in cs:
        name, cx, cy, cz, w, h, d, inf, painter = c
        u, v = uv[idx]; idx += 1
        b += f"\n\t\t\t\t.texOffs({u}, {v}).addBox({f(cx)}, {f(cy)}, {f(cz)}, {f(w)}, {f(h)}, {f(d)}, new CubeDeformation({f(inf)}))"
    pose = f"PartPose.offsetAndRotation({f(pxv)}, {f(pyv)}, {f(pzv)}, {f(rx)}, {f(ry)}, {f(rz)})"
    var = pname.replace("_", "")
    target = "root" if parent == "root" else parent.replace("_", "")
    lines.append(f"\t\tPartDefinition {var} = {target}.addOrReplaceChild(\"{pname}\", {b},\n\t\t\t\t{pose});")
lines.append(f"\t\treturn LayerDefinition.create(mesh, {W}, {H});")
open(sys.argv[2], "w").write("\n".join(lines) + "\n")
