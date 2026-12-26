"""Market hall: a stone front with the door under a big jettied gable, open market arches beside it, and a low stone kitchen wing at the far end."""
from roofs3 import *
from grow import *
import random
b=B(); p=b.p; C='cobblestone'
def rough(x,y,z):
    r=random.Random(f'k{x//2}{y}{z//2}').random(); return STONE if r<.55 else 'stone' if r<.75 else C
def bx(y,z,x0,x1):
    for x in range(x0,x1+1): p(x,y,z,log(LOG,'x'))
def bz(y,x,z0,z1):
    for z in range(z0,z1+1): p(x,y,z,log(LOG,'z'))
# ---------- ground: rooms at the back, arcade in front
b.box(0,0,1,16,0,13,lambda x,y,z:STONE if z==13 or x in(0,16) or z==1 else C if random.Random(f'{x}{z}').random()<.6 else 'andesite')
b.box(0,1,1,16,4,9,rough); b.box(1,1,2,15,4,8,None); b.box(1,0,2,15,0,8,FL)
b.box(0,1,9,8,4,13,rough); b.box(1,1,9,7,4,12,None); b.box(1,0,9,7,0,12,FL)
for y in(1,2,3,4): p(0,y,13,STONE)
for x0,x1 in((8,12),(12,16)):
    for x in(x0,x1):
        for y in(1,2,3,4): p(x,y,13,STONE)
    p(x0+1,4,13,st(STB,'west','top')); p(x1-1,4,13,st(STB,'east','top'))
    for x in range(x0+2,x1-1): p(x,4,13,sl(STB,'top'))
for x in(16,):  # the arcade is open at its end too
    p(x,4,10,st(STB,'north','top')); p(x,4,11,sl(STB,'top')); p(x,4,12,st(STB,'south','top'))
for x in range(0,17): p(x,0,14,st(STB,'north'))
for x in(8,12,16): p(x,0,14,STONE); p(x,1,14,st(STB,'north'))
for x in(3,4,5): p(x,0,15,st(STB,'north')); p(x,0,14,STONE)
for z in range(1,14): p(-1,0,z,st(STB,'east')); p(17,0,z,st(STB,'west'))
for x in range(0,17): p(x,0,0,st(STB,'south'))
# the way in: on the street, under the big gable, two steps up
p(4,1,12,'spruce_door[facing=north,half=lower]'); p(4,2,12,'spruce_door[facing=north,half=upper]'); p(4,1,13,None); p(4,2,13,None); p(4,0,12,STONE); p(4,3,12,STONE)
for x in(3,5):
    for y in(1,2): p(x,y,12,STONE)
for x in(3,5):
    for y in(1,2,3): p(x,y,13,LOG)
bx(3,13,3,5)
for x in(3,5):
    for y in(1,2,3): p(x,y,13,STONE)
p(4,3,13,'chiseled_stone_bricks')
for x in(2,6): p(x,4,14,'lantern[hanging=true]')
for x in(6,7): p(x,2,13,PANE); p(x,1,14,st(STB,'north','top'))
bx(3,13,6,8)
for x in(10,14): p(x,2,9,'iron_bars'); bx(3,9,x-1,x+1)
for x in(4,10,14): p(x,4,11,'lantern[hanging=true]')
for x in(3,13): p(x,2,1,'iron_bars')
for z in(4,10): p(0,2,z,'iron_bars'); p(-1,1,z,st(STB,'east','top'))
# ---------- the timber floor: 17 long, stepping out over the arcade and the yard
for y in(5,9): bx(y,14,-1,17); bx(y,0,-1,17); bz(y,-1,1,13); bz(y,17,1,13)
b.box(0,5,1,16,5,13,FL); b.box(0,9,1,16,9,13,FL)
bx(5,15,-1,9); bx(9,15,-1,9); bx(5,14,10,17)
for y in(5,9):
    for x in range(0,9): p(x,y,14,FL)
    for x in(-1,9): p(x,y,14,log(LOG,'z'))
