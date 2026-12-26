"""One old house: the roof falls steep, then flares, and on the left runs down low over an open store. Stone stair turret at the back right."""
from roofs3 import *
from arch2 import *
from grow import save
import random,math
b=B(); p=b.p; C='cobblestone'
def rough(x,y,z):
    r=random.Random(f'g{x//2}{y}{z//2}').random(); return C if r<.6 else 'andesite' if r<.8 else STONE
def beamx(y,z,x0,x1):
    for x in range(x0,x1+1): p(x,y,z,log(LOG,'x'))
def beamz(y,x,z0,z1):
    for z in range(z0,z1+1): p(x,y,z,log(LOG,'z'))
# ---------- stone ground floor, 9 x 11
b.box(5,0,2,13,3,12,rough); b.box(6,1,3,12,3,11,None); b.box(6,0,3,12,0,11,FL)
for x in(5,13):
    for z in(2,12):
        for y in range(4): p(x,y,z,STONE)
for z in range(2,13): p(14,0,z,st(C,'west'))
for x in range(5,14): p(x,0,1,st(C,'south'))
for x in range(10,14): p(x,0,13,st(C,'north'))
# the entrance: a double door set back in a pale stone arch, broad steps in front
for x,h in((7,'left'),(8,'right')):
    p(x,1,11,f'spruce_door[facing=north,half=lower,hinge={h}]'); p(x,2,11,f'spruce_door[facing=north,half=upper,hinge={h}]'); p(x,3,11,STONE)
    p(x,1,12,None); p(x,2,12,None); p(x,0,12,STONE); p(x,0,11,STONE)
    p(x,3,12,st(STB,'west' if x==7 else 'east','top'))
for x in(6,9):
    for y in(1,2,3): p(x,y,12,STONE); 
    for y in(1,2,3): p(x,y,11,STONE)
    p(x,0,13,STONE); p(x,3,13,'lantern[hanging=true]')
for x in(7,8): p(x,0,13,sl(STB,'top')); p(x,0,14,st(STB,'north'))
# the floor above shelters the door; two brackets carry it
for x in(6,9):
    p(x,3,13,None); p(x,0,14,st(STB,'north')); p(x,2,13,None)
for x in(7,8): p(x,0,13,STONE); p(x,0,14,STONE); p(x,0,15,st(STB,'north'))
p(10,3,13,'lantern[hanging=true]')
# one low window with a sill to the right of it, one at the back
p(11,2,12,PANE); p(12,2,12,PANE); beamx(3,12,10,13); p(11,1,13,st(STB,'north','top')); p(12,1,13,st(STB,'north','top'))
for x in(11,12): p(x,1,13,st(C,'north','top')) if 0 else None
p(11,2,2,PANE); p(12,2,2,PANE); beamx(3,2,10,13); p(11,1,1,st(STB,'south','top')); p(12,1,1,st(STB,'south','top'))
# ---------- timber floor, one step out; on the front the panels sit back behind the frame
b.box(5,4,2,13,4,12,FL); b.box(5,8,2,13,8,12,FL)
for y in(4,8): beamx(y,13,4,14); beamx(y,1,4,14); beamz(y,4,2,12); beamz(y,14,2,12)
for y in(5,6,7):
    for x in range(5,14): p(x,y,12,WALL)
    for x in(4,7,11,14): p(x,y,13,LOG)
    for x in range(5,14): p(x,y,2,WALL)
    for x in(4,9,14): p(x,y,1,LOG)
    for z in range(2,13): p(4,y,z,LOG if z==7 else WALL); p(14,y,z,LOG if z in(8,) else WALL)
    p(4,y,12,WALL); p(14,y,12,LOG)
# the main window: three lights between the two middle posts
for x in(8,10): p(x,6,12,PANE); p(x,7,12,PANE)
for y in(5,6,7): p(9,y,12,LOG)
for x in(8,9,10): p(x,5,13,leaf('azalea' if x==9 else 'flowering_azalea'))
bend(b,'south',13,7,5,6); bend(b,'south',13,7,12,13)
for x in(5,6,12,13): p(x,5,13,None)
# others are small, one to a side
p(14,6,10,PANE); p(14,5,10,PANE)
for z,f in((9,0),(11,0)):
    for y in(5,6): p(15,y,z,td(SH,'east'))
for x in(7,12):
    for q in(x-1,x): p(q,6,2,PANE); p(q,7,2,PANE)
