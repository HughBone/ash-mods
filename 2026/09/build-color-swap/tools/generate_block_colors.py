#!/usr/bin/env python3
"""Map Minecraft block items to an average RGB, then bucket into named colors.

Usage:  python3 tools/generate_block_colors.py src/main/resources/assets/colorswap/block_colors.json
        MC_CLIENT_JAR=/path/to/minecraft-client.jar python3 tools/generate_block_colors.py out.json

Writes {"blocks": {...}, "groups": {color: [block, ...]}}; the mod ships the
"groups" half. Requires Pillow (apt install python3-pil).

Resolution chain: assets/minecraft/items/<id>.json -> model -> parent chain ->
textures -> assets/minecraft/textures/block/<name>.png. Average is taken over
opaque pixels of the faces the model actually uses, skipping biome-tinted faces
(tintindex) since their real color depends on biome, not the texture.
"""
import json, os, sys, tempfile, zipfile
from collections import defaultdict
from PIL import Image

# Extracts the client jar to a temp dir, so this can be pointed straight at
# ~/.gradle/caches/fabric-loom/<version>/minecraft-client.jar
_JAR = os.environ.get("MC_CLIENT_JAR", os.path.expanduser(
    "~/.gradle/caches/fabric-loom/26.2/minecraft-client.jar"))
_TMP = tempfile.mkdtemp(prefix="mcassets-")
with zipfile.ZipFile(_JAR) as _z:
    for _n in _z.namelist():
        if _n.startswith(("assets/minecraft/blockstates/", "assets/minecraft/models/",
                          "assets/minecraft/items/", "assets/minecraft/textures/block/",
                          "assets/minecraft/textures/item/",
                          "assets/minecraft/textures/colormap/")):
            _z.extract(_n, _TMP)

ROOT = os.path.join(_TMP, "assets", "minecraft")
ITEMS = os.path.join(ROOT, "items")
MODELS = os.path.join(ROOT, "models")
TEX = os.path.join(ROOT, "textures")

def strip(ref):
    return ref.split(":", 1)[-1] if ref else ref

def load_model(name):
    p = os.path.join(MODELS, strip(name) + ".json")
    if not os.path.isfile(p):
        return None
    with open(p) as f:
        return json.load(f)

def resolve(name, depth=0):
    """Walk the parent chain, collecting textures and which faces are tinted."""
    if depth > 16:
        return {}, set(), False
    m = load_model(name)
    if m is None:
        return {}, set(), False
    tex, used, tinted_only = {}, set(), None
    if "parent" in m:
        ptex, pused, _ = resolve(m["parent"], depth + 1)
        tex.update(ptex)
        used |= pused
    tex.update(m.get("textures", {}))
    if "elements" in m:
        used = set()
        for el in m["elements"]:
            for face in el.get("faces", {}).values():
                if "tintindex" in face:      # biome/ potion tinted - texture is greyscale
                    continue
                used.add(face.get("texture", "").lstrip("#"))
    return tex, used, False

def unwrap(v):
    # 26.2 wraps some entries as {"force_translucent": true, "sprite": "..."}.
    if isinstance(v, dict):
        return v.get("sprite")
    return v

def deref(tex, key, depth=0):
    """Texture values may chain via #other_key."""
    v = unwrap(tex.get(key))
    while v and v.startswith("#") and depth < 16:
        v = unwrap(tex.get(v[1:]))
        depth += 1
    return strip(v) if v else None

# Plains-biome colormap samples; blocks whose textures ship greyscale and are
# tinted at render time. Hardcoded per block since tint source isn't in the model.
GRASS, FOLIAGE, DRY = (145, 189, 89), (119, 171, 47), (163, 117, 70)
TINT = {}
for _b in ("grass_block", "short_grass", "tall_grass", "fern", "large_fern",
           "potted_fern", "sugar_cane", "bubble_column"):
    TINT[_b] = GRASS
for _b in ("oak_leaves", "jungle_leaves", "acacia_leaves", "dark_oak_leaves",
           "vine", "mangrove_leaves", "pale_oak_leaves"):
    TINT[_b] = FOLIAGE
# Birch/spruce use fixed non-colormap tints; leaf_litter uses dry foliage.
TINT["birch_leaves"] = (128, 167, 85)
TINT["spruce_leaves"] = (97, 153, 97)
TINT["leaf_litter"] = DRY

