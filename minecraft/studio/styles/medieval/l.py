"""Manor: two wings around a yard, a round stair tower with the door in the corner between them. One wing grows sideways, the other toward the street."""
from roofs3 import *
from grow import *
import random,re,math
b=B(); p=b.p
def rough(x,y,z):
    r=random.Random(f'l{x//2}{y}{z//2}').random(); return STONE if r<.55 else 'stone' if r<.75 else 'cobblestone'
XE=37; ZE=36; REP=(5,9,13); A=17; A2=21  # the wing to the side ends at 17, the one to the street a floor higher
W=('z',0,1,'west'); C=('z',10,9,'east'); N=('x',0,1,'north'); K=('x',8,7,'south'); E_=('z',XE,XE-1,'east'); S=('x',ZE,ZE-1,'south'); S2=('x',ZE+1,ZE,'south')
pz=[16,20,24,32,36]; px=[18,22,26,34,37]
at=lambda s,u,y,o:(u,y,o) if s[0]=='x' else (o,y,u)
def out(s,u,y,v): p(*at(s,u,y,s[1]),v)
def fill(s,u,y,v): p(*at(s,u,y,s[2]),v)
def post(s,u,y,n=3):
    for q in range(y+1,y+1+n): out(s,u,q,LOG)
def pane(s,u,y):
    for q in(y+2,y+3): fill(s,u,q,PANE)
def shut(s,u,y):
    for q in(y+2,y+3): out(s,u,q,td(SH,s[3]))
def box(s,us,y):
    for k,u in enumerate(us): out(s,u,y+1,leaf('azalea' if k%2 else 'flowering_azalea'))
def panel_(s,u0,u1,y,k):
    """What is between two posts: plain color with curved corners, or a window in the middle."""
    a,c=u0+1,u1-1; n=c-a+1; m=(a+c)//2
    for u in range(a,c+1):
        for q in(y+1,y+2,y+3): fill(s,u,q,WALL)
    if n<1 or k=='bare': return
    if k=='close' and n<3: k='plain'
    if k=='close':  # posts every other block; an even gap keeps the odd one in the middle
        for u in ([v for v in range(a+1,c,2)] if n%2 else [a+1,c-1]): post(s,u,y)
        return
    if k=='plain' or n<3: bend(b,s[3],s[1],y+3,a,c) if n>1 else None; return
    if k=='bay':  # a small window built out on brackets, under a hood of slates
        o=s[1]+(s[1]-s[2]); f={'west':'east','east':'west','north':'south','south':'north'}[s[3]]
        for u in range(a,c+1):
            p(*at(s,u,y,o),st(BM,f,'top')); p(*at(s,u,y+1,o),BP); p(*at(s,u,y+3,o),st(RF,f))
            p(*at(s,u,y+2,o),LOG if u in(a,c) else PANE)
            if a<u<c: fill(s,u,y+2,None)
        return
    if k=='two':
        post(s,m,y)
        for u in(m-2,m+2): pane(s,u,y); shut(s,u-1,y); shut(s,u+1,y)
        return
    g=[m] if n%2 and n<7 else [m,m+1] if n%2==0 else [m-1,m,m+1]
    for u in g: pane(s,u,y)
    shut(s,g[0]-1,y); shut(s,g[-1]+1,y)
    if len(g)>1 and k=='wide': box(s,g,y)
def row(s,posts,y,kinds):
    for u in posts: post(s,u,y)
    for u0,u1,k in zip(posts,posts[1:],kinds): panel_(s,u0,u1,y,k)
def beam(s,u0,u1,y):
    for u in range(u0,u1+1): out(s,u,y,log(LOG,s[0]))
# ---------- stone ground floor of both wings
inside_=lambda x,z:(1<=x<=9 and 1<=z<=ZE-1) or (1<=x<=XE-1 and 1<=z<=7)
def shell(y0,y1,wall,part=inside_):
    for x in range(0,XE+1):
        for z in range(0,ZE+2):
            if not part(x,z): continue
            edge=any(not part(x+i,z+j) for i in(-1,0,1) for j in(-1,0,1))
            for y in range(y0,y1+1): p(x,y,z,wall(x,y,z) if edge else FL if y==y0 else None)
