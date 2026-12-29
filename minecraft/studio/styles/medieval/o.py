"""Hut for one-floor files: low timber walls under one big curved roof, an eyebrow window over the front, a broad stone chimney on the end."""
from roofs3 import *
from grow import *
b=B(); p=b.p; C='cobblestone'
def bx(y,z,x0,x1):
    for x in range(x0,x1+1): p(x,y,z,log(LOG,'x'))
def bz(y,x,z0,z1):
    for z in range(z0,z1+1): p(x,y,z,log(LOG,'z'))
# ---------- stone foot with a step round it, posts in front, panels one block behind
b.box(3,0,3,15,0,11,STONE); b.box(5,0,5,13,0,9,FL); b.box(4,4,4,14,4,10,FL)
for x in range(3,16): p(x,0,12,st(STB,'north')); p(x,0,2,st(STB,'south'))
for z in range(3,12): p(16,0,z,st(STB,'west'))
for y in(1,2,3):
    for x in range(4,15): p(x,y,10,WALL); p(x,y,4,WALL)
    for z in range(4,11): p(4,y,z,WALL); p(14,y,z,WALL)
    for x in(3,7,15): p(x,y,11,LOG)
    for x in(3,9,15): p(x,y,3,LOG)
    for z in(3,11): p(14,y,z,LOG)  # the end wall is one in from the last post, so the corner is two wide
    for z in(7,): p(15,y,z,LOG)
bx(4,11,3,15); bx(4,3,3,15); bz(4,3,4,10); bz(4,15,4,10)
bend(b,'south',11,3,8,13); bend(b,'north',3,3,4,8); bend(b,'east',15,3,4,6); bend(b,'east',15,3,8,10)
# ---------- the door, in a timber frame like the windows beside it, up wide steps
p(5,1,10,'spruce_door[facing=north,half=lower]'); p(5,2,10,'spruce_door[facing=north,half=upper]'); p(5,3,10,log(LOG,'x')); p(5,3,11,st(BM,'north','top'))
for x in(4,6): p(x,3,11,st(BM,'west' if x==4 else 'east','top'))
for x in(3,7): p(x,0,12,STONE); p(x,0,13,STONE); p(x,1,12,leaf('flowering_azalea') if x==3 else 'lantern[hanging=false]')
for x in(4,5,6): p(x,0,12,STONE); p(x,0,13,st(STB,'north'))
p(7,3,12,'lantern[hanging=true]'); p(7,4,12,log(LOG,'z'))
# ---------- windows
for x in(10,11): p(x,2,10,PANE); p(x,3,10,PANE); p(x,1,11,leaf('azalea' if x==11 else 'flowering_azalea'))
for x in(9,12): p(x,2,11,td(SH,'south')); p(x,3,11,td(SH,'south')); p(x,1,11,None)
for x in(6,11,12): p(x,2,4,PANE); p(x,3,4,PANE)
for x in(5,7,10,13): p(x,2,3,td(SH,'north')); p(x,3,3,td(SH,'north'))
p(14,2,5,PANE); p(14,3,5,PANE)
for z in(4,6): p(15,2,z,td(SH,'east')); p(15,3,z,td(SH,'east'))
# ---------- roof
W=Roofs3(b,[dict(axis='x',c=7,neg=[13.5,13,11,9,7,6,5],pos=[13.5,13,11,9,7,6,5],a0=2,a1=16,edge=(2,16),sag=tips(2,16,1.5))])
for x,e in((4,2),(14,16)):
    for z in range(3,12):
        for y in range(5,W.seen[(x,z)]): p(x,y,z,WALL)
for x,e in((3,2),(15,16)):
    for z in range(1,14):
        for y in list(W.col[(x,z)][1]):
            if y<W.seen[(x,z)] and y>4: p(x,y,z,None)
    for z in(5,9):
        for y in range(5,min(W.seen[(x,z)],W.seen[(e,z)])): p(x,y,z,LOG)
    for z in(6,7,8): p(x,9,z,log(LOG,'z'))
for z in(6,7,8): p(3,10,z,WALL)  # no dark nook beside the chimney
for y in(6,7): p(14,y,7,PANE)
for y in(6,7):
    for z in(6,8): p(15,y,z,td(SH,'east'))
