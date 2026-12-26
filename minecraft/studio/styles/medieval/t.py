"""Watch tower: a buttressed stone foot, a plain plastered shaft with stone corners, a wide timber lookout on top, and a low house leaning on its side."""
from roofs3 import *
from grow import *
import random
b=B(); p=b.p; C='cobblestone'
def rough(x,y,z):
    r=random.Random(f't{x//2}{y}{z//2}').random(); return STONE if r<.5 else C if r<.8 else 'andesite'
def bx(y,z,x0,x1):
    for x in range(x0,x1+1): p(x,y,z,log(LOG,'x'))
def bz(y,x,z0,z1):
    for z in range(z0,z1+1): p(x,y,z,log(LOG,'z'))
# ---------- shaft, 9 x 9
for y in range(0,20):
    for x in range(4,13):
        for z in range(2,11):
            if x in(4,12) or z in(2,10):
                cor=x in(4,12) and z in(2,10); near=(x in(5,11) and z in(2,10)) or (x in(4,12) and z in(3,9))
                p(x,y,z,rough(x,y,z) if y<9 and not cor else STONE if y<16 and cor else WALL)
            elif y%4==0: p(x,y,z,FL)
# foot: a sloped skirt and buttresses that step back
for x in range(4,13): p(x,0,11,st(STB,'north')); p(x,0,1,st(STB,'south'))
for z in range(2,11): p(3,0,z,st(STB,'east'))
for x,z,f in((4,11,'north'),(12,11,'north'),(4,1,'south'),(12,1,'south'),(3,2,'east'),(3,10,'east')):
    for y in range(0,6): p(x,y,z,STONE)
    p(x,6,z,st(STB,f)); dx,dz={'north':(0,1),'south':(0,-1),'east':(-1,0)}[f]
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
# a beam between the two plaster floors; each window has its own posts, lintel and sill
for x in range(5,12): p(x,12,10,log(LOG,'x')); p(x,12,2,log(LOG,'x'))
for z in range(3,10): p(4,12,z,log(LOG,'z')); p(12,12,z,log(LOG,'z'))
for z,o,f in((10,11,'north'),(2,1,'south')):
    for y in(10,14): p(8,y,z,PANE); p(8,y+1,z,PANE) if y==14 else None
    for x in(7,9):
        for y in(9,10,11,13,14,15): p(x,y,z,LOG)
    p(8,9,z,PANE); p(8,11,z,log(LOG,'x')); p(8,13,o,st(BM,f,'top'))
p(8,5,2,'iron_bars'); p(8,2,2,'iron_bars')
p(4,6,6,'iron_bars'); p(4,14,6,PANE); p(4,15,6,PANE); p(12,14,6,PANE); p(12,15,6,PANE)
# the sides are framed like the front
for x in(4,12):
    for z in(5,7):
        for y in(9,10,11,13,14,15): p(x,y,z,LOG)
p(4,9,6,PANE); p(4,10,6,PANE); p(4,11,6,log(LOG,'z')); p(3,13,6,st(BM,'east','top'))
# open shutters on the posts, so a narrow window reads as one from the street
for y in(9,10,14,15):
    for x in(7,9): p(x,y,11,td(SH,'south')); p(x,y,1,td(SH,'north'))
    for z in(5,7):
        p(3,y,z,td(SH,'west'))
        if y>13: p(13,y,z,td(SH,'east'))
# ---------- timber lookout, one step out all round
for y in(16,20): bx(y,11,3,13); bx(y,1,3,13); bz(y,3,2,10); bz(y,13,2,10)
b.box(5,16,3,11,16,9,FL); b.box(4,20,2,12,20,10,FL)
for y in(17,18,19):
    for x in(3,6,10,13): p(x,y,11,LOG); p(x,y,1,LOG)
    for z in(4,8): p(3,y,z,LOG); p(13,y,z,LOG)
for x in(3,6,10,13): p(x,15,11,st(BM,'north','top')); p(x,15,1,st(BM,'south','top'))
for x in(4,12):
    for z,f in((11,'north'),(1,'south')): p(x,15,z,LOG); p(x,14,z,st(BM,f,'top'))
