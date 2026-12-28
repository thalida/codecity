"""Inn: a gable at each end, and between them open galleries one over the other under a long roof."""
from small import *
b=B(); p=b.p; stone=rubble('inn',.4); W=23; FR=10; T=16
GAL=(6,W-7)  # the galleries, between the two gabled parts
b.box(1,0,1,W-2,0,FR,stone)
for y in range(1,T+1):
    for x in range(2,W-2): p(x,y,2,WALL); p(x,y,7,WALL)
    for z in range(2,8): p(2,y,z,WALL); p(W-3,y,z,WALL)
    for x0 in(1,W-6):
        for z in range(7,FR): p(x0+1,y,z,WALL); p(x0+3,y,z,WALL)
        for x in(x0+1,x0+2,x0+3): p(x,y,FR-1,WALL)
        for x in(x0,x0+4): p(x,y,FR,LOG)
    for z in(1,4,7): p(1,y,z,LOG); p(W-2,y,z,LOG)
for y in range(4,T+1,4):
    bx(b,y,FR,1,W-2); bx(b,y,1,1,W-2); bz(b,y,1,2,FR-1); bz(b,y,W-2,2,FR-1); b.box(2,y,2,W-3,y,FR-1,FL)
# ---------- the two gabled parts, floor by floor
def part(x0,y,kind):
    m=x0+2
    if kind=='win': pane(b,m,FR-1,y+1,y+2); shutters(b,(m-1,m+1),FR,(y+1,y+2)); p(m,y,FR,AZ)
    if kind=='bend': bend(b,'south',FR,y+2,x0+1,x0+3); pane(b,m,FR-1,y+1)
def gallery(y,rail):
    x0,x1=GAL
    for x in range(x0,x1+1):
        for z in(8,9):
            for q in range(y,y+3): p(x,q,z,None)
        if rail: p(x,y,FR,'spruce_fence')
    for x in(9,10,13): 
        post(b,x,y,FR)
for y in range(1,T,4):
    for i,x0 in enumerate((1,W-6)): part(x0,y,'win' if (y//4+i)%2==0 else 'bend')
    gallery(y,y>1)
    z=8 if y==1 else 7  # the way in is less deep, or you can't see the door from the side
    if y==1: b.box(5,1,8,W-6,3,8,WALL)
    for x in((8,) if y==1 else (7,)): pane(b,x,z,y+1,y+2)
    for x in(11,15): pane(b,x,z,y+1,y+2)
    for x in(5,12,18): pane(b,x,2,y+1,y+2)
    pane(b,2,5,y+1,y+2); pane(b,W-3,5,y+1,y+2)
# every third floor has a strip of roof over its gallery, so a tall one isn't all the same
for x in range(GAL[0],GAL[1]+1): p(x,15,FR+1,st(RF,'north'))
door(b,7,8)
for x in range(6,W-6): p(x,0,FR+1,st(C,'north'))
# ---------- roof
P=[T+v for v in(9.5,9,7,5,3,2,1)]; G=[T+v for v in(7.5,7,4,1.5)]
R=Roofs3(b,[dict(axis='x',c=5,neg=P[:5]+[P[6]],pos=P,a0=0,a1=W-1,sag=tips(0,W-1,1))]+[dict(axis='z',c=x,neg=G,pos=G,a0=5,a1=FR+1,edge=(FR+1,),sag=lambda a:0) for x in(3,W-4)])
ends(b,R,2,W-3,2,FR-1)
for m in(3,W-4):
    for x in range(m-1,m+2):
        for y in range(T+1,R.seen[(x,FR-1)]): p(x,y,FR-1,WALL)
    pane(b,m,FR-1,T+1,T+2); p(m,T+5,FR+1,HUNG); spike(b,m,FR+1,R.top(m,FR+1))
b.box(7,T+4,3,8,T+12,4,shaft); fire=smoke(b,7,8,3,4,T+12)
b.floors=[0,4,8,12]; spans(b)['y']+=[(4,7),(8,11),(12,15)]; spans(b)['x']+=[(10,12),(13,16)]; b.old={**fire}
finish(b,[R],'inn'); save(b,'inn')
