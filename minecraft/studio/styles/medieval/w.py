"""Great tower for the tallest files: a broad stone foot with four corner turrets, timber floors between them, a roofed step, a narrower shaft and a wide lookout."""
from roofs3 import *
from grow import *
import random
b=B(); C='cobblestone'; X=Z=13
OUTW={'s':(0,1),'n':(0,-1),'e':(1,0),'w':(-1,0)}; IN={'s':'north','n':'south','e':'west','w':'east'}; FACE={'s':'south','n':'north','e':'east','w':'west'}
SIDE={'s':('west','east'),'n':('west','east'),'e':('north','south'),'w':('north','south')}
def f(s,u,y,d,v):
    """One block on a side: u along it, d out from the tower's middle."""
    i,j=OUTW[s]; b.p(X+(u if j else i*d),y,Z+(u if i else j*d),v)
def rough(x,y,z):
    r=random.Random(f'w{x//2}{y}{z//2}').random(); return STONE if r<.5 else C if r<.8 else 'andesite'
def ring(y,d,to):
    for s in OUTW:
        for u in range(-to,to+1): f(s,u,y,d,log(LOG,'x' if s in 'sn' else 'z'))
def tube(d,y0,y1,wall):
    for y in range(y0,y1+1):
        for x in range(-d,d+1):
            for z in range(-d,d+1):
                e=max(abs(x),abs(z))==d
                b.p(X+x,y,Z+z,wall(x,y,z) if e else FL if y%4==0 else None)
# ---------- stone foot, 17 x 17, two floors
tube(8,0,8,lambda x,y,z:STONE if y==8 else rough(x,y,z))
for s in OUTW:
    for u in range(-7,8): f(s,u,0,9,st(STB,IN[s])); f(s,u,8,9,sl(STB,'top'))
    for u in(-4,4):
        for y in range(0,6): f(s,u,y,9,STONE)
        f(s,u,6,9,st(STB,IN[s])); f(s,u,3,10,st(STB,IN[s]))
        for y in(0,1,2): f(s,u,y,10,STONE)
    if s!='s':
        for y in(2,5,6): f(s,0,y,8,'iron_bars')
        for u in(-1,1):
            for y in(5,6): f(s,u,y,8,STONE)
        f(s,0,7,8,'chiseled_stone_bricks'); f(s,0,4,9,sl(STB,'top'))
# ---------- timber floors between the turrets: beams and posts in front, panels one block behind
tube(7,9,20,lambda x,y,z:FL if y%4==0 else WALL)
for y in(12,16,20): ring(y,8,7)
def posts(y):
    for s in OUTW:
        for u in(-5,-2,2,5):
            for q in range(y,y+3): f(s,u,q,8,LOG)
def broad(y):
    """A wide window with a flower box in the middle, plain panels with curved corners beside it."""
    posts(y)
    for s in OUTW:
        lo,hi=SIDE[s]
        for u in(-1,0,1):
            for q in(y+1,y+2): f(s,u,q,7,PANE)
            f(s,u,y,8,leaf('azalea' if u==0 else 'flowering_azalea'))
        for a,c in((-4,-3),(3,4)): f(s,a,y+2,8,st(BM,lo,'top')); f(s,c,y+2,8,st(BM,hi,'top'))
def narrow(y):
    """Two narrow windows with shutters, and a braced post in the middle."""
    posts(y)
    for s in OUTW:
        lo,hi=SIDE[s]
        for u in(-1,1):
            for q in(y,y+1): f(s,u,q,7,PANE)
            f(s,u,y+2,8,st(BM,lo if u>0 else hi,'top'))
        for q in range(y,y+3): f(s,0,q,8,LOG)
        for u in(-2,2):
            for q in(y,y+1): f(s,u,q,9,td(SH,FACE[s]))
broad(9); narrow(13); broad(17)
for s in OUTW:
    for u in(-5,-2,2,5): f(s,u,19,9,st(BM,IN[s],'top'))
# ---------- the step: a skirt of roof up to the narrower shaft
S1=Hip(b,X,Z,[25]*6+[25,23,22,21.5,21],8)
for y in(21,22,23):
    for x in range(-7,8):
        for z in range(-7,8):
            if max(abs(x),abs(z))>5 and (X+x,y,Z+z) not in b.d and any((X+x,q,Z+z) in b.d for q in(y+1,y+2,y+3)): b.p(X+x,y,Z+z,FL)
