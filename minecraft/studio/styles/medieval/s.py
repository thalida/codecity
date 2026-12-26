"""Tall tower, NAME u for 6 to 9 floors, v for 10 and up: the watch tower alone, with whole plaster floors in the shaft that repeat."""
import sys
NAME=sys.argv[1]; UP=12
from roofs3 import *
import random
b=B(); p=b.p; C='cobblestone'
def rough(x,y,z):
    r=random.Random(f't{x//2}{y}{z//2}').random(); return STONE if r<.5 else C if r<.8 else 'andesite'
def bx(y,z,x0,x1):
    for x in range(x0,x1+1): p(x,y,z,log(LOG,'x'))
def bz(y,x,z0,z1):
    for z in range(z0,z1+1): p(x,y,z,log(LOG,'z'))
# ---------- shaft, 9 x 9
for y in range(0,20+UP):
    for x in range(4,13):
        for z in range(2,11):
            if x in(4,12) or z in(2,10):
                cor=x in(4,12) and z in(2,10); near=(x in(5,11) and z in(2,10)) or (x in(4,12) and z in(3,9))
                p(x,y,z,rough(x,y,z) if y<9 and not cor else STONE if y<16+UP and cor else WALL)
            elif y%4==0: p(x,y,z,FL)
# foot: a sloped skirt and buttresses that step back
for x in range(4,13): p(x,0,11,st(STB,'north')); p(x,0,1,st(STB,'south'))
for z in range(2,11): p(3,0,z,st(STB,'east')); p(13,0,z,st(STB,'west'))
for x,z,f in((4,11,'north'),(12,11,'north'),(4,1,'south'),(12,1,'south'),(3,2,'east'),(3,10,'east'),(13,2,'west'),(13,10,'west')):
    for y in range(0,6): p(x,y,z,STONE)
    p(x,6,z,st(STB,f)); dx,dz={'north':(0,1),'south':(0,-1),'east':(-1,0),'west':(1,0)}[f]
    for y in(0,1,2): p(x+dx,y,z+dz,STONE)
    p(x+dx,3,z+dz,st(STB,f))
# a stone band where the plaster starts
for x in range(3,14): p(x,8,11,sl(STB,'top')); p(x,8,1,sl(STB,'top'))
for z in range(2,11): p(3,8,z,sl(STB,'top')); p(13,8,z,sl(STB,'top'))
# ---------- entrance: arched, with a small gabled canopy on beams
p(8,1,9,'spruce_door[facing=north,half=lower]'); p(8,2,9,'spruce_door[facing=north,half=upper]'); p(8,1,10,None); p(8,2,10,None); p(8,3,9,STONE); p(8,0,10,STONE); p(8,0,9,STONE)
for x in(7,9):
    for y in(1,2): p(x,y,9,STONE)
for x in(7,9):
    for y in(1,2,3): p(x,y,10,STONE)
for x in(6,10):  # the little roof rests on beams at its edges, clear of the door
    p(x,3,11,log(LOG,'z')); p(x,3,12,log(LOG,'z'))
p(8,3,10,'chiseled_stone_bricks')
for z in(11,12):
    S_=ED
    p(6,4,z,st(ED,'east')); p(7,4,z,EDP); p(7,5,z,st(S_,'east')); p(8,5,z,EDP); p(8,6,z,sl(ED)); p(9,5,z,st(S_,'west')); p(9,4,z,EDP); p(10,4,z,st(ED,'west'))
p(7,4,12,st(ED,'west','top')); p(9,4,12,st(ED,'east','top')); p(8,4,11,LOG)
for x in(6,10): p(x,2,11,'lantern[hanging=true]')  # against the wall, so neither hangs in front of the door from the side
for x in(7,8,9): p(x,0,11,STONE); p(x,0,12,st(STB,'north'))
# ---------- few windows in the shaft, all above the door
def ring(y):
    for x in range(5,12): p(x,y,10,log(LOG,'x')); p(x,y,2,log(LOG,'x'))
    for z in range(3,10): p(4,y,z,log(LOG,'z')); p(12,y,z,log(LOG,'z'))
