"""Townhouse over a cart passage: a tall gabled part that leans out twice, and a low wing bridging the way through to the yard."""
from roofs3 import *
from grow import *
import random
b=B(); p=b.p; C='cobblestone'
def rough(x,y,z):
    r=random.Random(f'h{x//2}{y}{z//2}').random(); return STONE if r<.62 else 'stone' if r<.8 else C
def bx(y,z,x0,x1):
    for x in range(x0,x1+1): p(x,y,z,log(LOG,'x'))
def bz(y,x,z0,z1):
    for z in range(z0,z1+1): p(x,y,z,log(LOG,'z'))
def door(x,z):
    p(x,1,z,'spruce_door[facing=north,half=lower]'); p(x,2,z,'spruce_door[facing=north,half=upper]')
# ---------- ground: main part 9 x 13, stone
b.box(0,0,0,8,3,12,rough); b.box(1,1,1,7,3,11,None); b.box(1,0,1,7,0,11,FL)
for x in range(0,9): p(x,0,-1,st(STB,'south'))
for x in range(4,9): p(x,0,13,st(STB,'north'))
for z in range(0,13): p(-1,0,z,st(STB,'east'))
# entrance on the left: deep doorway in a heavier stone frame, two steps
for x in(1,3):
    p(x,0,12,STONE); p(x,0,13,STONE)
    for y in(1,2,3): p(x,y,12,LOG)
    p(x,1,11,STONE); p(x,2,11,STONE)
p(2,0,12,STONE); bx(3,12,1,3); p(2,3,11,STONE); door(2,12)
p(2,0,13,STONE); p(2,0,14,st(STB,'north')); p(1,0,14,st(STB,'north')); p(3,0,14,st(STB,'north'))
# workshop window with a counter under it
p(3,3,13,'lantern[hanging=true]')
bx(3,12,4,8)
for x in(1,3):
    for y in(1,2,3): p(x,y,12,STONE)
p(2,3,12,'chiseled_stone_bricks')
for y in(1,2): p(2,y,12,None)
door(2,11); p(2,0,11,STONE)
for x in(5,6,7): p(x,2,12,PANE); p(x,1,13,st(BM,'north','top'))
p(2,2,0,PANE)
# ---------- the passage: open front to back under the wing
b.box(9,0,1,12,0,11,lambda x,y,z:C if random.Random(f'q{x}{z}').random()<.65 else 'gravel' if 0 else 'andesite')
b.box(13,0,1,13,3,11,rough)
for z in(1,11):
    for x in(9,13):
        for y in range(0,4): p(x,y,z,STONE)
    p(10,3,z,st(STB,'west','top')); p(12,3,z,st(STB,'east','top')); p(11,3,z,sl(STB,'top')); p(9,3,z,STONE)
for z in range(1,12): p(14,0,z,st(STB,'west'))
for x in(10,11,12): p(x,0,12,st(C,'north')); p(x,0,0,st(C,'south'))
b.box(9,4,1,13,4,11,FL)
# ---------- timber floors of the main part
b.box(1,4,1,7,4,12,FL); b.box(1,8,1,7,8,13,FL); b.box(1,12,1,7,12,13,FL)
for y in(4,8): bx(y,13,0,8)
for y in(8,12): bx(y,14,0,8)
for y in(4,8,12): bx(y,0,0,8); bz(y,0,1,13); bz(y,8,1,13)
for y in(5,6,7,9,10,11):
    f=y>8; zz=13 if f else 12
    for x in range(1,8): p(x,y,zz,WALL); p(x,y,1,WALL)
    p(4,y,0,LOG)
    for z in range(1,zz+1):
        p(0,y,z,LOG if z in(4,9) else WALL); p(8,y,z,LOG if z in(4,9) else WALL)
    for x in(0,8): p(x,y,0,LOG); p(x,y,zz+1,LOG)
    if not f: p(4,y,zz+1,LOG)
# brackets, one under each post that hangs over
for x in(0,8): p(x,3,13,st(BM,'north','top'))
p(4,3,13,st(BM,'north','top'))
for x in(0,4,8): p(x,7,14,st(BM,'north','top'))
# windows: narrow below, the wide one above it, a small one in the gable, all on one line
p(6,6,12,PANE); p(6,7,12,PANE)
for q in(5,7): p(q,6,13,td(SH,'south')); p(q,7,13,td(SH,'south'))
for x in(5,6,7): p(x,5,13,leaf('azalea' if x==6 else 'flowering_azalea'))
for x in(3,4,5):
    for y in(9,10,11): p(x,y,13,LOG if x==4 else PANE)