for y in(6,7,8):
    for x in range(9,17): p(x,y,13,WALL)
    for x in range(0,9): p(x,y,14,WALL)
    for x in range(0,17): p(x,y,1,WALL)
    for z in range(1,14): p(0,y,z,WALL); p(16,y,z,WALL)
    for x in(-1,2,6,9): p(x,y,15,LOG)
    for x in(9,13,17): p(x,y,14,LOG)
    for x in(-1,5,11,17): p(x,y,0,LOG)
    for z in(4,10): p(-1,y,z,LOG); p(17,y,z,LOG)
# what carries it: doubled brackets under the part that stands forward, single ones elsewhere
for x in(0,8): p(x,4,14,log(LOG,'z')); p(x,4,15,st(BM,'north','top')); p(x,3,14,st(BM,'north','top'))
for x in(12,16): p(x,4,14,st(BM,'north','top'))
for x in(-1,17):
    for z in(4,10,13): p(x,4,z,st(BM,'east' if x<0 else 'west','top'))
    p(x,4,1,st(BM,'east' if x<0 else 'west','top'))
for x in(5,11): p(x,4,0,st(BM,'south','top'))
# windows: one wide one in the big gable, one small shuttered one far right, the panels between left calm
for x in(3,4,5): p(x,7,14,PANE); p(x,8,14,PANE)
for x in(3,4,5): p(x,6,15,leaf('azalea' if x==4 else 'flowering_azalea'))
# plain panels get curved corners under the beam
bend(b,'south',15,8,0,1); bend(b,'south',15,8,7,8); bend(b,'south',14,8,10,12)
for f,x,e in(('west',-1,14),('east',17,13)): bend(b,f,x,8,1,3); bend(b,f,x,8,11,e)
p(15,7,13,PANE); p(15,8,13,PANE)
for x in(14,16):
    for y in(7,8): p(x,y,14,td(SH,'south'))
for x in(2,14):
    for y in(7,8): p(x,y,1,PANE); p(x-1,y,0,td(SH,'north')); p(x+1,y,0,td(SH,'north'))
for y in(7,8): p(0,y,7,PANE)
for y in(7,8):
    for z in(6,8): p(-1,y,z,td(SH,'west'))
for x,z in((4,7),(11,7),(11,12)): p(x,8,z,'lantern[hanging=true]')  # the part that is always there has its own lamps
# ---------- roofs: the long one and the front gable that cuts into it
P=[19.5,19,17,15,13,12,11,10.5,10]; G=[18.5,18,16,14,12,10.5,10]
R=Roofs3(b,[dict(axis='x',c=7,neg=P,pos=P,a0=-2,a1=18,sag=tips(-2,18,1.5)),
            dict(axis='z',c=4,neg=G,pos=G,a0=8,a1=16,edge=(16,),sag=rise(16,1.5))])
for x,z in((4,16),(-2,7),(18,7)): spike(b,x,z,R.top(x,z))
def clear(q):
    x,z=q
    for y in list(R.col[q][1]):
        if y<R.seen[q]: p(x,y,z,None)
# the big gable: loft over the wide arch, posts on the same lines all the way up
for x in range(0,9):
    for y in range(10,R.seen[(x,14)]): p(x,y,14,WALL)
for x in range(-1,10): clear((x,15))
U=lambda x:min(R.seen[(x,15)],R.seen[(x,16)])
for x in(2,6):
    for y in range(10,U(x)): p(x,y,15,LOG)
for x in(-1,9):
    for y in range(10,U(x)): p(x,y,15,LOG); p(x,y,14,LOG)
for z in range(9,15):
    for y in range(10,R.seen[(8,z)]): p(8,y,z,WALL)
    for y in range(10,R.seen[(0,z)]): p(0,y,z,WALL)
bx(13,15,2,6)
for x in(3,5):
    for y in(11,12): p(x,y,14,PANE)
for y in(10,11,12): p(4,y,14,LOG)
for y in(14,15): p(4,y,14,PANE)
# end gables
for x,o,e in((0,-1,-2),(16,17,18)):
    for z in range(1,14):
        for y in range(10,R.seen[(x,z)]): p(x,y,z,WALL)
    for z in range(-1,16): clear((o,z)) if (o,z) in R.col else None
    for z in(4,10):
        for y in range(10,min(R.seen[(o,z)],R.seen[(e,z)])): p(o,y,z,LOG)
    bz(14,o,5,9)
    for y in(11,12): p(x,y,6,PANE); p(x,y,7,PANE); p(x,y,8,PANE)
    for z in(6,7,8): p(o,10,z,st(BM,'east' if o<x else 'west','top'))  # one wide window on a sill
    for y in(16,17): p(x,y,7,PANE)
