"""Writes Mahoraga's eight-handled wheel as an item model (models/item/wheel.json).

The wheel lies in the XY plane, centred on (8, 8), so it can spin around Z. Elements may only rotate by
multiples of 22.5 degrees, so the diagonals are the straight pieces turned by +-45 around the centre.
Run from the project root: python tools/art/wheel_model.py
"""
import json, os

def box(f, t, tex, rot=None):
    faces = {d: {"texture": tex} for d in ("north", "south", "east", "west", "up", "down")}
    e = {"from": f, "to": t, "faces": faces}
    if rot is not None:
        e["rotation"] = {"angle": rot, "axis": "z", "origin": [8, 8, 8]}
    return e

G, H = "#gold", "#hub"
els = [box([6.5, 6.5, 7], [9.5, 9.5, 9], H)]                      # hub
spoke_v = ([7.5, 2.5, 7.6], [8.5, 13.5, 8.4])
els += [box(*spoke_v, G), box([2.5, 7.5, 7.6], [13.5, 8.5, 8.4], G)]
els += [box(*spoke_v, G, 45), box(*spoke_v, G, -45)]              # diagonal spokes
top, bottom = ([5.5, 13.5, 7.3], [10.5, 14.5, 8.7]), ([5.5, 1.5, 7.3], [10.5, 2.5, 8.7])
left, right = ([1.5, 5.5, 7.3], [2.5, 10.5, 8.7]), ([13.5, 5.5, 7.3], [14.5, 10.5, 8.7])
els += [box(*top, G), box(*bottom, G), box(*left, G), box(*right, G)]          # rim, straight sides
els += [box(*top, G, 45), box(*top, G, -45), box(*bottom, G, 45), box(*bottom, G, -45)]  # rim, diagonals
k_top, k_bottom = ([7.2, 14.5, 7.2], [8.8, 16.3, 8.8]), ([7.2, -0.3, 7.2], [8.8, 1.5, 8.8])
k_left, k_right = ([-0.3, 7.2, 7.2], [1.5, 8.8, 8.8]), ([14.5, 7.2, 7.2], [16.3, 8.8, 8.8])
els += [box(*k_top, H), box(*k_bottom, H), box(*k_left, H), box(*k_right, H)]  # the eight handles
els += [box(*k_top, H, 45), box(*k_top, H, -45), box(*k_bottom, H, 45), box(*k_bottom, H, -45)]

model = {
    "textures": {"gold": "minecraft:block/gold_block", "hub": "minecraft:block/raw_gold_block",
                 "particle": "minecraft:block/gold_block"},
    "elements": els,
}
out = os.path.abspath("src/main/resources/assets/spiritarts/models/item/wheel.json")
with open("\\\\?\\" + out if os.name == "nt" else out, "w") as fh:
    json.dump(model, fh, indent=1)
print("wrote", len(els), "elements")