shell(0,4,rough)
for s,u0,u1 in((W,1,ZE-1),(N,1,XE-1),(K,16,XE-1),(C,14,ZE-1),(E_,1,7),(S,1,9)):
    f={'west':'east','east':'west','north':'south','south':'north'}[s[3]]
    for u in range(u0,u1+1): out(s,u,0,st(STB,f))
def foot(s,u):
    f={'west':'east','east':'west','north':'south','south':'north'}[s[3]]
    for y in(0,1,2): out(s,u,y,STONE)
    out(s,u,3,st(STB,f)); out(s,u,4,st(BM,f,'top'))
for u in(4,8,12)+tuple(pz[:-1]): foot(W,u)
for u in pz[:-1]: foot(C,u)
for u in(5,10,14)+tuple(px[:-1]): foot(N,u)
for u in px[:-1]: foot(K,u)
foot(E_,4)
for x,z in((0,0),(XE,0),(XE,8),(0,ZE),(10,ZE)):  # corners
    for y in range(5): p(x,y,z,STONE)
def slit(s,u,n=1):
    for i in range(n):
        for q in(2,3): fill(s,u+i,q,'iron_bars')
        out(s,u+i,1,st(STB,{'south':'north','east':'west','west':'east','north':'south'}[s[3]],'top'))  # a stone sill
for u in(6,14,18,28): slit(W,u)
for u in(12,20,30): slit(N,u)
slit(N,24); slit(E_,2); slit(E_,6); slit(C,18); slit(C,34)
for u in(20,24): slit(K,u,1)
slit(K,35)
# an open cart arch in the long stretch of the side wing, a shop window opposite it, a wide one to the street
for u in(27,33):
    for y in range(5): out(K,u,y,STONE)
for u in range(28,33):
    out(K,u,0,STONE)
    for y in(1,2,3): fill(K,u,y,BP); out(K,u,y,td(SH,'south'))
    out(K,u,4,st(STB,'west','top') if u==28 else st(STB,'east','top') if u==32 else sl(STB,'top'))
    p(u,0,9,st(STB,'north'))
def shopwindow(s,m):
    for u in(m-1,m,m+1):
        for y in(2,3): fill(s,u,y,PANE)
        out(s,u,1,st(BM,{'south':'north','east':'west'}[s[3]],'top'))
    for u in(m-2,m+2):
        for y in(2,3): out(s,u,y,td(SH,s[3]))
shopwindow(C,28); shopwindow(S,5)
for u in(2,8): foot(S,u)
# ---------- timber floors
def floor(y,side=True):
    part=inside_ if side else (lambda x,z:1<=x<=9 and 1<=z<=ZE-1)
    shell(y,y+3,lambda x,q,z:FL if q==y else WALL,part)
    beam(W,0,ZE,y); beam(C,8 if side else 0,ZE,y); beam(N,0,XE if side else 10,y); beam(S,0,10,y)
    if side: beam(K,10,XE,y); beam(E_,0,8,y)
KW=[('plain','win','bay','win','plain','plain','wide','win'),('win','plain','plain','plain','win','win','two','plain'),('plain','bay','win','plain','plain','plain','wide','win')]
KC=[('bare','win','plain','wide','plain'),('bare','plain','win','two','win'),('bare','plain','plain','wide','plain')]
KN=[('wide','plain','win','plain','win','plain','wide','plain'),('win','win','plain','plain','plain','win','two','plain'),('wide','plain','plain','win','plain','plain','wide','plain')]
KK=[('bare','plain','win','wide','plain'),('bare','win','plain','two','plain'),('bare','plain','plain','wide','plain')]
KS=[('plain','wide','plain'),('plain','plain','plain'),('plain','win','plain')]
KE=[('win','win'),('plain','plain'),('win','win')]
allz=[0,4,8,12]+pz; alln=[0,5,10,14]+px
for n,y in enumerate(REP):
    floor(y)
    if n==1:
        for K_ in(KW,KC,KN,KK,KE): K_[1]=tuple('close' if k=='plain' else k for k in K_[1])
    row(W,allz,y,KW[n]); row(N,alln,y,KN[n]); row(C,[14]+pz,y,KC[n]); row(K,[16]+px,y,KK[n]); row(E_,[0,4,8],y,KE[n]); row(S,[0,3,7,10],y,KS[n])
