"""small.py : what stands on small plots. Each is a dark body with plates of the file's color, lines of light and one
big thing of crystal or hologram that shows from every side: a bud, a garden under leaning glass, a round lantern
on a slim house, two blades, a house floating over its garden, and a hall with crystals between its fins."""
from nkit import *
from p4 import pane,WIN,WHITE
DOOR='warped_door'
WAYS=('south','north','east','west')
def sides(b,x0,x1,z0,z1): return Side(b,'south',z1,x0,x1),Side(b,'north',z0,x0,x1),Side(b,'east',x1,z0,z1),Side(b,'west',x0,z0,z1)
def door(s,u,o,over=EDGE,leaf=DOOR,right=False):
    """One leaf in the wall o out, the way in front of it open."""
    for y,half in((0,'lower'),(1,'upper')): s.p(u,y,o,f'{leaf}[facing=in,half={half},hinge={"right" if right else "left"}]')
    s.p(u,2,o,over); s.box(u,u,0,1,o-1,o-1,SIGN)
def paved(b,x1,z1): b.box(0,-1,0,x1,-1,z1,BASE)
def spikes(b,x,y,z,*highs):
    """A clump of crystals growing up from one spot: one of each height, in the middle and then around it."""
    for (i,j),h in zip(((0,0),(1,0),(0,1),(-1,0),(0,-1)),highs):
        if h: b.box(x+i,y,z+j,x+i,y+h-2,z+j,CRYSTAL) if h>1 else None; b.p(x+i,y+h-1,z+j,TIP)
def vines(s,us,y,long=2):
    """Glowing vines hanging in front of the wall from the ledge over them, the first ones longest."""
    for i,u in enumerate(us): s.box(u,u,y-max(0,long-1-i),y,1,1,VINE)
def bay(s,kind,a,z,y0,y1):
    """What fills the wall between two ribs, a floor at a time so that any floor can repeat."""
    if kind=='plate':
        s.box(a,z,y0,y1-1,1,1,WALL)
        if z-a>1:  # two plates with status lights in the seam between them, as on the big ones
            m=(a+z)//2; s.box(m,m,y0,y1-1,1,1,None)
            for y in range(y0,y1): s.p(m,y,0,LIT if y%4==2 else SIGN)
        return
    for y in range(y0,y1,4):
        if kind=='glass':
            s.box(a,z,y,y,0,1,EDGE); pane(s,a,z,y+1,y+3)
            if y==0: [s.p(u,1,1,TIP) for u in range(a,z+1,2)]  # crystals coming up along the street
        elif kind=='slot':  # a dark gap with copper pipes climbing it past a lit grate
            s.box(a,z,y,y+3,0,0,SIGN); s.box(a,a,y,y+3,1,1,CU); s.box(z,z,y,y+3,1,1,'waxed_lightning_rod[facing=up]'); s.p(z,y+1,1,PIPE)
            if z-a>1: s.box(a+1,z-1,y+1,y+2,0,0,'waxed_exposed_copper_grate'); s.box(a+1,z-1,y+1,y+2,-1,-1,GOLD)
        elif kind=='low': s.box(a,z,y,y+1,1,1,WALL); pane(s,a,z,y+2,y+3)
        elif kind=='vine':  # crystal climbing the wall, a light at every floor and hologram leaves by turns
            m=(a+z+1)//2; s.box(m,m,y,y+3,1,1,CRYSTAL); s.p(m,y,1,LIT)
            for q,u in((1,m-1),(3,m+1)):
                for at in(q,2)[:1+(q==1)]:  # a light behind each leaf, or it is dull at night
                    if a<=u<=z: s.p(u,y+at,1,HOLO); s.p(u,y+at,0,PINK)