for z in(4,8): p(3,15,z,LOG); p(3,14,z,st(BM,'east','top')); p(13,15,z,LOG); p(13,14,z,st(BM,'west','top'))
for x in(7,9):
    for y in(18,19): p(x,y,10,PANE); p(x,y,1,td(SH,'north'))
for y in(18,19): p(8,y,2,PANE)
for y in(18,19): p(8,y,10,PANE)
for x in(7,8,9): p(x,17,11,st(BM,'north','top'))
for z in(5,7):
    for y in(18,19): p(13,y,z,td(SH,'east')); p(3,y,z,td(SH,'west'))
for x in(12,4):
    for y in(18,19): p(x,y,6,PANE)
for x in(3,6,10,13): p(x,19,12,st(BM,'north','top')); p(x,19,0,st(BM,'south','top'))
# ---------- bell shaped roof with one dormer over the big window
P=[34,31,29,27,25,23,22,21]
H=Hip(b,8,6,P,6)
p(8,34,6,ED+'_wall'); p(8,35,6,ED+'_wall')
dormer(b,H.top,8,8,11,26)
# ---------- the house at its side: stone below, one timber floor, gable to the right
b.box(13,0,3,18,3,9,rough); b.box(13,1,4,17,3,8,None); b.box(13,0,4,17,0,8,FL); b.box(13,4,4,18,4,8,FL)
for z in range(3,10): p(19,0,z,st(STB,'west'))
for x in range(13,19): p(x,0,10,st(STB,'north')) if x>13 else None; p(x,0,2,st(STB,'south')) if x>13 else None
for y in(4,8): bx(y,10,13,19); bx(y,2,13,19); bz(y,19,3,9)
b.box(13,8,3,18,8,9,FL)
for y in(5,6,7):
    for x in range(13,19): p(x,y,9,WALL); p(x,y,3,WALL)
    for z in range(3,10): p(18,y,z,WALL)
    for z in(2,6,10): p(19,y,z,LOG)
    for z in(2,10): p(16,y,z,LOG)
for x in(16,19): p(x,3,10,st(BM,'north','top')); p(x,3,2,st(BM,'south','top'))
for z in(6,): p(19,3,z,st(BM,'west','top'))
for y in(6,7): p(14,y,9,PANE)
for x in(13,15):
    for y in(6,7): p(x,y,10,td(SH,'south'))
for y in(6,7):
    p(18,y,8,PANE)
    for z in(7,9): p(19,y,z,td(SH,'east'))
bend(b,'east',19,7,3,5); bend(b,'south',10,7,17,18)
for x in(14,15): p(x,2,9,PANE); p(x,3,9,log(LOG,'x')); p(x,1,10,st(STB,'north','top'))
W=Roofs3(b,[dict(axis='x',c=6,neg=[13.5,13,11,10,9.5,9],pos=[13.5,13,11,10,9.5,9],a0=13,a1=20,edge=(20,),sag=lambda a:0)])
for z in range(3,10):
    for y in range(9,W.seen[(18,z)]): p(18,y,z,WALL)
for z in(4,8):
    for y in range(9,min(W.seen[(19,z)],W.seen[(20,z)])): p(19,y,z,LOG)
for z in range(1,12):
    for y in list(W.col[(19,z)][1]):
        if y<W.seen[(19,z)] and y>8 and z not in(4,8): p(19,y,z,None)
