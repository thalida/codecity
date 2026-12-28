"""small.py : what stands on small plots: a pod, a roof garden under a glass slope, a round-topped house, a house
beside a tall blade, a hanging garden, and a hall under a row of fins. Each has one line of light."""
from nkit import *
from p4 import pane,WIN,WHITE
DOOR='warped_door'
def sides(b,x0,x1,z0,z1): return Side(b,'south',z1,x0,x1),Side(b,'north',z0,x0,x1),Side(b,'east',x1,z0,z1),Side(b,'west',x0,z0,z1)
def door(s,u,o,over=EDGE,leaf=DOOR,right=False):
    """One leaf in the wall o out, the way in front of it open."""
    for y,half in((0,'lower'),(1,'upper')): s.p(u,y,o,f'{leaf}[facing=in,half={half},hinge={"right" if right else "left"}]')
    s.p(u,2,o,over); s.box(u,u,0,1,o-1,o-1,SIGN)
def paved(b,x1,z1): b.box(0,-1,0,x1,-1,z1,BASE)
def fan(b,x,y,z): b.box(x,y,z,x+1,y,z+1,BOX); b.box(x,y+1,z,x+1,y+1,z+1,td('iron','north','bottom','false'))
def vines(s,us,y,long=2):
    """Glowing vines hanging in front of the wall from the ledge over them, the first ones longest."""
    for i,u in enumerate(us): s.box(u,u,y-max(0,long-1-i),y,1,1,VINE)
def storey(s,us,y,bays,plain=()):
    """One floor of a side or back: the file's color between dark posts, with one window in some of its bays."""
    s.box(0,s.n-1,y,y+2,0,0,WALL); s.box(0,s.n-1,y+3,y+3,0,0,EDGE)
    for u in us: s.box(u,u,y,y+3,0,0,EDGE)
    for i,(a,z) in enumerate(bays):
        if i not in plain: pane(s,a,z,y+1,y+2)

# ---- the pod: eight-sided, with dark ribs that meet over a dome, and a crystal growing out of the top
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
    for f in range(floors):
        for y in(0,1,2): layer(4*f+y,4,2,WALL)
        layer(4*f+3,4,2,EDGE)
    for i,s in enumerate(sides(b,0,8,0,8)):
        for f in range(floors):
            if i or f: pane(s,3,5,4*f+1,4*f+2)
    F=Side(b,'south',8,0,8); door(F,4,0)
    layer(T,4,2,PINK)
    for y,r,cut in((T+1,3,1),(T+2,3,2),(T+3,2,1)): layer(y,r,cut,WALL,WALL,WALL)
    for x,z,edge,corner in ring(4,2):
        if edge: b.p(m+x,T+1,m+z,sl(EDGE)) if (m+x,T+1,m+z) not in b.d else None
    layer(T+4,1,1,EDGE,EDGE,CRYSTAL); b.p(m,T+5,m,CRYSTAL); b.p(m,T+6,m,TIP)
    for x,z in((1,0),(0,-1)): b.p(m+x,T+5,m+z,TIP)
    return b

# ---- the glass slope: a shop whose whole roof is a garden under glass that leans back from the street
def slope(floors=2,bays=3):
    b=B(); X=4*bays; T=4*floors; Z=7; paved(b,X,Z+1); b.box(1,0,1,X-1,T,Z-1,FR)
    F,K,R,L=sides(b,0,X,0,Z)
    for f in range(floors):
        y=4*f
        for s in(R,L): storey(s,(0,s.n-1),y,[(3,4)])
        storey(K,range(0,X+1,4),y,[(4*i+1,4*i+3) for i in range(bays)],(bays-1,))
        F.box(0,X,y,y+2,0,0,WALL); F.box(0,X,y+3,y+3,0,0,EDGE)
        for u in range(0,X+1,4): F.box(u,u,y,y+3,0,0,EDGE)
        for i in range(bays):
            u=4*i+1
            if f==0 and i==0: continue
            if f==0: pane(F,u,u+2,1 if i%2 else 0,2)
            elif i%2==0: pane(F,u,u+2,y+1,y+2)
            else: F.p(u+1,y+1,0,WIN); pane(F,u+1,u+1,y+1,y+2)
        if f: F.box(0,X,y+3,y+3,1,1,sl('smooth_stone','top'))
    door(F,2,0)
    F.box(0,X,3,3,1,1,WALL); vines(F,(4,1),2)
    # the garden: glass in steps, a dark rib over every pier, the file's color closing both ends
    [s.box(0,s.n-1,T,T,0,0,EDGE) for s in(R,L)]; F.box(0,X,T,T,0,0,LIT); H=5
    for i in range(H+1):
        y=T+1+i; z=Z-1-i
        for x in range(X+1):
            rib=x%4==0; end=x in(0,X)
            if end and i: b.box(x,T+1,z,x,y-1,z,WALL)
            b.p(x,y,z,EDGE if rib else WIN if i<H else EDGE); b.p(x,y+1,z,st(EDGE,'north')) if rib and i<H else None
            if not rib and i<H:  # right behind the glass, where you still see what grows
                b.p(x,y,z-1,(CRYSTAL,'light[level=15]',VINE)[(x+i)%4%3]); b.p(x,y,z-2,WHITE) if z>2 else None
    b.box(1,T,0,X-1,T+H+1,0,WALL); b.box(1,T+1,1,X-1,T+1,Z-3,FR)
    for x in range(0,X+1): b.p(x,T+H+1,0,EDGE); b.p(x,T+H+1,1,EDGE); b.p(x,T+H+2,1,sl(EDGE)); b.p(x,T+H+2,0,sl(EDGE))
    for y in range(T,T+H+1):
        for x in range(0,X+1,4): b.p(x,y,0,EDGE)
    return b