# ---------- corner turrets
T=[(X+i*8,Z+j*8,i,j) for i in(-1,1) for j in(-1,1)]
def D(dx,dz): return max(abs(dx),abs(dz),(abs(dx)+abs(dz))*.75)
R5=range(-5,6)
for cx,cz,i,j in T:
    for x in R5:
        for z in R5:
            if x*i>=1 and z*j>=1 and D(x,z)>2.3:  # the skirt ends against the turret
                for y in(19,20,21,22): b.p(cx+x,y,cz+z,None)
            if D(x,z)<=2.3:
                for y in range(0,24): b.p(cx+x,y,cz+z,(STONE if y in(8,20,23) else rough(cx+x,y,cz+z)) if D(x,z)>=1.6 else FL)
            elif D(x,z)<=3.1 and (x*i>=1 or z*j>=1) and (cx+x,0,cz+z) not in b.d:
                g=('west' if x>0 else 'east') if abs(x)>=abs(z) else ('north' if z>0 else 'south'); b.p(cx+x,0,cz+z,st(C,g))
    for y in(10,11,14,15,18,19): b.p(cx+2*i,y,cz,'iron_bars'); b.p(cx,y,cz+2*j,'iron_bars')
    RAD=[3.1,2.3,2.3,1.6,1.6,1,.1,.1]
    for k,r in enumerate(RAD):
        nx=RAD[k+1] if k+1<len(RAD) else -1
        for x in R5:
            for z in R5:
                if D(x,z)>r or max(abs(cx+x-X),abs(cz+z-Z))<=5: continue
                g=('west' if x>0 else 'east') if abs(x)>=abs(z) else ('north' if z>0 else 'south')
                if D(x,z)<=nx or r<.5: v=RFP
                elif k==0: v=sl(ED)
                else: v=st(RF,g)[:-1]+(corner(x,z) or ']')
                b.p(cx+x,24+k,cz+z,v)
    b.p(cx,32,cz,ED+'_wall')
# ---------- the narrower shaft, 11 x 11 with stone corners
tube(5,21,52,lambda x,y,z:STONE if abs(x)==abs(z) else WALL)
def mid(y,kind):
    for s in OUTW:
        lo,hi=SIDE[s]
        if kind=='win':
            for u in(-1,1):
                for q in range(y,y+3): f(s,u,q,5,LOG)
                for q in(y+1,y+2): f(s,u,q,6,td(SH,FACE[s]))
            for q in(y+1,y+2): f(s,0,q,5,PANE)
            f(s,0,y,5,log(LOG,'x' if s in 'sn' else 'z')); f(s,0,y,6,st(BM,IN[s],'top'))
        else:
            for u in(-2,2):
                for q in range(y,y+3): f(s,u,q,5,LOG)
            f(s,-1,y+2,5,st(BM,lo,'top')); f(s,1,y+2,5,st(BM,hi,'top')); f(s,-3,y+2,5,st(BM,hi,'top')); f(s,3,y+2,5,st(BM,lo,'top'))
for y in range(24,48,4): ring(y,5,4)
for y,k in((25,'panel'),(29,'win'),(33,'win'),(37,'panel'),(41,'win'),(45,'win')): mid(y,k)
# ---------- lookout, one step out all round
for cx in(-5,5):
    for cz in(-5,5):
        for y in(49,50,51): b.p(X+cx,y,Z+cz,WALL)
for y in(48,52): ring(y,6,6)
for s in OUTW:
    for u in(-6,-2,2,6):
        for q in(49,50,51): f(s,u,q,6,LOG)
        f(s,u,47,6,st(BM,IN[s],'top')); f(s,u,51,7,st(BM,IN[s],'top'))
    for u in(-1,0,1):
        for q in(50,51): f(s,u,q,5,PANE)
        f(s,u,49,6,st(BM,IN[s],'top'))
    for u in(-4,4):
        f(s,u-1,51,6,st(BM,SIDE[s][0],'top')); f(s,u+1,51,6,st(BM,SIDE[s][1],'top'))
H=Hip(b,X,Z,[71,67,64,61,59,57,55,54,53],7)
b.p(X,71,Z,ED+'_wall'); b.p(X,72,Z,ED+'_wall'); b.p(X,73,Z,ED+'_fence')
dormer(b,H.top,X,Z+2,Z+6,58)
# ---------- entrance: arched, up broad steps, under a gabled canopy on beams
def q(x,y,z,v): b.p(x-8+X,y,z-10+Z+8,v)
q(8,1,9,'spruce_door[facing=north,half=lower]'); q(8,2,9,'spruce_door[facing=north,half=upper]'); q(8,1,10,None); q(8,2,10,None); q(8,3,9,STONE); q(8,0,10,STONE); q(8,0,9,STONE)
for x in(7,9):
    for y in(1,2): q(x,y,9,STONE)
    for y in(1,2,3): q(x,y,10,STONE)
for x in(6,10):
    for z in(11,12): q(x,3,z,log(LOG,'z'))
    q(x,2,11,'lantern[hanging=true]')
q(8,3,10,'chiseled_stone_bricks')
for z in(11,12):
    q(6,4,z,st(ED,'east')); q(7,4,z,EDP); q(7,5,z,st(ED,'east')); q(8,5,z,EDP); q(8,6,z,sl(ED)); q(9,5,z,st(ED,'west')); q(9,4,z,EDP); q(10,4,z,st(ED,'west'))
