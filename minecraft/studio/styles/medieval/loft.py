"""Loft shop: a counter under a small roof below, and to one side above it a little gable with a lamp to the loft."""
from small import *
b=B(); p=b.p; stone=rubble('loft',.35); W=16; T=8
b.box(1,0,1,W-2,0,7,stone); b.box(3,0,3,W-4,0,5,FL)
for y in range(1,T):
    for x in range(2,W-2): p(x,y,6,WALL); p(x,y,2,WALL)
    for z in range(2,7): p(2,y,z,WALL); p(W-3,y,z,WALL)
    for x in(1,W-2):
        for z in(1,4,7): p(x,y,z,LOG)
for y in(4,T):
    bx(b,y,7,1,W-2); bx(b,y,1,1,W-2); bz(b,y,1,2,6); bz(b,y,W-2,2,6); b.box(2,y,2,W-3,y,6,FL)
# ---------- ground: the door on the left, the counter beside it
for x in(1,3,6,9,W-2): post(b,x,1,7)
door(b,2,6); p(2,3,6,WALL); p(2,3,7,log(LOG,'x'))
for x in(1,2,3): p(x,0,8,st(C,'north'))
for x in(4,5): pane(b,x,6,2,3); p(x,1,7,sl(ED,'top')); p(x,3,8,st(ED,'north')); p(x,3,7,sl(ED,'top'))
p(3,3,8,HUNG); p(3,4,8,log(LOG,'z'))  # from the end of a beam
# the bays that make it wider: an arch with a barred window, then a wider one over flowers
pane(b,8,6,2); shutters(b,(7,),7,(2,3))
pane(b,11,6,2,3); shutters(b,(10,12),7,(2,3)); p(11,1,7,AZ)
for y in(2,6):
    for x in(5,11): pane(b,x,2,y,y+1)
    pane(b,W-3,5,y,y+1); pane(b,2,5,y,y+1)
# ---------- the floor that repeats
for x in(1,6,9,W-2): post(b,x,5,7)
for x in(3,4): pane(b,x,6,6,7)
shutters(b,(2,5),7,(6,7)); p(3,5,7,FL_AZ); p(4,5,7,AZ)
bend(b,'south',7,7,7,8); pane(b,11,6,6,7); shutters(b,(10,12),7,(6,7)); p(11,5,7,FL_AZ)
# ---------- roof, with the loft's gable standing on the front wall
P=[T+v for v in(7.5,7,5,3,1.5)]; G=[T+v for v in(6.5,6,3)]
R=Roofs3(b,[dict(axis='x',c=4,neg=P,pos=P,a0=0,a1=W-1,sag=tips(0,W-1,1)),dict(axis='z',c=3,neg=G,pos=G,a0=4,a1=8,edge=(8,),sag=lambda a:0)])
ends(b,R,2,W-3,2,6)
for x in range(1,6):
    for y in range(T+1,R.seen[(x,6)]): p(x,y,6,WALL)
pane(b,3,6,T+2,T+3); shutters(b,(2,4),7,(T+2,T+3)); p(3,T+1,7,FL_AZ)
p(3,R.seen[(3,8)]-1,8,HUNG)
for x in(0,W-1): spike(b,x,4,R.top(x,4))
b.floors=[0,4]; spans(b)['y'].append((4,7)); spans(b)['x']+=[(6,8),(9,12)]; b.old={}
finish(b,[R],'loft'); save(b,'loft')