SIDES=[(10,11,'south'),(2,1,'north')]
def window(y,front=1,sides=1,low=0):
    """A plaster floor from y: a narrow window two high between posts, with open shutters; three rows in all."""
    rows=(y,y+1) if low else (y+1,y+2); rest=y+2 if low else y
    if front:
        for z,o,f in SIDES:
            for x in(7,9):
                for q in range(y,y+3): p(x,q,z,LOG)
                for q in rows: p(x,q,o,td(SH,f))
            for q in rows: p(8,q,z,PANE)
            p(8,rest,z,log(LOG,'x'))
            if not low: p(8,rest,o,st(BM,'north' if o==11 else 'south','top'))
    if sides:
        for x,o,f in((4,3,'west'),(12,13,'east')):
            for z in(5,7):
                for q in range(y,y+3): p(x,q,z,LOG)
                for q in rows: p(o,q,z,td(SH,f))
            for q in rows: p(x,q,6,PANE)
            p(x,rest,6,log(LOG,'z'))
            if not low: p(o,rest,6,st(BM,'east' if o==3 else 'west','top'))
def panel(y):
    """A plaster floor from y without a window: one post in the middle of each wall and stepped braces."""
    for z in(2,10):
        for q in range(y,y+3): p(8,q,z,LOG)
        for x,f in((7,'east'),(9,'west')): p(x,y+2,z,st(BM,f,'top')); 
    for x in(4,12):
        for q in range(y,y+3): p(x,q,6,LOG)
        for z,f in((5,'south'),(7,'north')): p(x,y+2,z,st(BM,f,'top'))
window(9,low=1); ring(12)
# each of these ends in its own beam, so any number of them stack
def pair(y):
    """A plaster floor from y with two small windows in each wall and a post between them."""
    for z,o,f in SIDES:
        for q in range(y,y+3): p(8,q,z,LOG)
        for x in(6,10):
            for q in(y+1,y+2): p(x,q,z,PANE)
            p(x,y,z,log(LOG,'x')); p(x,y,o,leaf('azalea' if x==6 else 'flowering_azalea'))
        for x in(7,9): p(x,y+2,z,st(BM,'east' if x==7 else 'west','top'))
    for x,o,i in((4,3,'east'),(12,13,'west')):  # here the sides get the small room, so it winds round the tower
        for z in(4,8):
            for q in range(y,y+3): p(x,q,z,LOG)
            for q in(y+1,y+2): p(o,q,z,LOG)
        for z in(5,6,7):
            for q in(y+1,y+2): p(o,q,z,PANE); p(x,q,z,None)
            p(x,y,z,log(LOG,'z'))
        for z in range(4,9): p(o,y,z,st(BM,i,'top')); p(o,y+3,z,st(RF,i))
def panel_side(y):
    for x in(4,12):
        for q in range(y,y+3): p(x,q,6,LOG)
        for z,f in((5,'south'),(7,'north')): p(x,y+2,z,st(BM,f,'top'))
def bay(y):
    """A floor from y with a small room standing out on brackets, front and back, under its own ledge."""
    for z,o,f in SIDES:
        i='north' if o==11 else 'south'
        for x in(6,10):
            for q in range(y,y+3): p(x,q,z,LOG)
            for q in(y+1,y+2): p(x,q,o,LOG)
        for x in(7,8,9):
            for q in(y+1,y+2): p(x,q,o,PANE); p(x,q,z,None)
            p(x,y,z,log(LOG,'x'))
        for x in range(6,11): p(x,y,o,st(BM,i,'top')); p(x,y+3,o,st(RF,i))
    panel_side(y)