q(7,4,12,st(ED,'west','top')); q(9,4,12,st(ED,'east','top')); q(8,4,11,LOG)
for x in(7,8,9): q(x,0,11,STONE); q(x,0,12,st(STB,'north'))
# ---------- life
for k in((X-2,0,Z+11),(X+6,0,Z+10),(X-11,0,Z+3),(X-10,0,Z-1),(X+10,0,Z+1),(X+10,0,Z+2),(X-1,0,Z-10)): b.p(*k,leaf('azalea' if k[2]%2 else 'flowering_azalea'))
b.p(X+2,0,Z+10,'barrel[facing=up]')
H.wet={(x,H.top(x,z),z) for (x,z) in H.col if x-X<=-5 and abs(z-Z)<=2 or z-Z>=5 and 4<=x-X<=6}
S1.wet={(x,S1.top(x,z),z) for (x,z) in S1.col if max(abs(x-X),abs(z-Z))==6}
webs(b,[(X-5,47,Z+6),(X+6,47,Z+5),(X-4,19,Z+9)])
b.old={(X+1,46,Z+6):None,(X+1,47,Z+6):None,(X-2,13,Z+9):None,(X-2,14,Z+9):None,(X-1,30,Z-6):None,(X-1,31,Z-6):None}
for k in((X,1,Z+9),(X-4,4,Z+10)): b.old[k]='moss_carpet' if k[1]==1 else None
b.old={k:v for k,v in b.old.items() if v or k in b.d}
for k in((X-2,0,Z+12),(X-10,0,Z),(X-9,1,Z-1),(X-9,1,Z),(X-10,0,Z+1),(X+9,1,Z+2),(X+10,0,Z+3),(X+3,1,Z+9),(X,0,Z-10)): b.old[k]='azalea_leaves[persistent=true]'

b.floors=list(range(0,49,4)); spans(b)['y']+=[(9,12),(13,16),(33,36),(37,40),(41,44)]
def redo(y,d,to,out):
    for s in OUTW:
        for u in range(-to,to+1):
            for q in(y,y+1,y+2):
                f(s,u,q,d,WALL)
                for o in range(d+1,out+1): f(s,u,q,o,None)
splice(b,[H,S1],'y',17,[13,14,15,16]); spans(b)['y'].append((17,20)); b.floors.append(20)
redo(17,7,5,9); posts(17)
for s in OUTW:  # small windows at the sides, a plain curved panel in the middle
    lo,hi=SIDE[s]
    f(s,-1,19,8,st(BM,lo,'top')); f(s,1,19,8,st(BM,hi,'top'))
    for u in(-3,4):
        for q in(18,19): f(s,u,q,7,PANE)
        f(s,u,17,8,st(BM,IN[s],'top'))
def pair(y):
    redo(y,5,4,6)
    for s in OUTW:
        for u in(-3,-1,1,3):
            for q in range(y,y+3): f(s,u,q,5,LOG)
            for q in(y+1,y+2): f(s,u,q,6,td(SH,FACE[s]))
        for u in(-2,2):
            for q in(y+1,y+2): f(s,u,q,5,PANE)
def bay(y):
    """A little timber bay on each side, standing out on brackets under its own ledge."""
    redo(y,5,4,6)
    for s in OUTW:
        for u in(-2,2):
            for q in(y+1,y+2): f(s,u,q,6,LOG)
        for u in(-1,0,1):
            for q in(y+1,y+2): f(s,u,q,6,PANE); f(s,u,q,5,None)
        for u in(-2,2):
            for q in(y+1,y+2): f(s,u,q,5,LOG)
        for u in range(-2,3): f(s,u,y,6,st(BM,IN[s],'top')); f(s,u,y+3,6,st(RF,IN[s]))
pair(45)
splice(b,[H,S1],'y',49,[41,42,43,44]); spans(b)['y'].append((49,52)); b.floors.append(52); bay(49)
shaftback(b,X,Z,5,29,55)
for s in OUTW: T=Side(b,X,Z,s); dormer(T,lambda u,o:S1.top(*T.at(u,o)),0,6,8,32)
# halfway up, a stage of plain stone with a tall arched opening on each side, between two ledges: it is there at every height
redo(33,5,4,6)
for s in OUTW:
    for u in range(-4,5):
        for q in(33,34,35): f(s,u,q,5,STONE if abs(u)==2 else rough(X+u,q,Z))
        f(s,u,36,5,STONE); f(s,u,36,6,sl(STB,'top')); f(s,u,32,5,STONE)
    for u in(-1,0,1):
        for q in(33,34,35): f(s,u,q,5,'iron_bars')
        f(s,u,33,6,st(STB,IN[s],'top'))
    f(s,-1,35,5,st(STB,SIDE[s][0],'top')); f(s,1,35,5,st(STB,SIDE[s][1],'top'))
    for u in(-3,3): f(s,u,35,6,st(STB,IN[s],'top'))
# a chimney up the back, from the roof of the step to above the tall roof's foot
b.box(X+3,25,Z-7,X+4,66,Z-6,shaft)
b.old.update(smoke(b,X+3,X+4,Z-7,Z-6,66))
finish(b,[H,S1],'w'); save(b,'w')