# ---- the round top: a dark frame that bends over the whole front, a line of light under the bend
def rounded(floors=5,bays=4,deep=3):
    b=B(); X=4*bays; Z=4*deep; T=4*floors; W=Z-1; paved(b,X,Z)
    top=lambda x:T+min(3,min(x,X-x))  # the highest full block of the frame over each column
    F,K,R,L=sides(b,0,X,0,W); b.box(1,0,1,X-1,T+1,W-1,FR)
    for f in range(floors):
        y=4*f
        for s in(R,L): storey(s,range(0,s.n+1,4) if s is L else [s.n-1-u for u in range(0,s.n,4)],y,[])
        for i in range(deep):
            for s in(R,L):
                a=sorted(u for u in range(s.n) if s.at(u,0,0)[2]-4*i==2); pane(s,a[0],a[0],y+1,y+2) if (i+f)%2==0 else None
        storey(K,range(0,X+1,4),y,[(4*i+1,4*i+3) for i in range(bays)],[i for i in range(bays) if (i+f)%2])
        F.box(1,X-1,y,y+2,0,0,WALL); F.box(1,X-1,y+3,y+3,0,0,EDGE)
        for i in range(bays):
            u=4*i+1
            if f==0:
                if i: pane(F,u,u+2,0,2); F.box(u,u+2,0,0,0,0,WALL)
            elif f%3==1:  # a balcony along the floor, one room open to it
                pane(F,u,u+2,y,y+2) if i%2==0 else None
            elif f%3==2: i%2 and (pane(F,u,u+2,y+1,y+2),F.box(u,u+2,y+3,y+3,1,1,sl(EDGE)))
            else: pane(F,u,u+2,y+1,y+2); F.box(u,u+2,y+3,y+3,1,1,sl(EDGE))
            if i: F.box(u-1,u-1,y,y+2,0,0,EDGE if f==0 else WALL)
        if f%3==1: F.box(1,X-1,y-1,y-1,1,1,EDGE); F.box(1,X-1,y,y,1,1,'iron_bars[east=true,west=true]')
    door(F,2,0); F.box(1,X-1,3,3,1,1,WALL); vines(F,(X-1,X-2),2)
    # the roof bends over the same way all the way back, in the file's color between dark ribs
    for x in range(X+1):
        h=top(x)
        for z in range(Z+1):
            rib=z%4==0
            for y in range(T,h+1):
                if y==h: b.p(x,y,z,EDGE if rib or x in(0,X) else WALL)
                elif z in(0,W): b.p(x,y,z,WALL)
            if min(x,X-x)<3: b.p(x,h+1,z,st(EDGE,'east' if x<X/2 else 'west'))
    b.box(0,0,Z,0,T,Z,EDGE); b.box(X,0,Z,X,T,Z,EDGE)
    for x in range(1,X): b.p(x,top(x)-1,Z,PINK)
    # one wide window: two with a post between them look like eyes under the arch
    b.box(3,T,W,X-3,T+1,W,WIN); b.box(3,T,W-1,X-3,T+1,W-1,'light[level=15]')
    return b