for x in(2,6):
    for y in(9,10,11): p(x,y,13,LOG)
for x in(2,6):
    for y in(6,7,10,11): 
        if y>8 or x==2: p(x,y,1,PANE)
    for q in(-1,1): p(x+q,10,0,td(SH,'north')); p(x+q,11,0,td(SH,'north'))
for x in(1,3):
    for y in(6,7): p(x,y,0,td(SH,'north'))
# the street side: windows in two of the bays, curved corners under the beams in the plain ones
for z,y in((11,6),(2,10)):
    for yy in(y,y+1):
        p(0,yy,z,PANE)
        for q in(-1,1): p(-1,yy,z+q,td(SH,'west'))
def curved(x,y,z0,z1):
    p(x,y,z0,st(BM,'north','top')); p(x,y,z1,st(BM,'south','top'))
    for z in(z0,z1): p(x+(1 if x==0 else -1),y,z,WALL)
curved(0,7,1,3); curved(0,11,10,13)
# the same wall on the other side, where it rises clear of the wing's roof
for yy in(10,11):
    p(8,yy,12,PANE)
    for z in(11,13): p(9,yy,z,td(SH,'east'))
p(8,11,1,st(BM,'north','top')); p(7,11,1,WALL)
p(1,7,13,st(BM,'west','top')); p(3,7,13,st(BM,'east','top'))  # the same corners over the front door
bend(b,'north',0,7,5,7)
# the back door to the yard, under a small hood
p(6,1,0,'spruce_door[facing=south,half=lower]'); p(6,2,0,'spruce_door[facing=south,half=upper]'); p(6,0,-1,STONE); p(6,0,-2,st(STB,'south'))
for x in(5,6,7): p(x,3,-1,sl(BM))
for x in(5,7): p(x,2,-1,td(SH,'north','top')) if 0 else None
for z in(6,): p(8,10,z,PANE); p(8,11,z,PANE)
for z in(6,7): p(8,10,z,PANE); p(8,11,z,PANE)
# ---------- the wing: one timber floor, set back, calm
for y in(4,8): bx(y,11,9,14); bx(y,1,9,14); bz(y,14,2,10)
b.box(9,8,2,13,8,10,FL)
for y in(5,6,7):
    for x in range(9,14):
        p(x,y,10,WALL); p(x,y,2,WALL)
    p(14,y,11,LOG); p(14,y,1,LOG)
    for z in range(2,11): p(14,y,z,LOG if z==6 else WALL)
for y in(5,6):
    for z in(8,9): p(14,y,z,PANE)
    for z in(7,10): p(15,y,z,td(SH,'east'))
curved(14,7,2,5); panel(b,9,4,5,11,1,'win','win',PANE,SH)
for x in(10,11,12): p(x,4,12,sl(BM,'top'))
for x in(10,12):
    pass
p(14,3,11,st(BM,'west','top')); p(14,3,1,st(BM,'west','top')); p(14,3,6,st(BM,'west','top'))
# way between the wing and the main part, upstairs
for y in(5,6): p(8,y,5,None)
# ---------- roofs
M=[20.5,20,18,16,14,13.5,13]; Wg=[16.5,16,14,12,10,9,8]
W=Roofs3(b,[dict(axis='x',c=6,neg=Wg,pos=Wg,a0=9,a1=15,edge=(15,),sag=rise(15,.5))])
R=Roofs3(b,[dict(axis='z',c=4,neg=M,pos=M,a0=-1,a1=15,sag=sway(-1,15,1.5))])
join(b,W,R)
for z in(15,-1): spike(b,4,z,R.top(4,z))
# main walls again where the wing's roof runs into them, then the gables
for x in range(1,8):
    for y in range(13,R.seen[(x,13)]): p(x,y,13,WALL)
    for y in range(13,R.seen[(x,1)]): p(x,y,1,WALL)
for x in range(-2,11):
    for y in list(R.col[(x,14)][1]):
        if y<R.seen[(x,14)]: p(x,y,14,None)
    for y in list(R.col[(x,0)][1]):
        if y<R.seen[(x,0)]: p(x,y,0,None)
for z,o in((14,15),(0,-1)):
    for x in(2,6):
        for y in range(13,R.under(x,z,x,o)): p(x,y,z,LOG)
    for x in range(2,7): p(x,17,z,log(LOG,'x')) if R.under(x,z,x,o)>17 else None