floor(A,False); beam(K,10,XE,A); beam(E_,0,8,A)
for x in range(10,XE):
    for z in range(1,8): p(x,A,z,FL)
row(W,allz,A,('plain','plain','win','plain','win','plain','two','win')); row(C,[0,4,8,12]+pz,A,('bare','bare','bare','plain','plain','win','two','plain')); row(N,[0,5,10],A,('win','win'))
# the top floor and the gable stand one block farther out over the street
for x in range(0,11):
    p(x,A,ZE,FL if 0<x<10 else log(LOG,'z')); p(x,A,ZE+1,log(LOG,'x'))
    for y in(A+1,A+2,A+3): p(x,y,ZE,None); p(x,y,ZE-1,None if 1<x<9 else WALL if 0<x<10 else LOG)
row(S2,[0,3,7,10],A,('plain','wide','plain'))
for x in(0,10):
    for y in(A+1,A+2,A+3): p(x,y,ZE,LOG)
for x in(0,3,7,10): p(x,A-1,ZE+1,st(BM,'north','top'))
for x in range(1,10):
    for z in range(1,ZE+1): p(x,A2,z,FL)
beam(W,0,ZE+1,A2); beam(C,0,ZE+1,A2); beam(N,0,10,A2); beam(S2,0,10,A2)
# ---------- roofs: the taller one runs to the street, the lower one runs into it
hi=[A2+9.5,A2+9,A2+7,A2+5,A2+3,A2+1.5,A2+1]; lo=[A+7.5,A+7,A+5,A+3,A+1.5,A+1]
R=Roofs3(b,[dict(axis='z',c=5,neg=hi,pos=hi,a0=-1,a1=ZE+2,sag=lambda a:max(0,1.5-.5*min(a+1,ZE+2-a)))])
Q=Roofs3(b,[dict(axis='x',c=4,neg=lo,pos=lo,a0=10,a1=XE+1,edge=(XE+1,),sag=lambda a:max(0,1.5-.5*(XE+1-a)))]); join(b,Q,R)
# at the back the tall gable's foot would lie loose on the lower roof: it ends where that roof starts
for (x,z) in [k for k in R.col if k[0]>=11 and k[1]<=0]:
    for y in R.col[(x,z)][1]:
        if y>=math.floor(Q.h(0,max(x,10),z) or 0) or (x,z) not in Q.col: p(x,y,z,None)
    if (x,z) in Q.col:
        for y,v in Q.col[(x,z)][1].items(): p(x,y,z,v)
