"""Draws the mod's markers for the game's locator bar, 9 by 9, and the cursor that drags the big map. X is the edge,
and the rest are shades the game tints."""
import os,struct,zlib
SPRITES=os.path.join(os.path.dirname(__file__),'../../mod/src/main/resources/assets/codecity/textures/gui/sprites')
OUT=f'{SPRITES}/hud/locator_bar_dot'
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
portal="""..XXXXX..
.X#####X.
X##+++##X
X#+---+#X
X#+---+#X
X#+---+#X
X#+---+#X
X#+---+#X
XXXXXXXXX""",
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
MOVE="""......XXX......
.....XX#XX.....
....XX###XX....
....X#####X....
..XXXXX#XXXXX..
.XX#X.X#X.X#XX.
XX##XXX#XXX##XX
X#############X
XX##XXX#XXX##XX
.XX#X.X#X.X#XX.
..XXXXX#XXXXX..
....X#####X....
....XX###XX....
.....XX#XX.....
......XXX......"""
def png(rows):
    raw=b''.join(b'\0'+b''.join(bytes(SHADES[c]) for c in row) for row in rows)
    part=lambda kind,data:struct.pack('>I',len(data))+kind+data+struct.pack('>I',zlib.crc32(kind+data))
    head=struct.pack('>IIBBBBB',len(rows[0]),len(rows),8,6,0,0,0)
    return b'\x89PNG\r\n\x1a\n'+part(b'IHDR',head)+part(b'IDAT',zlib.compress(raw))+part(b'IEND',b'')
for name,rows in MARKERS.items(): open(f'{OUT}/{name}.png','wb').write(png(rows.split('\n')))
os.makedirs(f'{SPRITES}/map',exist_ok=True)
open(f'{SPRITES}/map/move.png','wb').write(png(MOVE.split('\n')))