for x in(5,8,10,13): p(x,6,1,td(SH,'north')); p(x,7,1,td(SH,'north'))
# what holds the step out: one bracket under each post
for x in(4,11,14): p(x,3,13,st(BM,'north','top'))
for x in(5,13): p(x,3,1,st(BM,'south','top'))
for z in(8,12): p(14,3,z,st(BM,'west','top'))
# ---------- roof
HR=[16.5,16,14,12,11,10,9.5,9]; HL=HR+[8.5,8,7.5,7]
Z0,Z1=0,14; col={}; seen={}  # seen: the lowest block of the roof you see from above, apart from its lining
def H(x,z):
    d=x-9; h=(HR if d>=0 else HL)[abs(d)]; s=sway(0,14,1.5)(z) if d==0 else 0
    return round((h+s)*2)/2
for x in range(-2,17):
    for z in range(Z0,Z1+1):
        h=H(x,z); e=z in(Z0,Z1); o=x+1 if x>9 else x-1; f='west' if x>9 else 'east'
        low=min(H(x+1,z),H(x-1,z)) if x==9 else H(o,z) if -2<=o<=16 else h-(.5 if h%1 else 1)
        S_,B_=(ED,EDP) if e or x in(-2,9,16) else (RF,RFP); cc={}; t=math.floor(h)
        if h%1: cc[t]=sl(S_)
        elif x in(-2,16): cc[t-1]=sl(S_,'top')
        elif h-low<=.5 or x==9: cc[t-1]=B_
        else: cc[t-1]=st(S_,f)
        for y in range(math.floor(low),min(cc)): cc[y]=B_
        seen[(x,z)]=min(cc)
        if -2<x<16: 
            y=min(cc)-1
            if (x,y,z) not in b.d and not e: cc[y]=BP
            elif e and x!=9: eave(cc,t,h,low,S_,f)
        col[(x,z)]=(max(cc),cc,e,0)
for z in(Z0,Z1): peak(col[(9,z)][1],[col[(8,z)][1],col[(10,z)][1]],'z')
for (x,z),(t,cc,e,d) in col.items():
    for y,v in cc.items(): p(x,y,z,v)
for z in(Z0,Z1): spike(b,9,z,col[(9,z)][0])
class R0: pass
R=R0(); R.col=col; R.top=lambda x,z:col.get((x,z),(None,))[0]
und=lambda x,z:min(seen[(x,Z0 if z<7 else Z1)],seen[(x,z)])
# ---------- gables: frame in front, panels behind
for x in range(5,14):
    for y in range(9,seen[(x,12)]): p(x,y,12,WALL)
    for y in range(9,seen[(x,2)]): p(x,y,2,WALL)
for x in range(0,16):
    for y in list(col[(x,13)][1]):
        if y<seen[(x,13)]: p(x,y,13,None)
    for y in list(col[(x,1)][1]):
        if y<seen[(x,1)] and x>4: p(x,y,1,None)
for z in(13,1):
    for x in(7,11):
        for y in range(9,und(x,z)): p(x,y,z,LOG)
    for x in range(7,12): p(x,13,z,log(LOG,'x')) if und(x,z)>13 else None
for y in(10,11): p(9,y,12,PANE); p(9,y,2,PANE)

for x in(8,10):
    for y in(10,11): p(x,y,13,td(SH,'south')); p(x,y,1,td(SH,'north'))
for x in(8,10): p(x,9,13,None)
p(9,8,14,None)
# the hoist: a beam out of the gable over the store of goods, with its lamp
p(9,14,14,'lantern[hanging=true]'); p(9,14,0,'lantern[hanging=true]')
# ---------- open store under the long roof
for z in(2,7,12):
    p(-1,0,z,STONE)
    for y in range(1,und(-1,z)): p(-1,y,z,LOG)
beamz(5,-1,2,12)
b.box(0,0,2,4,0,12,lambda x,y,z:C if random.Random(f'{x}{z}').random()<.7 else 'andesite')
for x in range(0,5):
    for y in range(1,seen[(x,2)]): p(x,y,2,rough(x,y,2) if y<4 else BP)
for x,y,z in((3,1,3),(3,1,4),(2,1,3),(3,2,3)): p(x,y,z,'hay_block[axis=z]')
for x,y,z in((4,1,9),(4,1,10),(4,2,10),(3,1,10)): p(x,y,z,'barrel[facing=south]')
for z in(4,5,6): p(0,1,z,'spruce_log[axis=x]') if 0 else None
# ---------- stair turret
cx,cz=15,4
D=lambda x,z:max(abs(x-cx),abs(z-cz),(abs(x-cx)+abs(z-cz))*.75)
def disc(r): return [(x,z) for x in range(cx-5,cx+6) for z in range(cz-5,cz+6) if D(x,z)<=r]
for x,z in disc(2.3):
    d=D(x,z)
    for y in range(0,12): p(x,y,z,(FL if y in(0,4,8,11) else None) if d<1.6 else STONE if y in(4,11) else rough(x,y,z))
