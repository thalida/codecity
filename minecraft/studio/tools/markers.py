"""Draws the mod's markers for the game's locator bar, 9 by 9. X is the edge, and the rest are shades the game tints."""
import os,struct,zlib
OUT=os.path.join(os.path.dirname(__file__),'../../mod/src/main/resources/assets/codecity/textures/gui/sprites/hud/locator_bar_dot')
SHADES={'.':(0,0,0,0),'X':(0,0,0,255),'#':(255,255,255,255),'+':(214,214,214,255),'-':(164,164,164,255)}
MARKERS=dict(
gem="""....X....
...X#X...
..X#+-X..
.X##+--X.
X###+---X
.X-+#++X.
..X-#+X..
...X#X...
....X....""",
gate=""".........
.XXXXXXX.
X#######X
X#XXXXX#X
X+X...X+X
X+X...X+X
X+X...X+X
X-X...X-X
XXX...XXX""",
folder_0=""".........
XXXX.....
X##XXXXXX
X#######X
XXXXXXXXX
X+++++++X
X+++++++X
X-------X
XXXXXXXXX""",
folder_1=""".........
.........
.XXX.....
.X#XXXXX.
.X#####X.
.X+++++X.
.X-----X.
.XXXXXXX.
.........""",
folder_2=""".........
.........
.........
..XXXXX..
..X###X..
..X---X..
..XXXXX..
.........
.........""")
def png(rows):
    raw=b''.join(b'\0'+b''.join(bytes(SHADES[c]) for c in row) for row in rows)
    part=lambda kind,data:struct.pack('>I',len(data))+kind+data+struct.pack('>I',zlib.crc32(kind+data))
    head=struct.pack('>IIBBBBB',len(rows[0]),len(rows),8,6,0,0,0)
    return b'\x89PNG\r\n\x1a\n'+part(b'IHDR',head)+part(b'IDAT',zlib.compress(raw))+part(b'IEND',b'')
for name,rows in MARKERS.items(): open(f'{OUT}/{name}.png','wb').write(png(rows.split('\n')))