for y in(10,11): p(18,y,6,PANE)
# ---------- the chimney both parts share: broad at the foot, up past the house roof
b.box(16,0,1,18,5,2,shaft); b.box(17,6,1,18,15,2,shaft); p(16,6,1,st(C,'east')); p(16,6,2,st(C,'east'))
fire=smoke(b,17,18,1,2,15)
# ---------- life
for q in((20,0,4),(20,0,5),(20,0,6),(20,1,5)): p(*q,'spruce_log[axis=x]')
for q in((14,0,11),(15,0,11),(2,0,6),(2,0,7),(20,0,8)): p(*q,leaf('azalea' if q[0]%2 else 'flowering_azalea'))
p(17,0,11,'barrel[facing=up]'); p(18,0,11,'barrel[facing=south]'); p(17,1,11,'barrel[facing=up]') if 0 else None
W.wet={(x,W.col[(x,z)][0],z) for (x,z) in W.col if x==13}; H.wet={(x,H.top(x,z),z) for (x,z) in H.col if (x<=3 and 4<=z<=8) or (z>=10 and 11<=x<=13)}
webs(b,[(14,3,2),(5,15,11),(13,15,9),(3,15,3)])
b.old={**fire,(9,9,11):None,(9,10,11):None,(7,14,1):None,(7,15,1):None,(3,14,7):None,(3,15,7):None,(15,6,10):None,(15,7,10):None,(13,18,7):None,(13,19,7):None,(3,18,5):None,(3,19,5):None,(7,18,1):None,(7,19,1):None,(19,6,7):None,(19,7,7):None}
for q in((8,1,11),(4,1,12)): b.old[q]='moss_carpet' if q[1]==1 else None
for q in((2,1,6),(2,1,7),(2,2,7),(3,1,7),(3,1,8),(5,0,12),(5,1,11),(6,1,11),(20,0,3),(20,0,7)): b.old[q]='azalea_leaves[persistent=true]'
# ---------- wider: the house at its side gets longer, one stretch at a time
def section(x0,w,ground,kind,rear,roof=False):
    x1=x0+w-1; m=x0+w//2; splice(b,[H,W],'x',x0,[15]*w,keep=[H]); spans(b)['x'].append((x0,x1))
    wipe(b,x0,x1,0,8,0,12,lambda v:not v.startswith(ED)); wipe(b,x0,x1,15,60,-9,30)
    b.box(x0,0,3,x1,3,9,rough); b.box(x0,1,4,x1,3,8,None); b.box(x0,0,4,x1,0,8,FL)
    for x in range(x0,x1+1): p(x,0,10,st(STB,'north')); p(x,0,2,st(STB,'south'))
    for y in(4,8): bx(y,10,x0,x1); bx(y,2,x0,x1); b.box(x0,y,3,x1,y,9,FL)
    for z in(3,9):
        for x in range(x0,x1+1): 
            for y in(5,6,7): p(x,y,z,WALL)
    for z,o,k,f in((9,10,kind,'south'),(3,2,rear,'north')):
        for y in(5,6,7): p(x0,y,o,LOG)
        if k=='plain': bend(b,f,o,7,x0+1,x1)
        for u in lights(x0,w,k)[0]:
            for y in(6,7): p(u,y,z,PANE)
            if k=='wide' and z==9: p(u,5,o,leaf('azalea' if u==m else 'flowering_azalea'))
        for u in lights(x0,w,k)[1]:
            for y in(6,7): p(u,y,o,td(SH,f))
    p(x0,3,10,st(BM,'north','top')); p(x0,3,2,st(BM,'south','top'))
    if ground=='window':
        for u in(m-1,m,m+1): p(u,2,9,PANE); p(u,3,9,log(LOG,'x')); p(u,1,10,st(STB,'north','top'))
    for u in lights(x0,w,'win')[0]:
        if ground in('bars','wood'): p(u,2,9,'iron_bars')
        p(u,2,3,'iron_bars')
    if ground=='wood':
        for q in((m-1,0,11),(m,0,11),(m,1,11)): p(*q,'spruce_log[axis=x]')
        p(m+1,0,11,'barrel[facing=up]')
    for q in((m,3,6),(m,7,6)): p(*q,'lantern[hanging=true]')
    return x0+w
at=16
at=section(at,4,'bars','plain','win')
at=section(at,6,'window','wide','plain')
at=section(at,5,'wood','win','plain')
p(30,11,6,'lantern[hanging=true]'); b.floors=[0,4,8,12,16]
for f,at_,y0 in(('north',2,9),('south',10,9),('west',4,9),('east',12,13)): setback(b,f,at_,y0,15)  # on the east the house's roof runs into the lower panels
finish(b,[H,W],'t'); save(b,'t')
