"""Slim house: a timber front one step out over a stone shop floor, a steep gable, and a chimney up one side."""
from small import *
b=B(); p=b.p; stone=rubble('gable',.55); D=12; T=20; FR=D-2
b.box(1,0,1,7,3,FR-1,stone)
for y in range(4,T+1):
    for x in range(2,7): p(x,y,FR-1,WALL); p(x,y,2,WALL)
    for z in range(2,FR): p(2,y,z,WALL); p(6,y,z,WALL)
    for z in(1,4,7,FR): p(1,y,z,LOG); p(7,y,z,LOG)
    for x in(2,6): p(x,y,FR-2,LOG)  # or an old corner loses both its walls and you look right through
for y in range(4,T+1,4): bx(b,y,FR,1,7); bx(b,y,1,1,7); bz(b,y,1,2,FR-1); bz(b,y,7,2,FR-1)
# these end at the chimney, where the plain back would take logs for posts and turn them into wall
for y in range(4,T+1,4):
    for x in range(2,8): p(x,y,1,BP)
# ---------- ground: an arched door on the left, a shop window on the right
for x in(2,4):
    for y in(0,1,2,3): p(x,y,FR-1,STONE)
door(b,3,FR-2); p(3,1,FR-1,None); p(3,2,FR-1,None); p(3,3,FR-1,'chiseled_stone_bricks')
p(3,3,FR-2,STONE); p(3,0,FR-1,STONE); p(2,1,FR-2,STONE); p(2,2,FR-2,STONE); p(4,1,FR-2,STONE); p(4,2,FR-2,STONE)
for x in(2,3,4): p(x,0,FR,STONE); p(x,0,FR+1,st(STB,'north'))
for x in(5,6): p(x,2,FR-1,'iron_bars'); p(x,3,FR-1,log(LOG,'x')); p(x,1,FR,st(STB,'north','top')); p(x,2,FR-2,'black_wool')
for x in(1,4,7): p(x,3,FR,st(BM,'north','top'))
p(2,3,FR,HUNG); p(7,0,FR,AZ); p(1,0,FR,FL_AZ)
def floor(y,kind):
    if kind=='one':  # one window with shutters and flowers
        pane(b,4,FR-1,y+1,y+2); shutters(b,(3,5),FR,(y+1,y+2)); p(4,y,FR,FL_AZ); bend(b,'south',FR,y+2,2,6)
    if kind=='two':  # two windows and a post between them
        post(b,4,y,FR); pane(b,3,FR-1,y+1,y+2); pane(b,5,FR-1,y+1,y+2); p(3,y,FR,AZ); p(5,y,FR,FL_AZ)
    if kind=='bay':  # a small room standing out on brackets
        for x in(2,6):
            post(b,x,y,FR); p(x,y+1,FR+1,LOG); p(x,y+2,FR+1,LOG)
        for x in(3,4,5): pane(b,x,FR+1,y+1,y+2); p(x,y,FR,WALL); p(x,y+1,FR-1,None); p(x,y+2,FR-1,None)
        p(4,y+1,FR+1,WALL); p(4,y+2,FR+1,WALL)
        for x in range(2,7): p(x,y,FR+1,st(BM,'north','top')); p(x,y+3,FR+1,st(RF,'north'))
    if kind=='plain':
        bend(b,'south',FR,y+2,2,6); pane(b,4,FR-1,y+1)
    pane(b,6,5,y+1,y+2); pane(b,4,2,y+1,y+2)
for y,k in((5,'one'),(9,'two'),(13,'bay'),(17,'plain')): floor(y,k)
# ---------- roof
P=[T+v for v in(9.5,9,6,3,1)]
R=Roofs3(b,[dict(axis='z',c=4,neg=P,pos=P,a0=0,a1=D-1,sag=tips(0,D-1,1))])
for z in(2,FR-1):
    for x in range(2,7):
        for y in range(T+1,R.seen[(x,z)]): p(x,y,z,WALL)
pane(b,4,FR-1,T+2,T+3); shutters(b,(3,5),FR,(T+2,T+3)); pane(b,4,2,T+2,T+3)
bx(b,T+5,FR,3,5); bx(b,T+5,1,3,5); p(4,T+7,FR+1,HUNG)
for z in(0,D-1): spike(b,4,z,R.top(4,z))
# ---------- the chimney, up the left side near the back
for y in range(0,T+8):
    for z in(1,2): p(0,y,z,shaft(0,y,z)); p(1,y,z,shaft(1,y,z))
fire=flue(b,(1,1),(1,2),T+8); p(0,T+8,1,st(C,'east')); p(0,T+8,2,st(C,'east'))
b.floors=[0,4,8,12,16]; spans(b)['y']+=[(8,11),(12,15),(16,19)]; spans(b)['z'].append((4,6)); b.old={**fire}
finish(b,[R],'gable'); save(b,'gable')