_cache = {}
def tex_stats(path):
    """(sum_r, sum_g, sum_b, count) over sufficiently opaque pixels."""
    if path in _cache:
        return _cache[path]
    p = os.path.join(TEX, path + ".png")
    res = None
    if os.path.isfile(p):
        try:
            im = Image.open(p).convert("RGBA")
            # Animated textures are a vertical strip; use the first frame only.
            w, h = im.size
            if h > w and h % w == 0:
                im = im.crop((0, 0, w, w))
            # Weight by alpha so translucent pixels (stained glass) contribute
            # their hue proportionally instead of washing the average out.
            r = g = b = n = 0.0
            for pr, pg, pb, pa in im.getdata():
                if pa < 16:
                    continue
                w = pa / 255.0
                r += pr * w; g += pg * w; b += pb * w; n += w
            res = (r, g, b, n) if n else None
        except Exception:
            res = None
    _cache[path] = res
    return res

def blockstate_model(block_id):
    """First model named by the block's blockstate, e.g. block/oak_door_bottom_left.

    Preferred over the item sprite: a door's item icon is a flat 2D drawing of
    the whole door, while the block model is what actually gets placed.
    """
    p = os.path.join(ROOT, "blockstates", block_id + ".json")
    if not os.path.isfile(p):
        return None
    try:
        with open(p) as f:
            data = json.load(f)
    except Exception:
        return None
    variants = data.get("variants")
    if isinstance(variants, dict) and variants:
        first = next(iter(variants.values()))
        if isinstance(first, list):
            first = first[0] if first else None
        if isinstance(first, dict):
            return first.get("model")
    multipart = data.get("multipart")
    if isinstance(multipart, list) and multipart:
        apply = multipart[0].get("apply")
        if isinstance(apply, list):
            apply = apply[0] if apply else None
        if isinstance(apply, dict):
            return apply.get("model")
    return None

def rgb_from_model(model, allow_particle=False):
    """Average a model's drawn faces, or None if it resolves to no textures."""
    tex, used, _ = resolve(model)
    if allow_particle and not used:
        used = set(tex)
    if not used:
        # Model draws only tinted faces (leaves, grass) or is a plain parent
        # cube; fall back to every non-particle texture it declares.
        used = {k for k in tex if k != "particle"}
    r = g = b = n = 0
    for key in used:
        t = deref(tex, key)
        if not t or not (t.startswith("block/") or t.startswith("item/")):
            continue
        st = tex_stats(t)
        if st:
            r += st[0]; g += st[1]; b += st[2]; n += st[3]
    if not n:
        return None
    return (r / n, g / n, b / n)

def block_rgb(item_id):
    p = os.path.join(ITEMS, item_id + ".json")
    if not os.path.isfile(p):
        return None
    with open(p) as f:
        data = json.load(f)
    # Find the first model reference anywhere in the item definition.
    model = None
    stack = [data.get("model")]
    while stack:
        cur = stack.pop(0)
        if isinstance(cur, dict):
            if cur.get("type") == "minecraft:model" and "model" in cur:
                model = cur["model"]; break
            stack.extend(v for v in cur.values() if isinstance(v, (dict, list)))
        elif isinstance(cur, list):
            stack.extend(cur)

    # Prefer the placed block's own model. Doors, signs, banners, candles,
    # chests, hoppers, repeaters and the copper family all use a flat
    # item/generated sprite as their icon, which used to resolve to no
    # block/ texture at all and dropped them from the table entirely.
    rgb = None
    bs_model = blockstate_model(item_id)
    if bs_model:
        rgb = rgb_from_model(bs_model)
    if rgb is None and model:
        rgb = rgb_from_model(model)
    if rgb is None and bs_model:
        # Block entities (chests, shulker boxes, banners, heads, copper golem
        # statues) are drawn in code from textures/entity/, so their model
        # carries nothing but a particle texture - which is still a fair
        # stand-in for the block's overall colour.
        rgb = rgb_from_model(bs_model, allow_particle=True)
    if rgb is None:
        return None

    tint = TINT.get(item_id)
    if tint:
        # Tinted textures are stored greyscale and multiplied by a biome
        # colormap at render time; replicate that with the plains color.
        rgb = tuple(c * t / 255.0 for c, t in zip(rgb, tint))
    return rgb