def gable(s,far,c,legs,ends,base,R,kind):
    """Color up to the roof, posts in line with the ones below, a window on the attic floor and a small one near the top."""
    seen=lambda u,o:R.seen.get((at(s,u,0,o)[0],at(s,u,0,o)[2]))
    U=lambda u:min(seen(u,s[1]),seen(u,far))
    for u in range(ends[0],ends[1]+1):
        q=at(s,u,0,s[1]); col=R.col[(q[0],q[2])][1]
        for y in list(col):
            if y<seen(u,s[1]): p(q[0],y,q[2],None)
        if ends[0]<u<ends[1]:
            for y in range(base+1,seen(u,s[2])): fill(s,u,y,WALL)
    for u in legs+ends:
        for y in range(base+1,U(u)): out(s,u,y,LOG)
    if legs[1]-legs[0]==4:
        for u in range(legs[0],legs[1]+1):
            if base+4<U(u)-1 or legs[0]<u<legs[1]: out(s,u,base+4,log(LOG,s[0]))
        for y in(base+5,base+6): fill(s,c,y,PANE)
    if kind=='wide':
        for u in(c-1,c,c+1): pane(s,u,base-1); 
        box(s,(c-1,c,c+1),base-1) if 0 else None
        for u in(c-1,c,c+1): out(s,u,base+1,None)
    else: pane(s,c,base-1); shut(s,c-1,base-1); shut(s,c+1,base-1)
    for u in range(ends[0]+1,ends[1]):  # a strip of timber inside the edge, over the slates' cut ends
        v=u+(1 if u<c else -1); q,e=at(s,u,0,s[1]),at(s,v,0,s[1])
        for y in range(max(base+1,seen(u,s[1])),R.top(q[0],q[2])):
            if c not in(u,v) and (e[0],y,e[2]) not in b.d: out(s,v,y,BP)
for x in(1,9):
    for z in range(1,ZE+1):
        for y in range(A2+1,R.seen[(x,z)]): p(x,y,z,WALL)
for z in(1,7):
    for x in range(10,XE):
        for y in range(A+1,Q.seen[(x,z)]): p(x,y,z,WALL)
gable(S2,ZE+2,5,(3,7),(0,10),A2,R,'win'); gable(N,-1,5,(3,7),(0,10),A2,R,'win'); gable(E_,XE+1,4,(2,6),(0,8),A,Q,'win')
spike(b,5,ZE+2,R.top(5,ZE+2)); spike(b,5,-1,R.top(5,-1)); spike(b,XE+1,4,Q.top(XE+1,4))
for z in range(1,8):
    for y in range(A+1,A2+6):
        if (b.d.get((11,y,z)) or '').startswith(ED) and y>=math.floor(Q.h(0,11,z)): p(11,y,z,Q.col[(11,z)][1].get(y))
# ---------- roof windows, one in every long stretch
class Turn:
    """The same drawing facing sideways, counted from a line."""
    def __init__(s,sign,line): s.g,s.l=sign,line; s.t={'south':'east' if sign>0 else 'west','north':'west' if sign>0 else 'east','east':'south','west':'north'}
    def at(s,u,o): return (s.l+s.g*o,u)
    def p(s,u,y,o,v): x,z=s.at(u,o); p(x,y,z,re.sub(r'facing=(\w+)',lambda m:'facing='+s.t[m[1]],v) if v else v)
for g,u in((1,27),(-1,27),(1,34),(-1,34),(-1,8)):  # the first two repeat with their stretch, the rest are there at every size
    T=Turn(g,5); dormer(T,lambda u,o:R.top(*T.at(u,o)),u,1,4,A2+7)
dormer(b,Q.top,30,5,7,A+6)
# ---------- the stair tower: stone all the way up, a timber room on top, a pointed roof
TX,TZ=13,11; D=lambda i,j:max(abs(i),abs(j),(abs(i)+abs(j))*.75); T5=range(-5,6); TOPF=A2+2
face=lambda i,j:('west' if i>0 else 'east') if abs(i)>=abs(j) else ('north' if j>0 else 'south')
for i in T5:
    for j in T5:
        x,z=TX+i,TZ+j; d=D(i,j)
        if d<=2.3:
            for y in range(TOPF+1): p(x,y,z,(STONE if y in(4,A-1) else rough(x,y,z)) if d>=1.6 else FL if y in(0,*REP,A,A2) else None)
        elif d<=3.1 and x>10 and z>8: p(x,0,z,st('cobblestone',face(i,j)))
        if d<=3.1:
            ring_=d>2.3
            p(x,TOPF,z,BP if ring_ else FL)
            for q in(1,2,3): p(x,TOPF+q,z,(LOG if abs(i)+abs(j)==4 and max(abs(i),abs(j))==3 or abs(i)==abs(j) else WALL) if ring_ else None)
            p(x,TOPF+4,z,BP if ring_ else FL)
            if ring_ and (abs(i)==3 or abs(j)==3) and (i,j) in((3,1),(3,-1),(1,3),(-1,3)) : p(x,TOPF-1,z,st(BM,face(i,j),'top'))