# ---- the blade: a slim house leaning on one tall fin, a line of light down the slot between them to the door
def blade(floors=5,bays=2,deep=3):
    b=B(); X=5+3*bays; Z=4*deep-1; T=4*floors; paved(b,X,Z+1); body=X-3  # the body's last column, then the slot and the fin
    b.box(1,0,1,X-1,T,Z-2,FR)
    F,K,R,L=sides(b,0,X,0,Z)
    b.box(body+1,0,Z-1,X-1,T,Z-1,EDGE)
    for f in range(floors):
        y=4*f; k=f%3
        storey(L,(0,L.n-1),y,[(4*i+2,4*i+2+(i+f)%2) for i in range(deep-1)],())
        storey(K,(0,K.n-1),y,[(2,3)]+[(4+3*i,5+3*i) for i in range(bays)])
        F.box(0,body,y,y+2,0,0,WALL); F.box(0,body,y+3,y+3,0,1,EDGE)
        for y2 in range(y,y+3): b.p(0,y2,Z,None); b.p(0,y2,Z-1,EDGE)
        if f==0: pane(F,1,body-1,1,2); F.box(1,body-1,0,0,0,0,WALL); F.box(0,body,3,3,1,1,WALL)
        elif k==1: F.box(1,body,y,y,1,1,WALL); pane(F,1,body-1,y+1,y+2)
        elif k==2: F.box(1,body,y,y,1,1,'iron_bars[east=true,west=true]'); pane(F,1,body-1,y,y+2)
        else: pane(F,1,body-1,y+1,y+1)
    F.box(0,body,T-1,T-1,0,1,EDGE); F.box(0,body,T,T,0,0,WALL); F.box(0,body,T,T,1,1,sl(EDGE))
    for s in(K,L): s.box(0,s.n-1,T,T,0,0,EDGE)
    b.p(0,T,Z,None)
    b.box(1,T,1,body,T,Z-1,WALL)
    # the fin: thin, as deep as the house, cut off at a slant behind
    H=6
    for z in range(Z+2):
        top=T+{Z-1:3,Z:5,Z+1:H}.get(z,1)
        b.box(X,0,z,X,top,z,WALL); b.p(X,top,z,EDGE)
        if T+1<top<T+H: b.p(X,top+1,z,st(EDGE,'south'))
    for f in range(floors): b.box(X,4*f+3,0,X,4*f+3,Z-2,EDGE)
    for f in range(1,floors): R.p(R.n-3,4*f+1,0,WIN); R.p(R.n-3,4*f+2,0,WIN); [b.p(X-1,4*f+q,2,'light[level=15]') for q in(1,2)]
    S=Side(b,'south',Z-1,0,X); door(S,body+1,0,right=True); S.box(body+1,X-1,3,3,1,2,WALL)
    S.box(body+1,body+1,4,T+2,0,0,LIT); S.box(body+2,body+2,4,T+2,0,0,EDGE); S.box(body+1,X-1,T+3,T+3,0,0,EDGE); S.box(body+1,X-1,T+1,T+3,-1,-1,EDGE)
    fan(b,2,T+1,2); vines(F,(1,),2)
    return b