window(13); ring(16); bay(17); ring(20); pair(21); ring(24)
window(13+UP); shaftback(b,8,6,4,9,15+UP)
p(8,5,2,'iron_bars'); p(8,2,2,'iron_bars'); p(4,6,6,'iron_bars'); p(12,6,6,'iron_bars')
# ---------- timber lookout, one step out all round
for y in(16+UP,20+UP): bx(y,11,3,13); bx(y,1,3,13); bz(y,3,2,10); bz(y,13,2,10)
b.box(5,16+UP,3,11,16+UP,9,FL); b.box(4,20+UP,2,12,20+UP,10,FL)
for y in(17+UP,18+UP,19+UP):
    for x in(3,6,10,13): p(x,y,11,LOG); p(x,y,1,LOG)
    for z in(4,8): p(3,y,z,LOG); p(13,y,z,LOG)
for x in(3,6,10,13): p(x,15+UP,11,st(BM,'north','top')); p(x,15+UP,1,st(BM,'south','top'))
for x in(4,12):
    for z,f in((11,'north'),(1,'south')): p(x,15+UP,z,LOG); p(x,14+UP,z,st(BM,f,'top'))
for z in(4,8): p(3,15+UP,z,LOG); p(3,14+UP,z,st(BM,'east','top')); p(13,15+UP,z,LOG); p(13,14+UP,z,st(BM,'west','top'))
for x in(7,9):
    for y in(18+UP,19+UP): p(x,y,10,PANE); p(x,y,1,td(SH,'north'))
for y in(18+UP,19+UP): p(8,y,2,PANE)
for y in(18+UP,19+UP): p(8,y,10,PANE)
for x in(7,8,9): p(x,17+UP,11,st(BM,'north','top'))
for z in(5,7):
    for y in(18+UP,19+UP): p(13,y,z,td(SH,'east')); p(3,y,z,td(SH,'west'))
for x in(12,4):
    for y in(18+UP,19+UP): p(x,y,6,PANE)
for x in(3,6,10,13): p(x,19+UP,12,st(BM,'north','top')); p(x,19+UP,0,st(BM,'south','top'))
# ---------- bell shaped roof with one dormer over the big window
P=[v+UP for v in(34,31,29,27,25,23,22,21)]
H=Hip(b,8,6,P,6)
p(8,34+UP,6,ED+'_wall'); p(8,35+UP,6,ED+'_wall')
dormer(b,H.top,8,8,11,26+UP)
# ---------- a chimney from the lookout's hearth, out through the back of the roof
b.box(11,21+UP,3,12,30+UP,4,shaft); fire=smoke(b,11,12,3,4,30+UP)
# ---------- life
for q in((2,0,6),(2,0,7),(14,0,4),(14,0,5),(14,0,9)): p(*q,leaf('azalea' if q[2]%2 else 'flowering_azalea'))
p(11,0,12,'barrel[facing=up]'); p(5,0,12,'barrel[facing=south]')
H.wet={(x,H.top(x,z),z) for (x,z) in H.col if (x<=3 and 4<=z<=8) or (z>=10 and 11<=x<=13)}
webs(b,[(5,15+UP,11),(13,15+UP,9),(3,15+UP,3)])
b.old={**fire,(9,9,11):None,(9,10,11):None,(7,14+UP,1):None,(7,15+UP,1):None,(3,14+UP,7):None,(3,15+UP,7):None,(13,18+UP,7):None,(13,19+UP,7):None,(7,18+UP,1):None,(7,19+UP,1):None}
for q in((8,1,11),(4,1,12)): b.old[q]='moss_carpet'
for q in((2,1,6),(2,1,7),(2,2,7),(3,1,7),(3,1,8),(5,1,11),(6,1,11),(14,0,6)): b.old[q]='azalea_leaves[persistent=true]'
from grow import *
spans(b)['y']+=[(13,16),(17,20),(21,24)]; b.floors=list(range(0,16+UP+1,4))
finish(b,[H],NAME); save(b,NAME)