for y in(14,15): p(4,y,13,PANE); p(4,y,1,PANE)
for x in(3,5):
    for y in(14,15): p(x,y,14,td(SH,'south')); p(x,y,0,td(SH,'north'))
p(4,18,15,'lantern[hanging=true]'); p(4,18,-1,'lantern[hanging=true]')
for z in range(2,11):
    for y in range(9,W.seen[(14,z)]): p(14,y,z,LOG if z==6 and y>9 else WALL)
for y in(9,10):
    p(14,y,6,PANE)
    for z in(5,7): p(15,y,z,td(SH,'east'))
# where the wing's roof rises to meet it the main roof's edge is roof, not trim: the trim belongs to edges in the open
for x,z in R.col:
    if x in(9,10) and (W.top(x,z) or -99)>=min(R.col[(x,z)][1])-1:
        for y in list(R.col[(x,z)][1]):
            v=b.d.get((x,y,z),'')
            if v.startswith(ED): p(x,y,z,RFP if v==EDP else v.replace(ED,RF,1))
# ---------- chimney: a big stepped stack on the street-side wall, broad at the foot
b.box(-2,0,5,-1,2,8,shaft); b.box(-2,3,6,-1,23,7,shaft)
for x in(-2,-1): p(x,3,5,st(C,'south')); p(x,3,8,st(C,'north'))
for z in range(5,9): p(-3,0,z,st(C,'east'))
# a wooden collar near the top, then pots, one of them smoking
fire=smoke(b,-2,-1,6,7,23)
# ---------- life: goods in the passage, a sign bracket, plants where nobody walks
for q in((9,1,3),(9,1,4),(9,2,3)): p(*q,'barrel[facing=east]')
p(11,3,6,'lantern[hanging=true]')
for q in((9,1,6),(9,1,7),(9,2,6)): p(*q,'hay_block[axis=z]')
p(8,0,14,leaf('flowering_azalea')); p(7,0,14,leaf('azalea')); p(14,0,12,leaf('azalea')); p(15,0,9,leaf('flowering_azalea')); p(0,0,-2,leaf('azalea')); p(-2,0,10,leaf('azalea'))
R.wet={(x,R.col[(x,z)][0],z) for (x,z) in R.col if x<=0 and 4<=z<=9}; W.wet={(x,W.col[(x,z)][0],z) for (x,z) in W.col if x==9 and z>7 or x==10 and z>11}
webs(b,[(9,3,8),(12,3,2)])
b.old={(-1,24,6):None,(3,14,14):None,(3,15,14):None,(10,5,11):None,(10,6,11):None,(-1,10,3):None,(-1,11,3):None,(15,5,7):None,(15,6,7):None,(7,10,0):None,(7,11,0):None,(3,6,0):None,(3,7,0):None}
for q in((3,1,14),(9,1,9),(12,1,8),(12,1,4)): b.old[q]='moss_carpet'
for q in((-4,0,6),(-4,0,7),(-3,0,9),(-2,0,9),(-2,0,11),(4,0,-2),(5,0,-2),(6,0,-2),(15,0,4),(15,0,5),(6,0,14)): b.old[q]='azalea_leaves[persistent=true]'
# ---------- wider: rooms for travelers beside the passage, each stretch its own version
def section(x0,w,ground,kind,rear,up=False):
    x1=x0+w-1; m=x0+w//2; roof={k[1:]:v for k,v in b.d.items() if k[0]==12 and (v.startswith(ED) or k[1]==8 and k[2] in(1,11))}
    splice(b,[R,W],'x',x0,[12]*w,keep=[R]); spans(b)['x'].append((x0,x1))
    wipe(b,x0,x1,0,8,-2,15,lambda v:not v.startswith(ED)); wipe(b,x0,x1,9,40,2,10,lambda v:'spruce_stairs' not in v and 'spruce_planks' not in v and 'spruce_slab' not in v and 'oak' not in v)
    b.box(x0,0,1,x1,3,11,rough); b.box(x0+1,1,2,x1,3,10,None); b.box(x0+1,0,2,x1,0,10,FL)
    for x in range(x0,x1+1): p(x,0,12,st(STB,'north')); p(x,0,0,st(STB,'south'))
    for y in(1,2,3): p(x0,y,12,STONE if y<3 else st(STB,'north')); 
    p(x0,0,12,STONE); p(x0,0,13,st(STB,'north'))
    for y in(4,8): bx(y,11,x0,x1); bx(y,1,x0,x1); b.box(x0,y,2,x1,y,10,FL)
    if ground=='counter':
        for u in(m-1,m,m+1): p(u,2,11,PANE); p(u,1,12,st(BM,'north','top')); p(u,3,12,sl(BM,'top'))
    for u in lights(x0,w,'win')[0]:
        if ground in('bars','store'): p(u,2,11,'iron_bars')
        p(u,2,1,'iron_bars')
    if ground=='store': p(m-1,0,13,'barrel[facing=up]'); p(m,0,13,'barrel[facing=south]'); p(m,1,13,'barrel[facing=up]')
    panel(b,x0,w,5,11,1,kind,rear,PANE,SH)
    p(x0,4,12,None)
    for q in((m,3,6),(m,7,6)): p(*q,'lantern[hanging=true]')
    for x in range(x0,x1+1):  # the roof's lowest step, its trim and its ridge run on without a break
        for (y,z),v in roof.items(): p(x,y,z,v)
    if up: inside(b,x0,x1,lambda:dormer(b,W.top,m,6,10,13))
    return x0+w
