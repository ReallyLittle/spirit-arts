"""Writes the 3D nail, blood nail and hammer item models. Run from the project root: python tools/art/tool_models.py

Built along +Y, then every element is turned -45 degrees about Z so the item lies diagonally like a vanilla tool sprite
(working end up and to the right). The nail's point is the top end; NailRenderer relies on that axis, (0.7071, 0.7071, 0).
"""
import json, os

OUT = 'src/main/resources/assets/spiritarts/models/item/'
TURN = {'angle': -45, 'axis': 'z', 'origin': [8, 8, 8]}
# Shaft-type regions have one column per face (light -> dark) so the sides read as round.
COLS = {'north': 1, 'east': 2, 'south': 0, 'west': 3}

def column_box(frm, to, x0, flip=False):
    """Long thin part: each side face uses one pixel column of a 4-column strip starting at x0."""
    dy = to[1] - frm[1]
    faces = {}
    for f, col in COLS.items():
        u = x0 + col
        faces[f] = {'uv': [u, 0, u + 1, min(dy, 16)], 'texture': '#t'}
    faces['up'] = {'uv': [x0, 0, x0 + 1, 1], 'texture': '#t'}
    faces['down'] = {'uv': [x0 + 3, 0, x0 + 4, 1], 'texture': '#t'}
    return {'from': frm, 'to': to, 'rotation': TURN, 'faces': faces}

def region_box(frm, to, u0, v0, uw, vh):
    faces = {f: {'uv': [u0, v0, u0 + uw, v0 + vh], 'texture': '#t'} for f in ('north', 'east', 'south', 'west', 'up', 'down')}
    return {'from': frm, 'to': to, 'rotation': TURN, 'faces': faces}

def nail():  # head at the bottom, point at the top
    return [
        region_box([6.5, 1.25, 6.5], [9.5, 2.0, 9.5], 4, 0, 4, 4),       # flat head
        column_box([7.5, 2.0, 7.5], [8.5, 12.5, 8.5], 0),                 # square shaft
        region_box([7.65, 12.5, 7.65], [8.35, 13.8, 8.35], 8, 0, 4, 4),  # point
        region_box([7.82, 13.8, 7.82], [8.18, 14.7, 8.18], 8, 0, 1, 1),  # tip
    ]

def hammer():  # handle at the bottom, head at the top
    return [
        column_box([7.25, 0.5, 7.25], [8.75, 12.0, 8.75], 0),              # wooden handle
        region_box([7.05, 0.5, 7.05], [8.95, 4.5, 8.95], 4, 0, 4, 8),      # grip binding
        region_box([4.5, 11.5, 6.75], [11.0, 14.5, 9.25], 8, 0, 8, 8),     # forged head
        region_box([11.0, 11.25, 6.5], [12.25, 14.75, 9.5], 8, 8, 4, 4),   # striking face
        region_box([3.0, 13.0, 7.25], [4.5, 14.75, 8.75], 12, 8, 4, 4),    # claw
        region_box([2.25, 13.75, 7.5], [3.0, 15.25, 8.5], 12, 8, 2, 2),    # claw tip
    ]

HANDHELD = {  # vanilla item/handheld, so it sits in the hand like a tool
    'thirdperson_righthand': {'rotation': [0, -90, 55], 'translation': [0, 4.0, 0.5], 'scale': [0.85, 0.85, 0.85]},
    'thirdperson_lefthand': {'rotation': [0, 90, -55], 'translation': [0, 4.0, 0.5], 'scale': [0.85, 0.85, 0.85]},
    'firstperson_righthand': {'rotation': [0, -90, 25], 'translation': [1.13, 3.2, 1.13], 'scale': [0.68, 0.68, 0.68]},
    'firstperson_lefthand': {'rotation': [0, 90, -25], 'translation': [1.13, 3.2, 1.13], 'scale': [0.68, 0.68, 0.68]},
    'ground': {'translation': [0, 2, 0], 'scale': [0.5, 0.5, 0.5]},
    'gui': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [1.15, 1.15, 1.15]},
    'head': {'rotation': [0, 180, 0], 'translation': [0, 13, 7], 'scale': [1, 1, 1]},
    'fixed': {'rotation': [0, 180, 0], 'scale': [1, 1, 1]},
}

def write(name, elements, tex, particle):
    m = {'gui_light': 'front', 'textures': {'t': tex, 'particle': particle}, 'display': HANDHELD, 'elements': elements}
    with open('\\\\?\\' + os.path.abspath(OUT + name + '.json'), 'w', encoding='utf-8') as f:
        json.dump(m, f, indent=1)

write('nail', nail(), 'spiritarts:item/nail_model', 'spiritarts:item/nail')
write('blood_nail', nail(), 'spiritarts:item/nail_model_blood', 'spiritarts:item/blood_nail')
write('hammer', hammer(), 'spiritarts:item/hammer_model', 'spiritarts:item/hammer_model')
print('wrote nail.json, blood_nail.json, hammer.json')
