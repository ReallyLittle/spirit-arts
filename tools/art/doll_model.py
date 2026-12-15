"""Writes the 3D Straw Doll item models (plain and pinned). Run from the project root: python tools/art/doll_model.py"""
import json, os

OUT = 'src/main/resources/assets/spiritarts/models/item/'
# Texture regions on item/straw_doll_model.png, in model UV units (0-16): origin and size.
REG = {'straw': (0, 0, 8, 8), 'straw_side': (8, 0, 8, 8), 'rope': (0, 8, 8, 2),
       'metal': (8, 8, 2, 2), 'blood': (10, 8, 2, 2), 'tuft': (12, 8, 2, 2), 'nailhead': (14, 8, 2, 2)}

def box(frm, to, reg, shift=0, rot=None):
    u0, v0, rw, rh = REG[reg]
    dx, dy, dz = (to[i] - frm[i] for i in range(3))
    def uv(w, h):
        w, h = min(w, rw), min(h, rh)
        ou = (shift * 1.7) % max(rw - w, 0.001) if rw > w else 0
        return [round(u0 + ou, 2), v0, round(u0 + ou + w, 2), v0 + h]
    faces = {f: {'uv': uv(dx, dy), 'texture': '#t'} for f in ('north', 'south')}
    faces.update({f: {'uv': uv(dz, dy), 'texture': '#t'} for f in ('east', 'west')})
    faces.update({f: {'uv': uv(dx, dz), 'texture': '#t'} for f in ('up', 'down')})
    e = {'from': frm, 'to': to, 'faces': faces}
    if rot: e['rotation'] = rot
    return e

def doll():
    return [
        box([6, 11, 6], [10, 15, 10], 'straw', 1),                      # head
        box([7.3, 15, 7.3], [8.7, 15.6, 8.7], 'rope'),                  # top knot
        box([6, 5.5, 6.5], [10, 11, 9.5], 'straw', 2),                  # body
        box([5.8, 10.2, 6.3], [10.2, 11, 9.7], 'rope'),                 # neck binding
        box([5.8, 6.2, 6.3], [10.2, 7, 9.7], 'rope', 3),                # waist binding
        box([1.5, 8.5, 7], [6, 10, 8.5], 'straw_side', 1),             # arms
        box([10, 8.5, 7], [14.5, 10, 8.5], 'straw_side', 3),
        box([2.6, 8.3, 6.8], [3.4, 10.2, 8.7], 'rope'),                 # wrist bindings
        box([12.6, 8.3, 6.8], [13.4, 10.2, 8.7], 'rope', 2),
        box([6.2, 0.5, 7], [7.8, 5.5, 8.5], 'straw', 4),                # legs
        box([8.2, 0.5, 7], [9.8, 5.5, 8.5], 'straw', 5),
        box([6, 1.6, 6.8], [8, 2.4, 8.7], 'rope'),                      # ankle bindings
        box([8, 1.6, 6.8], [10, 2.4, 8.7], 'rope', 1),
        box([7.75, 15.6, 7.75], [8.25, 17.2, 8.25], 'tuft'),            # straw sticking out of the knot
        box([7.75, 15.6, 7.75], [8.25, 16.8, 8.25], 'tuft', rot={'angle': 22.5, 'axis': 'z', 'origin': [8, 15.6, 8]}),
        box([7.75, 15.6, 7.75], [8.25, 16.8, 8.25], 'tuft', rot={'angle': -22.5, 'axis': 'x', 'origin': [8, 15.6, 8]}),
        box([1, 8.9, 7.5], [1.5, 9.6, 8], 'tuft'),                       # frayed hands
        box([14.5, 8.9, 7.5], [15, 9.6, 8], 'tuft'),
    ]

def nail():  # driven straight through the chest, head in front, tip out the back
    return [
        box([7.65, 8.25, 5.6], [8.35, 8.95, 10.3], 'metal'),
        box([7.2, 7.8, 10.3], [8.8, 9.4, 10.7], 'nailhead'),
        box([7.2, 7.2, 9.5], [8.8, 8.2, 9.55], 'blood'),
        box([7.5, 6.4, 9.5], [8.1, 7.2, 9.55], 'blood'),
        box([7.4, 7.6, 6.45], [8.6, 8.4, 6.5], 'blood'),
    ]

DISPLAY = {
    'thirdperson_righthand': {'rotation': [0, 90, 0], 'translation': [0, 2.5, 1], 'scale': [0.5, 0.5, 0.5]},
    'thirdperson_lefthand': {'rotation': [0, 90, 0], 'translation': [0, 2.5, 1], 'scale': [0.5, 0.5, 0.5]},
    'firstperson_righthand': {'rotation': [0, -90, 10], 'translation': [1.13, 3.2, 1.13], 'scale': [0.6, 0.6, 0.6]},
    'firstperson_lefthand': {'rotation': [0, -90, 10], 'translation': [1.13, 3.2, 1.13], 'scale': [0.6, 0.6, 0.6]},
    'ground': {'translation': [0, 2, 0], 'scale': [0.5, 0.5, 0.5]},
    'gui': {'rotation': [15, -30, 0], 'translation': [0, -0.5, 0], 'scale': [0.85, 0.85, 0.85]},
    'head': {'translation': [0, 13, 7], 'scale': [1, 1, 1]},
    'fixed': {'rotation': [0, 180, 0], 'scale': [0.75, 0.75, 0.75]},
}
TEX = {'t': 'spiritarts:item/straw_doll_model', 'particle': 'spiritarts:item/straw_doll'}

def write(name, elements, extra=None):
    m = {'textures': TEX, 'display': DISPLAY, 'elements': elements}
    if extra: m.update(extra)
    with open('\\\\?\\' + os.path.abspath(OUT + name + '.json'), 'w', encoding='utf-8') as f:
        json.dump(m, f, indent=1)

write('straw_doll', doll(), {'overrides': [{'predicate': {'spiritarts:pinned': 1}, 'model': 'spiritarts:item/straw_doll_pinned'}]})
write('straw_doll_pinned', doll() + nail())
print('wrote straw_doll.json, straw_doll_pinned.json')