b.box(1,13,5,15,13,9,FL); p(10,14,7,'lantern[hanging=false]'); p(12,14,5,'lantern[hanging=false]')
# ---------- kitchen wing: one low stone room against the end wall
b.box(17,0,5,22,3,9,rough); b.box(17,1,6,21,4,8,None); b.box(17,0,6,21,0,8,FL)
for x,z in((22,5),(22,9)):
    for y in range(4): p(x,y,z,STONE)
for y in(1,2): p(16,y,7,None)
for z in range(5,10): p(23,0,z,st(STB,'west'))
for x in range(18,23): p(x,0,10,st(STB,'north')); p(x,0,4,st(STB,'south'))
for y in(7,8): p(16,y,7,WALL)
for z in(4,10): p(17,4,z,None)
W=Roofs3(b,[dict(axis='x',c=7,neg=[8,7,5.5,4.5],pos=[8,7,5.5,4.5],a0=17,a1=23,edge=(23,),sag=lambda a:0)])
for z in(5,9): p(16,5,z,log(LOG,'z'))  # the floor's edge shows beside the roof here
for x in range(17,23):
    for z in(5,9):
        for y in range(3,W.seen[(x,z)]): p(x,y,z,LOG if y==3 else rough(x,y,z)) if y<4 else p(x,y,z,WALL)
for z in range(5,10):
    for y in range(4,W.seen[(22,z)]): p(22,y,z,WALL)