for i,j,f in((0,3,'south'),(3,0,'east'),(0,-3,'north'),(-3,0,'west')):
    for q in(2,3): p(TX+i,TOPF+q,TZ+j,PANE)
for y in(*REP,A):
    k=(y-5)//4%2
    p(TX+(2 if k else 0),y+2,TZ+(0 if k else 2),'iron_bars')
RAD=[4,3.1,3.1,2.3,2.3,1.6,1.6,1,1,.1,.1]
for k,r in enumerate(RAD):
    nx=RAD[k+1] if k+1<len(RAD) else -1
    for i in T5:
        for j in T5:
            if D(i,j)>r: continue
            v=RFP if D(i,j)<=nx or r<.5 else sl(ED) if k==0 else st(RF,face(i,j))[:-1]+(corner(i,j) or ']')
            if k==0 and D(i,j)<=nx: v=EDP if D(i,j)>2.3 else BP
            p(TX+i,TOPF+5+k,TZ+j,v)
p(TX,TOPF+16,TZ,ED+'_wall'); p(TX,TOPF+17,TZ,ED+'_fence')
# the way in, facing the street, under a small roof
for i in(-1,1):
    for y in(1,2,3): p(TX+i,y,TZ+2,STONE)
p(TX,3,TZ+2,'chiseled_stone_bricks'); p(TX,1,TZ+2,'spruce_door[facing=north,half=lower]'); p(TX,2,TZ+2,'spruce_door[facing=north,half=upper]')
p(TX,1,TZ+1,None); p(TX,2,TZ+1,None)
for i in(-1,0,1): p(TX+i,0,TZ+3,STONE); p(TX+i,0,TZ+4,st(STB,'north')); p(TX+i,4,TZ+3,EDP); p(TX+i,4,TZ+4,st(ED,'north'))
for i in(-1,1): p(TX+i,3,TZ+3,'lantern[hanging=true]')
# ---------- chimney on the side wing's far end
top=Q.top(35,4)+3
for z in(3,4):
    for y in range(A+1,top): p(35,y,z,shaft(35,y,z))
fire=smoke(b,35,35,3,4,top)
# ---------- things along the walls
for q,v in {(16,1,9):'barrel[facing=up]',(24,1,9):'hay_block[axis=x]',(24,2,9):None,(35,1,9):'barrel[facing=up]',(11,1,34):'barrel[facing=up]',(11,0,34):'barrel[facing=up]'}.items():
    if v and q[1]==1: p(q[0],0,q[2],v) if (q[0],0,q[2]) not in b.d else None
