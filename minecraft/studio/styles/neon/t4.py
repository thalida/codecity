"""t4.py : three slim towers side by side at different heights: ribs in the file's color, tall glass between them, and one deep slot of light with a crystal in it running the full height between them."""
from p4 import *
def rack(b,x0,x1,z0,z1,h,ends,hall=(),skip=(),inner=()):
    """A slim tower: ribs in the file's color from its foot to its head on every open side, with a tall field of glass set back
    between each two, and a head that sticks out on brackets."""
    for s in shell(b,x0,x1,z0,z1,4,h,FR):
        if s.way in skip: continue
        n=s.n; out=0 if s.way in inner else 2; bays=max(1,(n-1)//6)
        ribs=[j*(n-1)//bays for j in range(bays+1)]
        stops=[4,*(y for y in hall if 4<y<h),h]  # the glass stops under a hall and starts again over it
        for q,top in zip(stops,stops[1:]):
            for u0,u1 in zip(ribs,ribs[1:]): s.tall(u0+1,u1-1,q,top,[y for y in ends if q<y<top])
        for u in ribs:
            s.box(u,u,4,h,0,out,WALL)
            if out: s.p(u,h-1,3,st(EDGE,'in','top')); s.p(u,4,3,st(EDGE,'in'))
    b.box(x0-1,h,z0-1,x1+1,h,z1+1,EDGE)
    for s in(Side(b,'south',z1+1,x0-1,x1+1),Side(b,'north',z0-1,x0-1,x1+1),Side(b,'east',x1+1,z0-1,z1+1),Side(b,'west',x0-1,z0-1,z1+1)):
        if s.way not in skip: s.box(0,s.n-1,h,h,1,1,WALL); [s.p(u,h+1,1,EDGE+'_wall') for u in range(0,s.n,2)]
    b.box(x0,h+1,z0,x1,h+1,z1,sl(EDGE))
G=5
def lounge(b,x0,x1,z0,z1,y,skip):
    """Two floors open into one lit hall behind tall glass, between two bands of color."""
    for s in(Side(b,'south',z1,x0,x1),Side(b,'north',z0,x0,x1),Side(b,'east',x1,z0,z1),Side(b,'west',x0,z0,z1)):
        if s.way in skip: continue
        s.box(0,s.n-1,y,y+7,1,3,None); pane(s,1,s.n-2,y+1,y+6)
        for u in(0,s.n-1): s.box(u,u,y,y+7,0,0,EDGE)
        for u in range(3,s.n-2,3): s.box(u,u,y+1,y+6,1,1,EDGE)
        for q in(y,y+7): s.box(0,s.n-1,q,q,0,0,FR); s.box(0,s.n-1,q,q,1,2,WALL)
def racks(f,ends,w=6,D=16,three=True):
    b=B(); h1,h2,h3=4*(f-(4 if three else 3)),4*f,4*(f-2); a=w-1; x2=a+G; x3=2*(a+G); X=x3+a if three else x2+a
    b.box(-2,-1,-2,X+2,-1,D+4,BASE)
    rack(b,0,a,2,D-3,h1,ends,(56,64) if three else (),inner=('east',)); rack(b,x2,x2+a,0,D,h2,ends,(24,32) if three else (28,36),inner=('east','west') if three else ('west',)); three and rack(b,x3,x3+a,3,D-1,h3,ends,(8,16),inner=('west',))
    lounge(b,x2,x2+a,0,D,24 if three else 28,('west','east') if three else ('west',))
    if three: lounge(b,0,a,2,D-3,56,('east',)); lounge(b,x3,x3+a,3,D-1,12-4,('west',))
    # the slots between the racks: a wall of light with one long crystal in front, seen from front and back
    for x0,h in((a+1,h1),(x2+a+1,h3))[:2 if three else 1]:
        for q in range(4,h): b.box(x0,q,4,x0+G-2,q,D-4,None)
        for S in(Side(b,'south',D-4,x0,x0+G-2),Side(b,'north',4,x0,x0+G-2)):
            S.box(0,3,4,h,0,0,PINK)
            S.box(0,3,4,4,0,1,EDGE)
            for q in range(5,h): S.box(1,2,q,q,1,1,CRYSTAL if q%4 else HOLO)
        b.box(x0,h,3,x0+G-2,h,D-3,FR); b.box(x0,h+1,3,x0+G-2,h+1,D-3,sl(EDGE))
    # ---- street floor: one glass hall under all three, deck above in the file's color
    F,K,R,L=shell(b,-1,X+1,-1,D+2,0,4,EDGE)
    b.box(-2,4,-2,X+2,4,D+3,FR)
    for s in(Side(b,'south',D+3,-2,X+2),Side(b,'north',-2,-2,X+2),Side(b,'east',X+2,-2,D+3),Side(b,'west',-2,-2,D+3)):
        s.box(0,s.n-1,4,4,0,0,WALL); s.box(1,s.n-2,4,4,-1,-1,PINK)
        for u in range(s.n): s.p(u,5,0,'iron_bars' if u%6 else EDGE+'_wall')
    m=F.n//2
    for s in(F,K,R,L):
        spans=[(1,m-6),(m+5,s.n-2)] if s is F else [(1,s.n-2)]  # beside the door the glass runs right up to its frame
        for u,z in[(u,min(u+4,e)) for a0,e in spans for u in range(a0,e-1,6)]:
            pane(s,u,z,1,3) if (u//6+(s is L)+(s is K))%2==0 else (s.vents(u,z,1),s.box(u,z,3,3,0,0,GOLD))
    wide_in(F,m,1,3,PINK,-1,1)
    M=Side(b,'south',D,x2,x2+a)
    M.jewel((M.n-1)/2,60 if three else 32,3)
    if not three: Side(b,'east',X,0,D).flag(2,h2-10,h2-2,WALL,LIME)
    # tops: crystals on every roof, a vent or two, and masts
    def vent(x,y,z): b.box(x-1,y,z-1,x+2,y+1,z+2,EDGE); b.box(x,y+1,z,x+1,y+1,z+1,'campfire[lit=true]')  # the fires are sunk in, so only smoke shows
    spikes(b,3,h1+1,10,5,3,4,2,3); spikes(b,x2+3,h2+1,9,4,2,3,3,2); vent(x2+a-2,h2+1,D-3)
    if three: spikes(b,x3+3,h3+1,12,4,3,2,2); vent(x3+a-2,h3+1,D-3)
    b.box(1,h1+1,4,4,h1+3,8,EDGE); b.box(1,h1+2,4,4,h1+2,8,PINK); b.box(1,h1+4,4,4,h1+4,8,sl(EDGE))
    for x,z,t in((a,D-6,9),(a,4,6)): b.box(x,h1+1,z,x,h1+t,z,'polished_deepslate_wall'); b.p(x,h1+t+1,z,TIP)
    c=x3+1
    if three: b.box(c,h3+1,5,c+4,h3+3,9,FR); pane(Side(b,'south',9,c,c+4),1,3,h3+1,h3+2); b.box(c,h3+4,5,c+4,h3+4,9,sl(EDGE))
    x=x2+a//2; b.box(x-1,h2+1,3,x+1,h2+4,5,EDGE); b.box(x,h2+5,4,x,h2+15,4,'polished_deepslate_wall'); b.p(x,h2+16,4,CRYSTAL); b.p(x,h2+17,4,TIP)
    for y in(h2+7,h2+11): [b.p(x+i,y,4+j,CRYSTAL) for i,j in((1,0),(-1,0),(0,1),(0,-1))]  # rings of crystal around the spire
    return b