bz(4,22,6,8); p(22,5,7,PANE); p(22,2,7,PANE)
p(20,2,5,'iron_bars'); p(20,2,9,PANE); p(20,1,10,st(STB,'north','top'))
for x in(19,21): p(x,2,10,td(SH,'south'))
# ---------- chimney on the yard side
b.box(11,0,-1,12,6,0,C) if 0 else None
b.box(6,0,-1,9,3,0,shaft); b.box(7,4,-1,8,21,0,shaft)
for z in(-1,0): p(6,4,z,st(C,'east')); p(9,4,z,st(C,'west'))
for x in range(6,10): p(x,0,-2,st(C,'south'))
fire=smoke(b,7,8,-1,0,21)
# ---------- market things under the arches, wood for the kitchen
for q,v in {(9,1,12):'barrel[facing=up]',(10,1,12):'composter',(11,1,12):'barrel[facing=up]',(9,1,10):'barrel[facing=south]',(10,1,10):'barrel[facing=south]',(9,2,10):'barrel[facing=south]',(14,1,10):'hay_block[axis=x]',(15,1,10):'hay_block[axis=x]',(15,1,11):'hay_block[axis=x]',(15,2,10):'hay_block[axis=x]'}.items(): p(*q,v)
for q in((18,0,3),(19,0,3),(18,1,3)): p(*q,'spruce_log[axis=z]')
for q in((1,0,15),(2,0,15),(7,0,15),(14,0,15),(-2,0,5),(22,0,11),(24,0,4),(4,0,-1)): p(*q,leaf('azalea' if q[0]%2 else 'flowering_azalea'))
R.wet={(x,R.top(x,z),z) for (x,z) in R.col if any(R.own.get((x+i,z+j),R.own[(x,z)])[1]!=R.own[(x,z)][1] for i in(-1,0,1) for j in(-1,0,1)) or (z<=1 and x in(5,6,9,10)) or (z==2 and x in(6,9))}
webs(b,[(1,4,10),(15,4,12)])
b.old={**fire,(-1,7,8):None,(-1,8,8):None,(16,7,14):None,(16,8,14):None,(21,2,10):None,(13,7,0):None,(13,8,0):None}
for q in((12,1,11),(13,1,12),(13,1,11)): b.old[q]='moss_carpet'
for q in((1,1,15),(1,1,14),(2,1,14),(15,0,15),(-2,0,6),(-2,0,7),(-1,1,6),(5,0,-1),(5,1,0),(24,0,5),(23,1,6),(23,1,7),(23,2,7)): b.old[q]='azalea_leaves[persistent=true]'
# ---------- wider: stretches of wall, each its own version, that go in before the last arch
def upper(x0,w,kind,back,y=6):
    x1=x0+w-1
    for x in range(x0,x0+w):
        for q in range(y,y+3):
            for z in(0,14,15): p(x,q,z,None)
            p(x,q,13,WALL); p(x,q,1,WALL)
    for q in range(y,y+3): p(x0,q,14,LOG); p(x0,q,0,LOG)
    for z,o,k,f in((13,14,kind,'south'),(1,0,back,'north')):
        m=x0+w//2
        if w>7 and o==0 and k!='close':  # nothing stands in front of it here, so a post halves it
            for q in range(y,y+3): p(m,q,o,LOG)
            for a,c in((x0+1,m-1),(m+1,x1)):
                if k=='win':
                    for u in((a+c)//2,(a+c)//2+1):
                        for q in(y+1,y+2): p(u,q,z,PANE)
                    for u in(a,c):
                        for q in(y+1,y+2): p(u,q,o,td(SH,f))
                else: bend(b,f,o,y+2,a,c)
            continue
        if k=='close':  # posts every other block, the oldest way to frame a wall
            for u in range(x0,x1+1,2):
                for q in range(y,y+3): p(u,q,o,LOG)
            for q in(y+1,y+2): p(x0+1,q,z,PANE)
        if k in('plain','diamond'): bend(b,f,o,y+2,x0+1,x1)
        if k=='diamond':  # the same corners below as above
            for u,g in((x0+1,'west'),(x1,'east')): p(u,y,o,st(BM,g))
        if k=='win':
            for q in(y+1,y+2):
                p(m,q,z,PANE); p(m-1,q,o,td(SH,f)); p(m+1,q,o,td(SH,f))
        if k=='wide':
            for u in(m-1,m,m+1):
                for q in(y+1,y+2): p(u,q,z,PANE)
                if z>1: p(u,y,o,leaf('azalea' if u==m else 'flowering_azalea'))
            for u in(m-2,m+2):
                for q in(y+1,y+2): p(u,q,o,td(SH,f))
GABLES=[]
def bayfloor(m,y,kind):
    """One floor of the small gabled bay: it stands a block in front of the wall, on posts of its own."""
    for x in range(m-3,m+4):
        for q in range(y,y+3): p(x,q,14,WALL if abs(x-m)<3 else LOG); p(x,q,15,LOG if x in(m-3,m+3) else None); p(x,q,13,None)
    if kind=='wide':
        for u in(m-1,m,m+1):
            for q in(y+1,y+2): p(u,q,14,PANE)
            p(u,y,15,leaf('azalea' if u==m else 'flowering_azalea'))
        for u in(m-2,m+2):
            for q in(y+1,y+2): p(u,q,15,td(SH,'south'))
    if kind in('two','close'):
        for u in((m,) if kind=='two' else (m-1,m+1)):
            for q in range(y,y+3): p(u,q,15,LOG)
        for u in((m-2,m+2) if kind=='two' else (m,)):
            for q in(y+1,y+2): p(u,q,14,PANE)
        for u,f in(((m-1,'east'),(m+1,'west')) if kind=='two' else ()): p(u,y+2,15,st(BM,f,'top'))
def gablebay(m):
    """The bay's own roof runs into the main one, as steep and as curved, and lower than the big gable."""
    P=[16.5,16,14,12,10.5]; T=B(); G=Roofs3(T,[dict(axis='z',c=m,neg=P,pos=P,a0=8,a1=16,edge=(16,),sag=rise(16,1))])
    for q in [q for q in G.col if (R.top(*q) or -9)>=G.col[q][0]]: del G.col[q]
    for (x,z),(t,c,e,d) in G.col.items():
        for y in list(R.col.get((x,z),(0,{}))[1]): p(x,y,z,None)
        for y,v in c.items(): p(x,y,z,v)
        for y in range(10,min(c)):
            v=T.d.get((x,y,z)); p(x,y,z,v) if v else None
    for y in(5,9):
        for x in range(m-3,m+4): p(x,y,15,log(LOG,'x')); p(x,y,14,FL if abs(x-m)<3 else log(LOG,'z'))
    for x in(m-3,m+3): p(x,4,14,log(LOG,'z')); p(x,4,15,st(BM,'north','top'))
    bayfloor(m,6,'wide')
    U=lambda x:min(G.seen[(x,15)],G.seen[(x,16)])
    for x in range(m-3,m+4):
        for y in list(G.col[(x,15)][1]):
            if y<G.seen[(x,15)]: p(x,y,15,None)
        for y in range(10,G.seen[(x,14)]): p(x,y,14,WALL)
        if x in(m-2,m+2):
            for y in range(10,U(x)): p(x,y,15,LOG)
    for y in(11,12): p(m,y,14,PANE); p(m-1,y,15,td(SH,'south')); p(m+1,y,15,td(SH,'south'))
    spike(b,m,16,G.top(m,16)); GABLES.append(G)
def section(x0,w,kind,back,goods,roof=False):
    x1=x0+w-1; splice(b,[R,W]+GABLES,'x',x0,[12]*w); spans(b)['x'].append((x0,x1))
    wipe(b,x0,x1,1,4,9,15); b.box(x0,1,9,x1,4,9,rough)
    for y in(1,2,3,4): p(x1,y,13,STONE)
    p(x0,4,13,st(STB,'west','top')); p(x1-1,4,13,st(STB,'east','top'))
    for x in range(x0,x1+1): p(x,0,14,st(STB,'north')); p(x,0,13,STONE)
    for x in range(x0+1,x1-1): p(x,4,13,sl(STB,'top'))
    p(x1,0,14,STONE); p(x1,1,14,st(STB,'north')); p(x1,4,14,st(BM,'north','top'))
    for q,v in goods.items(): p(x0+q[0],q[1],q[2],v)
    upper(x0,w,kind,back)
    m=x0+w//2
    for q in((m,4,11),(m,4,5),(m,8,6),(m,12,7)): p(*q,'lantern[hanging=true]')
    if roof: inside(b,x0,x1,lambda:(gablebay(m),rear(b,R.top,m,7,5)))
    return x0+w
at=13
at=section(at,4,'win','plain',{(0,1,10):'barrel[facing=south]',(1,1,10):'barrel[facing=up]',(0,2,10):'barrel[facing=south]'})
at=section(at,9,'plain','plain',{(1,1,10):'composter',(2,1,10):'barrel[facing=up]',(4,1,10):'spruce_log[axis=x]',(3,1,10):'spruce_log[axis=x]',(3,2,10):'spruce_log[axis=x]'},True)
# the back's posts stand under the ones above them, each with its own even panel
for x0,k in((9,'plain'),(at,'win')):
    for x in range(x0,x0+4):
        for y in(6,7,8): p(x,y,0,LOG if x==x0 else None); p(x,y,1,WALL)
    p(x0,4,0,st(BM,'south','top'))
    if k=='plain': bend(b,'north',0,8,x0+1,x0+3)
    else:
        for y in(7,8): p(x0+2,y,1,PANE); p(x0+1,y,0,td(SH,'north')); p(x0+3,y,0,td(SH,'north'))
p(11,4,0,None)
# ---------- taller: two more timber floors that differ from the one below and from each other
END=at+3  # the last pier, where the kitchen starts
def gallery():
    """An open walk along the outside of this floor: a deck on brackets, a railing, posts, and a strip of roof of its own over it."""
    x0,x1=10,END+2; line=[(x,15,'north') for x in range(x0,x1)]+[(x,-1,'south') for x in range(11,x1)]+[(x1,z,'west') for z in range(0,15)]
    for x,z,f in line:
        if (x,12,z) in b.d or (x,10,z) in b.d: continue  # the small gable stands here
        p(x,9,z,st(BM,f,'top')); p(x,10,z,'dark_oak_fence'); p(x,12,z,st(RF,f))
        u=x if z in(15,-1) else z
        if u%4==(1 if z in(15,-1) else 0): p(x,11,z,'dark_oak_fence')
        elif u%8==(3 if z in(15,-1) else 2): p(x,11,z,'lantern[hanging=true]')
    for z,c in((15,'outer_right'),(-1,'outer_left')): p(x1,9,z,sl(BM,'top')); p(x1,10,z,'dark_oak_fence'); p(x1,11,z,'dark_oak_fence'); p(x1,12,z,sl(RF))
def storey(kinds,front,walk=False):
    splice(b,[R,W]+GABLES,'y',9,[5,6,7,8]); spans(b)['y'].append((9,12))
    wipe(b,END,END+9,9,12,0,14)
    for z in range(1,14): p(END,9,z,FL); [p(END,q,z,WALL) for q in(10,11,12)]
    bz(9,END+1,1,13); p(END+1,9,14,log(LOG,'x')); p(END+1,9,0,log(LOG,'x')); p(END,9,14,log(LOG,'x')); p(END,9,0,log(LOG,'x'))
    for q in(10,11,12):
        for z in(0,4,10,14): p(END+1,q,z,LOG)
        p(END,q,14,None); p(END,q,0,None)
    for f,z0 in((1,1),(1,11)): bend(b,'east',END+1,12,z0,z0+2)
    for q in(11,12):
        p(END,q,7,PANE); p(END+1,q,6,td(SH,'east')); p(END+1,q,8,td(SH,'east'))
    x=13
    for w,(k,bk) in zip((4,9),kinds):
        upper(x,w,k,bk,10)
        if w==9: bayfloor(x+4,10,'close' if kinds[0][0]=='close' else 'wide' if walk else 'two')
        x+=w
    upper(9,4,*kinds[3],10); upper(x,4,*kinds[4],10)
    for q in(10,11,12): p(9,q,15,LOG)
    if kinds[0][0]=='close':  # the ends of the closely framed floor match its front
        for e,i in((END+1,END),(-1,0)):
            for z in(1,2,3,11,12,13):
                for q in(10,11,12): p(e,q,z,LOG if z in(2,12) else None); p(i,q,z,WALL)
    if front:
        for q in(10,11,12):
            for x in(3,4,5): p(x,q,14,WALL); p(x,q,15,None)
            p(4,q,15,LOG)
        p(3,12,15,st(BM,'east','top')); p(5,12,15,st(BM,'west','top'))
        for x in(0,1,7,8): p(x,12,15,None)
        for x in(1,7):
            for q in(11,12): p(x,q,14,PANE)
        for x in(0,8):
            for q in(11,12): p(x,q,15,td(SH,'south'))
    if not walk:  # the back of the big gable's room is not the same on every floor
        for x in range(0,5):
            for q in(10,11,12): p(x,q,1,WALL); p(x,q,0,None)
        if kinds[0][0]=='close':
            for x in(1,3):
                for q in(10,11,12): p(x,q,0,LOG)
            for q in(11,12): p(2,q,1,PANE)
        else:
            for q in(10,11,12): p(2,q,0,LOG)
            for x in(1,3): p(x,12,0,st(BM,'east' if x==1 else 'west','top'))
    if walk: gallery()
    for x,z in((4,7),(10,7),(10,12),(END-2,7),(END-2,12)): p(x,12,z,'lantern[hanging=true]')
b.floors=[0,5,9]
spans(b)
D=('diamond','diamond'); L=('close','close')
for kinds,front,walk in (([L]*5,False,False),
        ([('plain','win'),('win','plain'),('plain','win'),('win','plain'),('plain','plain')],True,False),
        ([('win','win'),('win','plain'),('win','plain'),('plain','win'),('win','win')],False,True),
        ([('win','diamond'),D,('win','diamond'),('diamond','win'),('win','diamond')],True,False)):
    storey(kinds,front,walk); b.floors.append(9)
AT=next(y for y in range(60,0,-1) if (END-1,y,7) in b.d and b.d[(END-1,y,7)]==FL)
p(END-1,AT+1,7,'lantern[hanging=false]') if (END-1,AT+1,7) not in b.d else None
rear(b,R.top,2,7,5)
finish(b,[R,W]+GABLES,'k'); save(b,'k')