# ---- the hanging garden: a low shop, a slimmer house on one end of it, and beside that a garden under a sheet of hologram
def garden(floors=5,bays=3,deep=2):
    b=B(); X=4*(bays+1); Z=4+4*deep; T=4*floors; G=4  # the garden's columns end where the house begins
    paved(b,X,Z); b.box(1,0,1,X-1,3,Z-2,FR)
    F,K,R,L=sides(b,0,X,0,Z-1)
    for s in(R,L): storey(s,[0,s.n-1],0,[(4*i+2,4*i+3) for i in range(deep)])
    storey(K,range(0,X+1,4),0,[(4*i+1,4*i+3) for i in range(bays)],(0,2))
    F.box(0,X,0,2,0,0,WALL); F.box(0,X,3,3,0,0,EDGE)
    for u in range(0,X+1,4): F.box(u,u,0,3,0,0,EDGE)
    pane(F,1,3,1,2); door(F,6,0)
    for i in range(2,bays+1): pane(F,4*i+1,4*i+3,0 if i%2 else 1,2)
    F.box(0,X,3,3,1,1,WALL); vines(F,(0,1),2)  # the deck's edge, over the pavement
    # the house, back from the edge
    z1=Z-2; b.box(G+1,4,1,X-1,T,z1-1,FR); F,K,R,L=sides(b,G,X,0,z1); top=Side(b,'south',z1,G,X)
    for f in range(1,floors):
        y=4*f; k=f%3
        for s in(R,L): storey(s,[0,s.n-1],y,[(4*i+2-(s is R),4*i+3-(s is R)) for i in range(deep)],[(f+(s is R))%2])
        storey(K,range(0,K.n,4),y,[(4*i+1,4*i+3) for i in range(bays)],[(f+1)%2])
        F.box(1,F.n-2,y,y+2,0,0,WALL); F.box(0,F.n-1,y+3,y+3,0,0,EDGE)
        for u in(0,F.n-1): F.box(u,u,y,y+3,0,0,EDGE)
        for i in range(bays):
            u=4*i+1
            if k==1: pane(F,u,u+2,y+1,y+2)
            elif k==2: pane(F,u,u+2,y+1,y+2) if i%2 else F.box(u,u+2,y,y+2,1,1,WALL)
            elif i%2==0: pane(F,u,u+2,y,y+2)
        if k==1: F.box(0,F.n-1,y+3,y+3,1,1,sl('smooth_stone','top'))
        if k==0: F.box(0,F.n-1,y,y,1,1,'iron_bars[east=true,west=true]') if f>1 else None; F.box(0,F.n-1,y-1,y-1,1,1,EDGE)
    for s in(F,K,R,L): s.box(0,s.n-1,T,T,0,0,PINK if s is F else WALL); s.box(0,s.n-1,T+1,T+1,0,0,sl(EDGE))
    b.box(G+1,T,1,X-1,T,z1-1,WALL)
    fan(b,X-3,T+1,3); b.box(G+1,T+1,1,X-1,T+1,1,None)
    # the garden: crystals and glowing vines between two posts, a sheet of hologram over them
    b.box(1,3,1,G-1,3,Z-1,FR)
    for z in range(0,Z+1): b.p(0,4,z,'iron_bars[north=true,south=true]')
    for x in range(0,G): b.p(x,4,Z,'iron_bars[east=true,west=true]'); b.p(x,4,0,'iron_bars[east=true,west=true]')
    for z in(1,Z-1): b.box(0,4,z,0,7,z,EDGE)
    for x in range(0,G): b.p(x,7,Z-1,EDGE); b.p(x,7,1,EDGE)
    for z in range(1,Z): b.p(0,7,z,EDGE) if z<Z-1 else None
    b.box(1,7,2,G-1,7,Z-2,HOLO)
    for z in range(3,Z-1):
        k=z%4
        if k==0: b.p(1,4,z,CRYSTAL); b.p(1,5,z,CRYSTAL); b.p(1,6,z,TIP); b.p(2,4,z,CRYSTAL); b.p(2,5,z,TIP)
        elif k==1: b.p(1,4,z,TIP); b.p(3,6,z,VINE); b.p(3,5,z,VINE)
        elif k==2: b.p(2,4,z,'azalea'); b.p(1,6,z,VINE)
    return b

# ---- the fins: a wide low hall, every bay under a slanting fin with glass in its upright side
def hall(floors=2,bays=4,deep=3):
    b=B(); N=5; X=N*bays; Z=4*deep-1; T=4*floors; paved(b,X,Z+1); b.box(1,0,1,X-1,T,Z-1,FR)
    F,K,R,L=sides(b,0,X,0,Z)
    for f in range(floors):
        y=4*f
        for s in(R,L): storey(s,[0,s.n-1],y,[(4*i+1,4*i+2) for i in range(deep)],[(f+1)%2])
        storey(K,range(0,X+1,N),y,[(N*i+1,N*i+4) for i in range(bays)],range(f%2,bays,2))
        F.box(0,X,y,y+2,0,0,WALL); F.box(0,X,y+3,y+3,0,0,EDGE)
        for i in range(bays+1): F.box(N*i,N*i,y,y+3,0,1,EDGE)
        for i in range(bays):
            u=N*i+1
            if f==0:
                if i==1:
                    door(F,u+1,0); door(F,u+2,0,right=True)
                elif i%2: pane(F,u,u+3,0,2)
                else: pane(F,u,u+3,1,2)
            elif i%2==f%2: pane(F,u,u+3,y+1,y+2)
            else: F.box(u,u+3,y,y+2,1,1,WALL)
    F.box(0,X,T-1,T-1,1,1,EDGE)
    [s.box(0,s.n-1,T,T,0,0,EDGE) for s in(K,R,L)]; F.box(0,X,T,T,0,0,LIT)
    # each fin: straight up on its left with glass in it, and down to the right in the file's color
    for i in range(bays):
        x0=N*i; H=5
        for j in range(N):
            top=T+H-j
            for z in range(Z+1): b.box(x0+j,T+1,z,x0+j,max(T+1,top-1),z,WALL); b.p(x0+j,top,z,EDGE if z in(0,Z) or j==0 else WALL); 
            for z in range(Z+1): b.p(x0+j,top+1,z,st(EDGE,'west')) if j and z in(0,Z) else None
        for z in range(2,Z-1): b.box(x0,T+2,z,x0,T+3,z,WIN) if z%4 else None; b.box(x0+1,T+2,z,x0+1,T+3,z,'light[level=15]') if z%4 else None
    b.box(X,T+1,0,X,T+1,Z,EDGE)
    return b