p(15,5,7,st(BM,'west','top'))
dormer(b,W.top,10,7,11,10); rear(b,W.top,7,7,4)
spike(b,16,7,W.top(16,7))
# ---------- chimney: broad at the foot, narrowing to the top
b.box(0,0,5,2,1,8,shaft); b.box(1,2,6,2,15,7,shaft)
for z in(5,8): p(1,2,z,st(C,'south' if z==5 else 'north')); p(2,2,z,st(C,'south' if z==5 else 'north'))
for z in(6,7): p(0,2,z,st(C,'east'))
fire=smoke(b,1,2,6,7,15)
# ---------- life
for q in((17,0,5),(17,0,6),(17,0,7),(17,1,6)): p(*q,'spruce_log[axis=x]')
p(9,0,13,'barrel[facing=up]'); p(14,0,2,'barrel[facing=up]')
for q in((12,0,13),(13,0,13),(1,0,10),(2,0,10),(17,0,10),(5,0,1)): p(*q,leaf('azalea' if q[0]%2 else 'flowering_azalea'))
W.wet={(x,W.col[(x,z)][0],z) for (x,z) in W.col if x==3 and 5<=z<=9 or z in(12,2) and 4<=x<=7}
webs(b,[(4,3,2)])
b.old={**fire,(12,2,11):None,(10,2,3):None}
for q in((4,1,12),(1,4,5)): b.old[q]='moss_carpet' if q[1]==1 else None
for q in((2,0,9),(2,1,9),(1,0,9),(11,0,13),(16,1,10),(3,0,1),(4,0,1)): b.old[q]='azalea_leaves[persistent=true]'
b.old={k:v for k,v in b.old.items() if not(v is None and k==(1,4,5))}
# ---------- wider: more timber bays under the same roof
def front(x0,w,kind,rear,y=1):
    m=x0+w//2; x1=x0+w-1
    for z,o,k,f in((10,11,kind,'south'),(4,3,rear,'north')):
        for x in range(x0,x0+w):
            for q in(y,y+1,y+2): p(x,q,z,WALL); p(x,q,o,LOG if x==x0 else None)
        if k=='plain': bend(b,f,o,y+2,x0+1,x1)
        for u in lights(x0,w,k)[0]:
            for q in(y+1,y+2): p(u,q,z,PANE)
            if k=='wide' and z==10: p(u,y,o,leaf('azalea' if u==m else 'flowering_azalea'))
        for u in lights(x0,w,k)[1]:
            for q in(y+1,y+2): p(u,q,o,td(SH,f))
def section(x0,w,kind,back,roof=False,goods=()):
    x1=x0+w-1; m=x0+w//2; splice(b,[W],'x',x0,[13]*w); spans(b)['x'].append((x0,x1))
    wipe(b,x0,x1,0,3,-1,16); wipe(b,x0,x1,5,30,-1,16,lambda v:'lantern' in v)
    for x in range(x0,x1+1):  # the slice it copies runs through the edge of the roof window
        for z in(10,11,12):
            for y in(6,7,8): 
                if b.d.get((x,y,z),'').startswith(ED+'_trapdoor'): p(x,y,z,None)
    b.box(x0,0,3,x1,0,11,STONE); b.box(x0,0,5,x1,0,9,FL)
    for x in range(x0,x1+1): p(x,0,12,st(STB,'north')); p(x,0,2,st(STB,'south'))
    front(x0,w,kind,back); p(m,3,7,'lantern[hanging=true]'); p(m,8,7,'lantern[hanging=true]') if (m,9,7) in b.d else None
    for q,v in goods: p(m+q[0],q[1],q[2],v)
    if roof: inside(b,x0,x1,lambda:(dormer(b,W.top,m,7,11,10),rear(b,W.top,m,7,4)))
    return x0+w
at=14
at=section(at,4,'win','win',goods=[((0,0,13),leaf('azalea'))])
at=section(at,8,'wide','wide',True)
at=section(at,5,'win','plain',goods=[((-1,0,13),'spruce_log[axis=x]'),((0,0,13),'spruce_log[axis=x]'),((0,1,13),'spruce_log[axis=x]')])
# ---------- taller: up to two timber floors between the stone foot and the roof
END=at+1  # the last post
def storey(kinds,mid):
    splice(b,[W],'y',4,[1,2,3,4]); spans(b)['y'].append((4,7))
    for z in(11,3): wipe(b,-1,END+4,4,7,z+(1 if z>5 else -9),z+(9 if z>5 else -1))
    wipe(b,END+1,END+9,4,7,-1,16); wipe(b,4,END-1,5,7,5,9)
    bx(4,11,3,END); bx(4,3,3,END); bz(4,3,4,10); bz(4,END,4,10); b.box(4,4,4,END-1,4,10,FL)
    p(7,4,12,log(LOG,'z'))  # whichever floor is lowest holds the lamp by the door
    for y in(5,6,7):
        for z in range(4,11): p(4,y,z,WALL); p(END-1,y,z,WALL)
        for x in(3,END):
            for z in(3,7,11): p(x,y,z,LOG)
    front(3,6,mid[0],mid[1],5); x=9
    front(9,5,mid[2],mid[3],5); x=14
    for w,(k,r) in zip((4,8,5),kinds): front(x,w,k,r,5); x+=w
    for y in(5,6,7):
        for z in(3,11): p(END,y,z,LOG); p(END-1,y,z,LOG)
        for z in(4,10): p(END-1,y,z,WALL); p(4,y,z,WALL)
    for z0,z1 in((4,6),(8,10)): bend(b,'east',END,7,z0,z1)
    for y in(6,7):
        for x in(END-1,):
            p(x,y,5,PANE)
    for z in(4,6): 
        for y in(6,7): p(END,y,z,td(SH,'east'))
    for x in(6,11,16,22,28): p(x,7,7,'lantern[hanging=true]')
    wipe(b,-1,0,4,7,4,9); wipe(b,1,2,4,7,4,5); wipe(b,1,2,4,7,8,9); b.box(1,4,6,2,7,7,shaft)
    b.floors.append(4)
for x in(16,22,28): p(x,11,7,'lantern[hanging=true]')
b.floors=[0]
storey([('win','plain'),('plain','win'),('plain','win')],('plain','win','win','plain'))
storey([('plain','win'),('wide','win'),('win','plain')],('win','plain','plain','win'))
finish(b,[W],'o'); save(b,'o')