# the two sides away from the court: stores and plants between the buttresses, each stretch its own
def side(s,u0,u1,kind):
    o=s[1]-1; f={'west':'east','north':'south'}[s[3]]; lay=f"spruce_log[axis={'x' if s[0]=='z' else 'z'}]"
    for k,u in enumerate(range(u0,u1+1)):
        q=lambda y,v,o=o:p(*at(s,u,y,o),v)
        if kind=='wood':  # a pile under its own small roof
            q(0,lay); q(1,lay); q(1,lay,s[1]); q(2,lay,s[1]); q(2,st(RF,f)); q(3,st(RF,f),s[1])
        elif kind=='stores':
            q(0,('barrel[facing=up]','barrel[facing=up]','hay_block[axis=y]')[k%3])
            if k==0: q(1,'barrel[facing=up]')
        elif kind=='bench': q(0,st(BM,f))
        elif kind=='climb':
            mid=abs(u-(u0+u1)//2); q(0,leaf('azalea' if k%2 else 'flowering_azalea'))
            for y in range(1,4-mid): q(y,leaf('azalea' if (k+y)%3 else 'flowering_azalea'),s[1])
        else: q(0,leaf('azalea' if k%2 else 'flowering_azalea'))
for u0,u1,k in((1,3,'stores'),(5,7,'plants'),(9,11,'wood'),(13,15,'bench'),(17,19,'plants'),(21,23,'climb'),(25,27,'stores'),(29,31,'wood')): side(W,u0,u1,k)
for u0,u1,k in((1,4,'climb'),(6,9,'wood'),(11,13,'bench'),(15,17,'stores'),(19,21,'plants'),(23,25,'bench'),(27,29,'wood'),(31,33,'stores'),(35,36,'plants')): side(N,u0,u1,k)
for q in((11,0,18),(20,0,9),(11,0,22),(3,0,ZE+1),(7,0,ZE+1)): p(*q,leaf('azalea' if q[0]%2 else 'flowering_azalea')) if q not in b.d else None
# ---------- a lamp for every stretch of every floor
hang=lambda x,y,z:p(x,y,z,'lantern[hanging=true]') if (x,y,z) not in b.d and (x,y+1,z) in b.d else None
for y in(4,*(f+3 for f in REP)):
    for z in(4,9,13,18,22,28,34): hang(5,y,z)
    for x in(12,16,20,24,30,35): hang(x,y,4)
for z in(4,9,13,18,22,28,34): hang(5,A+3,z); hang(5,R.seen[(5,z)]-2,z)
for x in(12,16,20,24,30,33): hang(x,Q.seen[(x,4)]-2,4)
for y in(4,*(f+3 for f in REP),A+3): hang(TX,y,TZ)
hang(TX,TOPF+3,TZ); hang(TX,A2+1,TZ)
# the way to the door is part of the house, so it grows with the wing beside it
for z in range(15,ZE+2):
    for x in range(12,15): p(x,-1,z,'cobblestone')
    for x in(11,15):
        if random.Random(f'path{x}{z}').random()<.4: p(x,-1,z,'cobblestone')
for x in range(28,33):
    for z in(10,11): p(x,-1,z,'cobblestone')
# a well in the corner of the court: a stone ring full of water, two posts and a small tiled roof
wx,wz=36,14
for x in range(wx-1,wx+2):
    for z in range(wz-1,wz+2): p(x,-1,z,'cobblestone'); p(x,0,z,'water' if (x,z)==(wx,wz) else 'cobblestone')
for x in(wx-1,wx+1):
    for y in(1,2): p(x,y,wz,'spruce_fence')
for x in range(wx-2,wx+3):
    m=ED if abs(x-wx)==2 else RF
    for z,f in((wz-1,'south'),(wz+1,'north')): p(x,3,z,f'{m}_stairs[facing={f},half=bottom]')
    p(x,3,wz,EDP); p(x,4,wz,sl(ED))
p(wx,2,wz,'lantern[hanging=true]')
b.old={**fire}
for q in((12,1,15),(16,0,10),(11,0,15)): b.old[q]='moss_carpet'
for q in((-1,0,15),(-1,0,6),(11,0,23),(19,0,9),(XE+1,0,3)): b.old[q]='azalea_leaves[persistent=true]'
b.old={k:v for k,v in b.old.items() if v is None or k not in b.d}
for x in range(wx-2,wx+3):  # weeds climb the house, not the well
    for z in range(wz-2,wz+3):
        for y in range(4): (x,y,z) in b.d or b.old.update({(x,y,z):None})
R.wet={(x,R.top(x,z),z) for x in(9,10,11) for z in range(0,9) if R.top(x,z)}
b.floors=[0,*REP,A,A2]; sp=spans(b); sp['x']=[(18,21),(22,25),(26,33)]; sp['y']=[(y,y+3) for y in REP]; sp['z']=[(16,19),(20,23),(24,31)]
finish(b,[R,Q],'l'); save(b,'l')
