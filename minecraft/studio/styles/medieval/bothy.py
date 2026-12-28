"""Bothy: a little round hut under a tall hat of a roof with a bent tip."""
from small import *
b=B(); p=b.p; stone=rubble('bothy',.25); TOP_=8
ROUND={(x,z) for x in range(1,8) for z in range(1,8) if abs(x-4)+abs(z-4)<=4}
RING={(x,z) for x,z in ROUND if any((x+a,z+c) not in ROUND for a,c in((1,0),(-1,0),(0,1),(0,-1)))}
SIDES=((4,7,4,8,'south',1,0),(4,1,4,0,'north',1,0),(7,4,8,4,'east',0,1),(1,4,0,4,'west',0,1))
for x,z in ROUND: p(x,0,z,stone(x,0,z) if (x,z) in RING else FL)
for y in range(1,TOP_+1):
    for x,z in RING: p(x,y,z,(LOG if z>4 else BP) if x in(2,6) and z in(2,6) else WALL)
# the way in
door(b,4,7); p(4,3,7,log(LOG,'x')); p(4,0,8,st(C,'north')); p(3,0,8,st(C,'east')); p(5,0,8,st(C,'west'))
# a small window to each other side
for x,z,ox,oz,f,a,c in SIDES[1:]: pane(b,x,z,2); p(ox,1,oz,sl(BM,'top'))
# ---------- the floor that repeats: a ring of beams, and a window over the door
for x,z in RING: p(x,4,z,log(LOG,'x' if z in(1,7) else 'z') if not(x in(2,6) and z in(2,6)) else LOG if z>4 else BP)
for x,z,ox,oz,f,a,c in SIDES:
    pane(b,x,z,6,7)
    for s in(-1,1):
        for y in(6,7): p(ox+a*s,y,oz+c*s,td(SH,f))
p(4,5,8,FL_AZ)
p(5,TOP_,8,HUNG)
H=Hat(b,4,4,TOP_+1,[(4,5,0),(3,5,0),(3,4,0),(2,3,0),(2,3,0),(2,2,0),(1,1,0),(1,1,0)])
# the tip bends over, with a lamp hanging from its end
tip=H.top(4,4)
for x,y in((4,1),(4,2),(5,2),(5,3),(6,3)): p(x,tip+y,4,RFP)
p(4,tip+3,4,st(RF,'east')); p(6,tip+2,4,HUNG)
# a stove pipe through the hat
for y in range(TOP_+3,TOP_+7): p(2,y,3,C)
p(2,TOP_+7,3,C+'_wall')
p(7,0,7,'barrel[facing=up]'); p(1,0,7,AZ)
b.floors=[0,4]; spans(b)['y'].append((4,7)); b.old={}
finish(b,[H],'bothy'); save(b,'bothy')