# --- color bucketing -------------------------------------------------------
def srgb_to_lab(rgb):
    def f(c):
        c /= 255.0
        return c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4
    r, g, b = (f(c) for c in rgb)
    x = (r * .4124 + g * .3576 + b * .1805) / .95047
    y = (r * .2126 + g * .7152 + b * .0722)
    z = (r * .0193 + g * .1192 + b * .9505) / 1.08883
    def h(t):
        return t ** (1 / 3) if t > 0.008856 else 7.787 * t + 16 / 116
    fx, fy, fz = h(x), h(y), h(z)
    return (116 * fy - 16, 500 * (fx - fy), 200 * (fy - fz))

PALETTE = {
    "white":      (0xF9, 0xFF, 0xFE), "light_gray": (0x9D, 0x9D, 0x97),
    "gray":       (0x47, 0x4F, 0x52), "black":      (0x1D, 0x1D, 0x21),
    "brown":      (0x83, 0x54, 0x32), "red":        (0xB0, 0x2E, 0x26),
    "orange":     (0xF9, 0x80, 0x1D), "yellow":     (0xFE, 0xD8, 0x3D),
    "lime":       (0x80, 0xC7, 0x1F), "green":      (0x5E, 0x7C, 0x16),
    "cyan":       (0x16, 0x9C, 0x9C), "light_blue": (0x3A, 0xB3, 0xDA),
    "blue":       (0x3C, 0x44, 0xAA), "purple":     (0x89, 0x32, 0xB8),
    "magenta":    (0xC7, 0x4E, 0xBD), "pink":       (0xF3, 0x8B, 0xAA),
}
PAL_LAB = {k: srgb_to_lab(v) for k, v in PALETTE.items()}

NEUTRALS = ("white", "light_gray", "gray", "black")

def bucket(rgb):
    """Nearest named color. Constants below were grid-searched against a
    hand-labelled set of ~70 well-known blocks (see expect.json)."""
    import math
    L, a, b = srgb_to_lab(rgb)
    chroma = (a * a + b * b) ** 0.5
    # A block with real chroma is never grey, however dark (spruce leaves);
    # the bar rises with lightness so pale warm neutrals (sand, sandstone,
    # end_stone) stay neutral rather than reading as yellow.
    if chroma < 10 + 0.6 * max(0.0, L - 45):
        return ("black" if L < 22 else "gray" if L < 48
                else "light_gray" if L < 75 else "white")
    # Hue dominates, but lightness still separates brown from orange and
    # green from lime, which share a hue and differ mainly in L.
    h = math.atan2(b, a)
    best, bd = None, 1e18
    for name, pl in PAL_LAB.items():
        if name in NEUTRALS:
            continue
        ph = math.atan2(pl[2], pl[1])
        dh = abs(math.atan2(math.sin(h - ph), math.cos(h - ph)))
        pc = (pl[1] ** 2 + pl[2] ** 2) ** 0.5
        d = (dh * 62) ** 2 + (L - pl[0]) ** 2 * 1.2 + (chroma - pc) ** 2 * 0.1
        if d < bd:
            bd, best = d, name
    return best

DYES = ("white", "light_gray", "gray", "black", "brown", "red", "orange",
        "yellow", "lime", "green", "cyan", "light_blue", "blue", "purple",
        "magenta", "pink")

# Items that place a block but whose item id has no matching blockstate
# (the placed block is named differently: wheat_seeds -> wheat, cocoa_beans ->
# cocoa, sweet_berries -> sweet_berry_bush), so the blockstate filter in main()
# would drop them. They resolve fine through their item/ sprite.
CROP_ITEMS = ("wheat_seeds", "cocoa_beans", "pumpkin_seeds", "melon_seeds",
              "beetroot_seeds", "torchflower_seeds", "pitcher_pod",
              "glow_berries", "sweet_berries")

# Blocks the bucketer gets wrong, keyed to the color players actually read them
# as. Most are hue/lightness boundary cases: the warm reds of the acacia and
# red sandstone families sit between orange and brown, the froglights and
# cherry wood are pale enough to bucket as white despite an obvious tint, and
# the small flowers average in their green stem.
OVERRIDES = {}
def _set(color, *ids):
    for i in ids:
        OVERRIDES[i] = color

_set("orange", "magma_block")
# Stripped oak/jungle read as brown like the rest of their wood set.
_set("brown", "stripped_oak_log", "stripped_oak_wood",
     "stripped_jungle_log", "stripped_jungle_wood")
