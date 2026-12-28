"""Turret house: a plain stone-cornered shaft whose top floor carries two little round turrets, with a steep roof between them."""
from small import *
b=B(); p=b.p; stone=rubble('turret',.5); W=16; T=16; FR=7
# ---------- a stone floor, one step out from the walls above
b.box(1,0,1,W-2,3,FR,stone)
for x in(1,W-2):
    for z in(1,FR):
        for y in range(4): p(x,y,z,STONE)
for x in range(1,W-1): p(x,0,8,st(STB,'north')); p(x,0,0,st(STB,'south'))
door(b,4,FR-1); p(4,1,FR,None); p(4,2,FR,None); p(4,3,FR-1,STONE); p(4,3,FR,'chiseled_stone_bricks'); p(4,0,FR,STONE)
for x in(3,5):
    for y in(0,1,2,3): p(x,y,FR,STONE); p(x,y,FR-1,STONE)
for x in(7,11): p(x,2,FR,'iron_bars')
for x in(2,6): p(x,1,8,AZ)
# ---------- the shaft
for y in range(4,T+4):
    for x in range(2,W-2): p(x,y,FR-1,WALL); p(x,y,2,WALL)
    for z in range(2,FR): p(2,y,z,WALL); p(W-3,y,z,WALL)
    for x in(1,W-2):
        for z in(1,FR): p(x,y,z,STONE)
    for x in(2,W-3): p(x,y,FR-2,STONE)  # or an old corner loses both its walls and you look right through
def ledge(y):
    for x in range(1,W-1):
        for z in(1,FR): p(x,y,z,STONE if x in(1,W-2) else sl(STB))
    for z in range(2,FR): p(1,y,z,sl(STB)); p(W-2,y,z,sl(STB))
def slit(x,y):
    """A narrow window in a stone frame."""
    pane(b,x,FR-1,y+1,y+2)
    for u in(x-1,x+1):
        for q in(y+1,y+2): p(u,q,FR-1,STONE)
    p(x,y+3,FR-1,'chiseled_stone_bricks'); p(x,y,FR,st(STB,'north','top'))
def low(x,y): pane(b,x,FR-1,y+1,y+2); shutters(b,(x-1,x+1),FR,(y+1,y+2)); p(x,y,FR,AZ)
MID=(4,7,11)
ledge(4)
for x in MID: slit(x,4)
for x in MID: low(x,8)
ledge(12); slit(4,12); low(11,12)
for y in(4,8,12):
    for x in MID: pane(b,x,2,y+1,y+2)
    pane(b,W-3,4,y+1,y+2); pane(b,2,4,y+1,y+2)
# ---------- the top floor and its roof
ledge(T); low(4,T); pane(b,8,FR-1,T+1,T+2); pane(b,11,FR-1,T+1,T+2)
P=[T+4+v for v in(8.5,8,5,2,1)]
R=Roofs3(b,[dict(axis='x',c=3,neg=[*P[:3],T+5],pos=P,a0=0,a1=W-1,sag=tips(0,W-1,1))])
ends(b,R,2,W-3,2,FR-1)
for x in(1,W-2): b.box(x,T+4,1,x,R.seen[(x,1)]-1,1,STONE)
for cx,out in((1,-1),(W-2,1)):
    near=[(cx-1,FR),(cx+1,FR),(cx,FR-1),(cx,FR+1)]; square=[(x,z) for x in(cx-1,cx,cx+1) for z in(FR-1,FR,FR+1)]
    for x,z in square:
        for y in range(T,T+12): p(x,y,z,None)
    for x,z in near:
        p(x,T,z,STONE if (x,z)==(cx-out,FR) or z<FR else st(STB,'north' if z>FR else 'east' if out<0 else 'west','top'))
        for y in range(T+1,T+5): p(x,y,z,WALL)
        p(x,T+5,z,STONE)
    for y in(T,T+4,T+5): p(cx,y,FR,STONE)
    pane(b,cx,FR+1,T+2,T+3)
    for x,z in square: p(x,T+6,z,RFP if (x,z)==(cx,FR) else sl(ED) if x!=cx and z!=FR else EDP)
    for y in(7,8):
        for x,z in near: p(x,T+y,z,st(RF,'east' if x<cx else 'west' if x>cx else 'north' if z>FR else 'south') if y==8 else RFP)
        p(cx,T+y,FR,RFP)
    p(cx,T+9,FR,RFP); p(cx,T+10,FR,RFP); p(cx,T+11,FR,ED+'_wall'); p(cx,T+12,FR,ED+'_fence')
b.floors=[0,4,8,12,16]; spans(b)['y']+=[(4,7),(8,11),(12,15)]; spans(b)['x']+=[(6,8),(9,12)]; b.old={}
finish(b,[R],'turret'); save(b,'turret')