for x,z in disc(3.1):
    if D(x,z)>2.3 and x>14 and (x,0,z) not in b.d: p(x,0,z,st(C,'west' if x-cx>abs(z-cz) else 'north' if z>cz else 'south'))
RAD=[4.1,3,2.3,2.3,1.6,1.6,1,1,.1,.1]
for x,z in disc(2.3):
    if D(x,z)<1.6: continue
    dx,dz=x-cx,z-cz; a='z' if abs(dx)==2 else 'x'
    for y in(7,11): p(x,y,z,log(LOG,a))
    for y in(8,9,10): p(x,y,z,WALL if 0 in(dx,dz) else LOG)
for i,r in enumerate(RAD):
    nx=RAD[i+1] if i+1<len(RAD) else -1
    for x,z in disc(r):
        dx,dz=x-cx,z-cz; f=('west' if dx>0 else 'east') if abs(dx)>=abs(dz) else ('north' if dz>0 else 'south')
        top=D(x,z)>nx; y=12+i; on=(R.top(x,z) or -9)>=y-1
        if i==0 and on:  # over the main roof there is no wooden edge, the two roofs run together
            if R.top(x,z)<y: p(x,y,z,sl(RF))
            continue
        p(x,y,z,(sl(ED) if i==0 else st(RF,f)[:-1]+(corner(dx,dz) or ']') if r>.5 else RFP) if top else RFP)
p(cx,12+len(RAD),cz,ED+'_wall')
for y,x,z in((2,17,4),(9,17,4),(10,17,4),(10,15,6),(9,15,2),(10,15,2)): p(x,y,z,PANE)
# ---------- chimney through the long side
b.box(5,8,4,6,18,5,shaft)
for z in(4,5): p(4,8,z,C); p(4,9,z,C); p(4,10,z,st(C,'east'))
fire=smoke(b,5,6,4,5,18)

# ---------- the back: a bread oven bulging out of the kitchen wall, and the wood for it
for x in(7,8,9):
    for z in(-1,0,1):
        for y in(0,1,2): p(x,y,z,C if y<2 or z>-1 else None)
    p(x,2,-1,st(C,'south')); p(x,3,0,st(C,'south')); p(x,3,1,C)
p(8,1,-1,'iron_bars'); p(8,1,0,None); p(7,3,1,C); p(9,3,1,C)
for x in(6,10): p(x,0,0,st(C,'east' if x<8 else 'west')); p(x,1,0,st(C,'east' if x<8 else 'west')) if x==6 else None
for q in((14,0,0),(15,0,0),(14,1,0)) if 0 else (): p(*q,'spruce_log[axis=z]')
# ---------- plants at the foot
for x,z in((11,14),(5,13),(12,14),(17,8),(16,9),(2,1),(11,0),(12,0),(5,0)): p(x,0,z,leaf('azalea' if (x+z)%3 else 'flowering_azalea'))
R.wet={(x,col[(x,z)][0],z) for (x,z) in col if not col[(x,z)][2] and (2.3<D(x,z)<=3.3 or (x in(3,4) and 3<=z<=6) or (x==2 and z==4) or (x>=15 and 8<=z<=10))}
webs(b,[(4,3,3)])
# only when old: a boarded attic window, a lost shutter, moss and growth creeping up from the wet side
L='azalea_leaves[persistent=true]'
b.old={(9,10,13):td(SH,'south'),(9,11,13):td(SH,'south'),(15,5,9):None,(15,6,9):None}
for q in((0,1,11),(1,1,12),(0,1,8),(1,1,9),(6,1,13)): b.old[q]='moss_carpet'
for q in((14,1,7),(14,1,8),(14,2,7),(15,0,8),(18,0,7),(-1,0,1),(0,0,1),(0,1,1),(11,1,13),(10,0,14),(-2,0,9),(-2,0,10)): b.old[q]=L
b.old.update(fire)
b.old.update({(5,6,1):None,(5,7,1):None,(10,10,1):None,(10,11,1):None})
growth(b,[(15,0,10),(4,0,1),(13,0,14)])
b.floors=[0,4]; finish(b,[R],'g'); save(b,'g')