_set("yellow", "dandelion", "potted_dandelion")
_set("white", "oxeye_daisy", "potted_oxeye_daisy", "azure_bluet",
     "potted_azure_bluet", "lily_of_the_valley", "potted_lily_of_the_valley")
_set("green", "verdant_froglight")
_set("yellow", "ochre_froglight")
_set("purple", "pearlescent_froglight")
# Unoxidized copper is orange, not red. Waxed copper is the same texture as
# unwaxed, so both spellings get the override; the exposed/weathered/oxidized
# stages keep whatever their own patina buckets to.
_set("orange", *[w + c for w in ("", "waxed_") for c in (
    "copper_block", "chiseled_copper", "copper_grate", "cut_copper",
    "cut_copper_slab", "cut_copper_stairs", "copper_bulb", "copper_door",
    "copper_trapdoor", "copper_chain", "copper_bars", "copper_lantern",
    "copper_golem_statue", "copper_chest")])
_set("orange", "lightning_rod")
_set("gray", "iron_chain", "cracked_deepslate_tiles")
# Cherry is the one wood set whose foliage matches the wood color, so it opts
# back in past FAMILY_EXEMPT.
_set("pink", "cherry_leaves", "cherry_sapling", "potted_cherry_sapling")


def dye_prefix(bid):
    """Blocks named after a dye belong to that dye's color, whatever the
    texture averages to (stained glass in particular sits near bucket
    boundaries, and players read it by name)."""
    for d in sorted(DYES, key=len, reverse=True):
        if bid.startswith(d + "_"):
            return d
    return None

# Whole wood/stone sets share a color, so overriding one member should carry
# the planks, stairs, slab, fence, door, sign etc. with it. Longest prefix wins
# so "stripped_oak" beats "oak".
FAMILIES = {
    "acacia": "orange",
    # Sandstone-family members start with "red_", which dye_prefix would
    # otherwise claim for the red dye color.
    "red_sandstone": "orange",
    "smooth_red_sandstone": "orange",
    "cut_red_sandstone": "orange",
    "chiseled_red_sandstone": "orange",
    "cherry": "pink",
    "stripped_oak": "brown",
    "stripped_jungle": "brown",
    "nether_brick": "purple",
    "red_nether_brick": "purple",
}

# Members of a wood family that are not the wood color: foliage stays green
# and is handled by the normal bucketer.
FAMILY_EXEMPT = ("leaves", "sapling", "propagule", "roots")

def family_color(bid):
    if bid.endswith(FAMILY_EXEMPT) or bid.startswith("potted_"):
        return None
    best = None
    for pre, col in FAMILIES.items():
        if (bid == pre or bid.startswith(pre + "_") or bid.startswith(pre + "s")) \
                and (best is None or len(pre) > len(best[0])):
            best = (pre, col)
    return best[1] if best else None


def main():
    ids = sorted(f[:-5] for f in os.listdir(ITEMS) if f.endswith(".json"))
    # Only keep items that are placeable blocks (have a blockstate), plus the
    # seed/crop items whose placed block carries a different id.
    bs = os.path.join(ROOT, "blockstates")
    blocks = [i for i in ids if os.path.isfile(os.path.join(bs, i + ".json"))
              or i in CROP_ITEMS]
    out, groups = {}, defaultdict(list)
    for bid in blocks:
        rgb = block_rgb(bid)
        if rgb is None:
            continue
        col = (OVERRIDES.get(bid) or family_color(bid)
               or dye_prefix(bid) or bucket(rgb))
        out[bid] = {"rgb": [round(c) for c in rgb], "color": col}
        groups[col].append(bid)
    dest = sys.argv[1] if len(sys.argv) > 1 else "block_colors.json"
    grouped = {k: sorted(v) for k, v in sorted(groups.items())}
    with open(dest, "w") as f:
        if dest.endswith("assets/colorswap/block_colors.json"):
            json.dump(grouped, f, indent=0, sort_keys=True)   # shipped form
        else:
            json.dump({"blocks": out, "groups": grouped}, f, indent=1)
    print(f"{len(out)} blocks mapped of {len(blocks)} candidates")
    for k in sorted(groups):
        print(f"  {k:12s} {len(groups[k]):4d}  e.g. {', '.join(sorted(groups[k])[:4])}")

main()