at=13
at=section(at,4,'bars','win','plain')
at=section(at,8,'counter','wide','win',True)
at=section(at,5,'store','win','win')
# ---------- taller: up to two more floors under the one that leans out
END=at+1
for y in(5,6,7): p(END-1,y,11,LOG); p(END-1,y,1,LOG)  # the end wall leans out, so its corner posts are two wide
def storey(left,right,street,back,wing):
    splice(b,[R,W],'y',4,[4,5,6,7]); spans(b)['y'].append((4,7)); b.floors.append(4)
    wipe(b,-1,8,4,7,13,17); wipe(b,-1,8,4,7,-3,0); wipe(b,-1,-1,4,7,-3,5); wipe(b,-1,-1,4,7,8,17)
    wipe(b,9,END+3,4,7,12,17); wipe(b,9,END+3,4,7,-3,0)
    wipe(b,END+1,END+3,7,7,0,12,lambda v:v.startswith(ED))  # the roof's edge stays with the roof
    bx(4,13,0,8); bx(4,0,0,8)
    for y in(5,6,7):
        for x in(0,4,8): p(x,y,13,LOG); p(x,y,0,LOG)
        for x in(1,2,3,5,6,7): p(x,y,12,WALL); p(x,y,1,WALL)
        for z in range(1,13): p(0,y,z,LOG if z in(4,9) else WALL)
        for z in range(1,5): p(1,y,z,None)
        for z in range(9,12): p(1,y,z,None)
        for x in(1,2,3,5,6,7): p(x,y,1,WALL)
    for f,o,z,ks in(('south',13,12,(left,right)),('north',0,1,back)):
        for m,k in zip((2,6),ks):
            if k=='plain': bend(b,f,o,7,m-1,m+1)
            else:
                for y in(6,7): p(m,y,z,PANE); p(m-1,y,o,td(SH,f)); p(m+1,y,o,td(SH,f))
    for m,k in zip((2,11),street):
        if k=='plain': p(0,7,m-1,st(BM,'north','top')); p(0,7,m+1,st(BM,'south','top')); p(1,7,m-1,WALL); p(1,7,m+1,WALL)
        else:
            for y in(6,7): p(0,y,m,PANE); p(-1,y,m-1,td(SH,'west')); p(-1,y,m+1,td(SH,'west'))
    x=9
    for w,(k,r) in zip((4,4,8,5),wing): panel(b,x,w,5,11,1,k,r,PANE,SH); x+=w
    for y in(5,6,7): p(END-1,y,11,LOG); p(END-1,y,1,LOG)
b.floors=[0,4,8]
storey('win','plain',('win','plain'),('plain','win'),[('plain','win'),('win','win'),('win','plain'),('plain','win')])
storey('win','win',('plain','win'),('win','win'),[('win','plain'),('plain','plain'),('win','win'),('win','plain')])
setback(b,'west',0,5,60); setback(b,'east',END,5,60)
for x in(10,11,12):  # paved right up to it, so nothing is planted in the way of a cart
    for z in(12,13,14,15,0,-1): p(x,-1,z,'cobblestone')
for x in range(1,10):  # and on past the front door, so the passage and the door share one way in
    for z in(14,15): p(x,-1,z,'cobblestone')
finish(b,[R,W],'h'); save(b,'h')