def body(b,x0,x1,z0,z1,y0,y1,kinds,across=(4,0),back=(4,0)):
    """A dark block with steel at its corners and ribs, and a bay of some kind between each two. `across` and `back`
    say how far apart the ribs are and which column has one; kinds(way,i,last) says what the bays are."""
    b.box(x0,y0,z0,x1,y1-1,z1,FR)
    for s in sides(b,x0,x1,z0,z1):
        flat=s.way in('south','north'); step,first=across if flat else back; at=lambda u:s.at(u,0,0)[0 if flat else 2]
        groups={}
        for u in range(s.n):
            if u in(0,s.n-1) or (at(u)-first)%step==0: s.box(u,u,y0,y1-1,0,0,EDGE)
            else: groups.setdefault((at(u)-first)//step,[]).append(u)
        last=max(groups)
        for i,us in groups.items():
            if kind:=kinds(s.way,i,last): bay(s,kind,us[0],us[-1],y0,y1)
def unit(b,x,y,z): b.box(x,y,z,x+1,y,z+1,BOX); b.box(x,y+1,z,x+1,y+1,z+1,td('iron','north','bottom','false'))
def tank(b,x,y,z,h=2): b.box(x,y,z,x+1,y+h-1,z+1,CU); b.box(x,y+h,z,x+1,y+h,z+1,sl(EDGE))
def band(b,x0,x1,z0,z1,y,v):
    """One line right round."""
    for s in sides(b,x0,x1,z0,z1): s.box(0,s.n-1,y,y,0,0,v)

# ---- the bud: an eight-sided pod whose ribs open like petals around one big crystal
def ring(r,cut):
    """The spots of an eight-sided ring around the middle of the pod, and whether each is one of its corners."""
    inside=lambda x,z:max(abs(x),abs(z))<=r and abs(x)+abs(z)<=2*r-cut
    for x in range(-r,r+1):
        for z in range(-r,r+1):
            if inside(x,z): yield x,z,not all(inside(x+a,z+c) for a,c in((1,0),(-1,0),(0,1),(0,-1))),sorted((abs(x),abs(z)))==[r-cut,r]
def pod(floors=2):
    b=B(); m=4; T=4*floors
    def layer(y,r,cut,wall,rib=EDGE,fill=FR):
        for x,z,edge,corner in ring(r,cut): b.p(m+x,y,m+z,rib if corner else wall if edge else fill)
    layer(-1,4,2,BASE,BASE,BASE)
    # a slim foot, and over it a wider body
    for y in(0,1,2): layer(y,3,1,WALL)
    layer(3,3,1,GOLD,GOLD)
    for f in range(1,floors):
        layer(4*f,4,2,WALL)
        for y in(1,2,3): layer(4*f+y,4,2,WALL)
    F,K,R,L=sides(b,0,8,0,8)
    for f in range(1,floors):
        for s in(F,K,R,L): pane(s,3,5,4*f+1,4*f+2); s.box(3,5,4*f+3,4*f+3,1,1,None)
    foot=sides(b,1,7,1,7); door(foot[0],3,0)
    for s in foot[1:]: pane(s,2,4,1,2)
    layer(T,4,2,PINK,PINK)
    # four dark ribs close over one big crystal like the leaves of a bud, with room between them to see it
    for i,j in((1,1),(1,-1),(-1,1),(-1,-1)):
        for x,z,low,high in((3,3,1,3),(3,2,3,3),(2,2,3,5),(2,1,5,5),(1,1,5,6)): b.box(m+x*i,T+low,m+z*j,m+x*i,T+high,m+z*j,EDGE)
    for x,z in((3,0),(-3,0),(0,3),(0,-3)): spikes(b,m+x,T+1,m+z,2)
    layer(T+1,2,1,CRYSTAL,CRYSTAL,CRYSTAL); layer(T+2,1,0,CRYSTAL,CRYSTAL,CRYSTAL); layer(T+3,1,1,CRYSTAL,CRYSTAL,CRYSTAL)
    for x,z in((2,0),(-2,0),(0,2),(0,-2)): b.p(m+x,T+2,m+z,TIP)
    for x,z in((1,0),(-1,0),(0,1),(0,-1)): b.p(m+x,T+4,m+z,TIP)
    b.box(m,T+4,m,m,T+7,m,CRYSTAL); b.p(m,T+8,m,TIP)
    return b

# ---- the glass slope: a shop, and standing out over it a garden under glass that leans back from the street
def slope(floors=2,bays=3):
    b=B(); X=4*bays; T=4*floors; Z=8; H=5; paved(b,X,Z)
    kinds={'south':('glass','plate'),'north':('plate','vine'),'east':('plate','slot'),'west':('slot','plate')}
    body(b,1,X-1,1,Z-1,0,T,lambda way,i,last:kinds[way][i%2])
    F=Side(b,'south',Z-1,1,X-1); F.box(1,2,0,3,0,1,None); F.box(1,2,3,3,0,0,EDGE); F.box(1,2,0,2,-1,-1,SIGN); F.p(1,0,0,WALL); F.box(1,1,1,2,0,0,LIME); door(F,2,0)
    # the garden, out over the shop, on a line of light
    b.box(0,T,0,X,T,Z,FR); band(b,0,X,0,Z,T,PINK)
    for x in range(X+1):
        rib=x%4==0
        for i in range(H+1):
            y=T+1+i; z=Z-i
            b.p(x,y,z,EDGE if rib or i==H else WIN)
            if rib: b.p(x,y+1,z,st(EDGE,'north')) if i<H else None
            elif i<H: b.p(x,y,z-1,'light[level=15]'); b.p(x,y,z-2,WHITE)
            for q in range(T+1,y):  # the ends are glass too, down from the slope
                if x in(0,X): b.p(x,q,z,EDGE if z%4==0 else WIN); b.p(1 if x==0 else X-1,q,z,'light[level=15]')
        b.box(x,T+1,0,x,T+H,0,EDGE if rib else WALL); b.box(x,T+H+1,0,x,T+H+1,Z-H,EDGE)
    b.box(0,T+1,1,0,T+H,2,WIN); b.box(X,T+1,1,X,T+H,2,WIN); b.box(1,T+1,1,X-1,T+H,2,FR)
    K=Side(b,'north',0,0,X)
    for i in range(bays): bay(K,'vine' if i%2 else 'low',4*i+1,4*i+3,T+1,T+5)
    # what grew too big for it
    for i in range(bays): spikes(b,4*i+2,T+H+2,1+i%2,*((3,2,1),(5,3,2,1),(4,2))[i%3])
    return b

# ---- the round top: a slim house carrying a wide round lantern, its ribs of crystal bending over the top
def rounded(floors=5,bays=4,deep=3):
    b=B(); X=4*bays; Z=4*deep; T=4*floors; low=T-4; paved(b,X,Z)
    body(b,1,X-1,1,Z-1,0,4,lambda way,i,last:'plate' if way!='south' and i%2 else 'glass')
    front=lambda i,last:'vine' if i==last else 'glass' if i%2==0 else 'plate'
    kinds={'south':front,'north':lambda i,last:'vine' if i==0 else 'slot' if i==last else 'plate' if i%2 else 'low','east':lambda i,last:'plate' if i%2==0 else 'glass','west':lambda i,last:'slot' if i==0 else 'glass' if i%2 else 'plate'}
    body(b,1,X-1,1,Z-1,4,low,lambda way,i,last:kinds[way](i,last)); band(b,1,X-1,1,Z-1,3,GOLD)
    F=Side(b,'south',Z-1,1,X-1); F.box(1,2,0,2,0,1,None); F.box(1,2,0,2,-1,-1,SIGN); F.box(1,1,0,2,0,0,LIME); door(F,2,0,GOLD)
    # the lantern
    top=lambda x:T+min(3,min(x,X-x))  # the highest full block over each column
    for x in range(X+1):
        h=top(x)
        for z in range(Z+1):
            rib=z%4==0
            b.box(x,low,z,x,h,z,FR); b.p(x,h,z,CRYSTAL if rib else WALL)
            if x in(0,X): b.box(x,low+1,z,x,h,z,CRYSTAL if rib else WALL)
            if x in(0,X) and not rib: b.box(x,low+2,z,x,low+3,z,WIN)
            if min(x,X-x)<3 and not rib: b.p(x,h+1,z,st(EDGE,'east' if x<X/2 else 'west'))
        for z in(0,Z):
            b.box(x,low+1,z,x,h,z,WIN); b.p(x,h,z,EDGE)
            if 0<x<X: b.p(x,h-1,z,PINK)
            if x in(0,X): b.box(x,low+1,z,x,h,z,EDGE)
            elif x%4==0: b.box(x,low+1,z,x,h-2,z,EDGE)
    band(b,0,X,0,Z,low,WALL)
    # a crest of crystal grows along one shoulder, and a smaller one starts on the other
    for z in range(0,Z+1,4):
        n=z//4; x=X-3 if n%2 else 3; spikes(b,x,T+4,min(max(z,1),Z-1),*((4,3,2,2,1) if n%2 else (3,2,1,1)))
    unit(b,X-5,T+4,1)
    return b

# ---- the blades: a slim dark house between two tall blades edged in crystal, the way in where one of them stands clear
def blade(floors=5,bays=2,deep=3):
    b=B(); X=5+3*bays; Z=4*deep-1; T=4*floors; paved(b,X,Z+1); e=X-3
    b.box(1,0,1,X-1,T-1,Z-1,FR); F=Side(b,'south',Z-1,0,X); K=Side(b,'north',1,0,X)
    for f in range(floors):
        y=4*f; k=f%3
        for s,a,z in((F,1,e),(K,3,X-1)):
            s.box(a,z,y+3,y+3,0,1,EDGE)
            if f==0: s.box(a,z,0,0,0,0,WALL); pane(s,a,z,1,2)
            elif k==1 or f==floors-1: s.box(a,z,y,y,1,1,WALL); pane(s,a,z,y+1,y+2)
            elif k==2: s.box(a,z,y,y+2,1,1,WALL)
            else: s.box(a,z,y,y+1,1,1,WALL); pane(s,a,z,y+2,y+2)
    # the seam between the house and its tall blade: crystal behind hologram, front and back
    for s,u in((F,e+1),(K,1)):
        for y in range(4,T+1): s.p(u,y,0,PINK); s.p(u,y,1,CRYSTAL if y%4==0 else HOLO); s.p(u+1,y,0,EDGE); s.p(u+1,y,1,LIT if y%4==0 else CRYSTAL)
        s.box(u,u+1,0,3,0,0,EDGE)
    door(F,e+1,0,right=True); F.box(e+1,e+2,3,3,0,1,GOLD); F.box(e+2,e+2,0,2,0,0,LIME)
    b.box(1,T,1,X-1,T,Z-1,EDGE); band(b,1,X-1,1,Z-1,T,GOLD)
    # the blades: one highest at the street, the other lower and highest at the back
    for x,high,tip in((X,lambda z:{0:2,1:3,Z-1:6,Z:8,Z+1:10}.get(z,4),10),(0,lambda z:{0:6,1:5,2:3}.get(z,2 if z<Z else 1),6)):
        for z in range(Z+2):
            h=T+high(z); b.box(x,0,z,x,h-1,z,WALL); b.p(x,h,z,CRYSTAL)
        for z in(0,Z+1): b.box(x,4,z,x,T+high(z),z,CRYSTAL); b.box(x,0,z,x,3,z,EDGE); [b.p(x,y,z,LIT) for y in range(4,T,4)]
        z=Z+1 if tip>6 else 0; b.p(x,T+tip+1,z,TIP)
        s=Side(b,'east' if x else 'west',x,0,Z+1); at=lambda q:s.n-1-q if x else q
        for f in range(floors):  # slits, by turns nearer the street and nearer the back
            y=4*f; us=sorted(at(q) for q in((2,4) if f%2 else (6,8))); pane(s,us[0],us[1],y+1,y+1)
            s.box(1,s.n-2,y+3,y+3,0,0,EDGE)
    unit(b,2,T+1,3); tank(b,e,T+1,Z-3); b.p(e,T+4,Z-3,'waxed_lightning_rod[facing=up]')
    return b

# ---- the hanging garden: a house floating over its garden, held up by a dark core and crystals
def garden(floors=4,bays=4,deep=3):
    b=B(); X=4*bays; Z=4*deep; T=4*floors; paved(b,X,Z)
    body(b,1,X-1,1,Z-1,0,3,lambda *a:None)
    for s in sides(b,1,X-1,1,Z-1):
        for i in range((s.n+1)//4):
            a,z=max(1,4*i),min(s.n-2,4*i+2); s.box(a,z,0,0,0,0,WALL); pane(s,a,z,1,2)
    F=Side(b,'south',Z-1,1,X-1); F.box(1,2,0,2,0,0,LIME); F.box(1,2,0,2,-1,-1,SIGN); door(F,2,0,GOLD)
    b.box(0,3,0,X,3,Z,EDGE); band(b,0,X,0,Z,3,PINK)
    # the garden, open on all sides around the core
    b.box(4,4,4,X-4,7,Z-4,SIGN)
    for s in sides(b,4,X-4,4,Z-4):
        for u in range(s.n): s.box(u,u,4,7,0,0,GOLD if u%4==2 else EDGE)
    for x in(1,X-1):
        for z in(1,Z-1): b.box(x,4,z,x,7,z,CRYSTAL); b.p(x,4,z,EDGE)
    for x in range(0,X+1):
        for z in range(0,Z+1):
            out=min(x,X-x,z,Z-z)
            if out==0: b.p(x,4,z,HOLO if (x if z in(0,Z) else z)%4 else EDGE)
            elif out==2 and (k:=(x+z)%4)!=0:
                if k==1: b.p(x,7,z,VINE); b.p(x,6,z,VINE)
                elif k==2: spikes(b,x,4,z,2+(x//4+z//4)%2)
                else: b.p(x,7,z,VINE)
    # the house: wider than all below it, with light under its edge. One floor is glass from corner to corner, the
    # next a plate with a slim row of windows, and pipes climb one side
    b.box(1,8,1,X-1,T-1,Z-1,FR)
    for n,s in enumerate(sides(b,1,X-1,1,Z-1)):
        for u in(0,s.n-1): s.box(u,u,8,T-1,0,0,EDGE)
        for f in range(2,floors):
            y=4*f; s.box(1,s.n-2,y,y,1,1,WALL)
            if f%2==0: pane(s,1,s.n-2,y+1,y+2); s.box(1,s.n-2,y+3,y+3,0,1,EDGE)
            else: s.box(1,s.n-2,y+1,y+1,1,1,WALL); s.box(1,s.n-2,y+3,y+3,1,1,WALL); pane(s,1,s.n-2,y+2,y+2)
        if n in(1,2): bay(s,'slot',*((1,3) if n==1 else (s.n-3,s.n-2)),8,T)
    b.box(0,8,0,X,8,Z,FR); band(b,0,X,0,Z,8,PINK)
    b.box(0,T,0,X,T,Z,FR); band(b,0,X,0,Z,T,WALL); band(b,0,X,0,Z,T+1,WALL); b.box(1,T+1,1,X-1,T+1,Z-1,None); band(b,0,X,0,Z,T+2,sl(EDGE))
    crystal(b,X-2,T+2,Z-2,2); b.p(X-2,T+1,Z-2,EDGE)
    spikes(b,2,T+1,Z-2,4,3,2,2); unit(b,X-3,T+1,2); tank(b,2,T+1,2)
    return b

# ---- the fins: a wide low hall with crystals growing out of the light between the fins on its roof
def hall(floors=2,bays=4,deep=3):
    b=B(); N=5; X=N*bays; Z=4*deep-1; T=4*floors; paved(b,X,Z+1)
    kinds={'south':('glass','plate','glass','vine'),'north':('plate','slot','vine','low'),'east':('low','plate','slot'),'west':('plate','slot','low')}
    body(b,0,X,1,Z,0,T,lambda way,i,last:kinds[way][i%len(kinds[way])],(N,0))
    F,K,R,L=sides(b,0,X,1,Z); F.box(6,9,0,3,0,1,None); F.box(6,9,0,3,-1,-1,SIGN)
    F.box(6,9,3,3,0,1,GOLD); F.box(6,6,0,2,0,0,LIME); F.box(9,9,0,2,0,0,LIME); door(F,7,0,GOLD); door(F,8,0,GOLD,right=True)
    for s in(F,K): [s.box(u,u,0,T,1,1,EDGE) for u in range(0,X+1,N)]
    b.box(0,T,0,X,T,Z+1,EDGE); b.box(1,T,0,X-1,T,Z+1,PINK)
    for i in range(bays+1):
        x=N*i
        for z in range(Z+2):
            h={0:2,Z-1:4,Z:5,Z+1:7}.get(z,3); b.box(x,T,z,x,T+h-1,z,WALL); b.p(x,T+h,z,EDGE)
        for z in(0,Z+1): b.box(x,T,z,x,T+{0:2,Z+1:7}[z],z,EDGE); b.p(x,T+{0:2,Z+1:7}[z],z,LIT)
    for i in range(bays):  # one big clump to a bay, by turns nearer the street, and small ones coming up
        for j,z in enumerate((2,6,10)):
            if (i+j)%2: spikes(b,N*i+2,T+1,z,*((6,4,3,2),(5,2,3,4))[i//2%2])
            else: spikes(b,N*i+3-i%2,T+1,z,2,1)
    return b
