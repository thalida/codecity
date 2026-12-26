"""t4.py : the racks. Three server racks bolted together at different heights: dark steel cases, sliding drawers in the file's color, and one deep cooling slot of light running the full height between them."""
from p4 import *
def ledge(s,u0,u1,y,k):
    """A service balcony out past the posts: rail, lit door, a cooler on it and a green awning over it."""
    s.box(u0,u1,y,y,1,3,sl('smooth_stone','top')); s.box(u0,u1,y+1,y+1,3,3,'iron_bars')
    s.box(u0,u1,y+3,y+3,1,3,sl('waxed_oxidized_cut_copper')); m=(u0+u1)//2
    s.box(m,m+1,y+1,y+2,0,0,WIN); s.box(m,m+1,y+1,y+2,-1,-1,SHINE); s.box(m,m+1,y+1,y+2,-2,-2,WHITE)
    s.p(u0,y+1,1,'smooth_stone'); s.p(u0,y+1,2,td('iron','out','bottom','true')); s.p(u1,y+1,1,'potted_azalea_bush')
def drawer(s,u,y,w,k,deep=True):
    """One floor of a rack: a drawer pulled out, a shut one with its row of lamps, or an open bay glowing."""
    k%=4
    if k==0: s.box(u,u+w-1,y,y+3,1,2,WALL); s.box(u,u+w-1,y+3,y+3,1,2,EDGE); s.box(u+1,u+w-2,y+1,y+1,3,3,td('iron','out','bottom','true'))
    elif k==1:
        s.box(u,u+w-1,y+3,y+3,0,1,EDGE)
        for i in range(w): s.box(u+i,u+i,y+1,y+1,0,0,GOLD if i%2 else BK); s.p(u+i,y,1,td('iron','out','bottom','true')) if i%2==0 else None
    elif k==2: s.box(u,u+w-1,y+3,y+3,0,1,EDGE); pane(s,u,u+w-1,y,y+2)
    elif deep: s.box(u,u+w-1,y+3,y+3,0,1,EDGE); ledge(s,u,u+w-1,y,k)
    else: s.box(u,u+w-1,y,y+3,1,1,WALL); s.box(u,u+w-1,y+3,y+3,1,1,EDGE)
def rack(b,x0,x1,z0,z1,h,seed,skip=(),inner=()):
    """A case with steel posts at its corners and a drawer on every floor of each open side."""
    S=shell(b,x0,x1,z0,z1,4,h,FR)
    for s in S:
        if s.way in skip: continue
        n=s.n; o=0 if s.way in inner else 2; s.box(0,0,4,h,0,o,EDGE); s.box(n-1,n-1,4,h,0,o,EDGE)
        bays=max(1,(n-1)//8); 
        for q in range(4,h,4):
            for j in range(bays):
                a=1+j*(n-1)//bays; z=(j+1)*(n-1)//bays-1; k=((q//4)*(1 if j%2==0 else 3)+seed+j+{'south':0,'north':1,'east':2,'west':3}[s.way])%4; k=2 if q==4 and k in(0,3) and s.way not in inner else k; drawer(s,a,q,z-a+1,3 if k==0 and s.way in inner else k,s.way not in inner)  # nothing sticks out over the deck's own rail
                if j: s.box(a-1,a-1,q,q+3,0,o,EDGE)
    b.box(x0-1,h,z0-1,x1+1,h,z1+1,EDGE)
    for s in(Side(b,'south',z1+1,x0-1,x1+1),Side(b,'north',z0-1,x0-1,x1+1),Side(b,'east',x1+1,z0-1,z1+1),Side(b,'west',x0-1,z0-1,z1+1)): 
        if s.way not in skip: s.box(0,s.n-1,h,h,1,1,WALL)
    b.box(x0,h+1,z0,x1,h+1,z1,sl(EDGE))
G=5
def lounge(b,x0,x1,z0,z1,y,skip):
    """Two floors of the rack open into one lit hall behind tall glass, between two bands of color."""
    for s in(Side(b,'south',z1,x0,x1),Side(b,'north',z0,x0,x1),Side(b,'east',x1,z0,z1),Side(b,'west',x0,z0,z1)):
        if s.way in skip: continue
        s.box(0,s.n-1,y,y+7,1,3,None); pane(s,1,s.n-2,y+1,y+6)
        for u in(0,s.n-1): s.box(u,u,y,y+7,0,0,EDGE)
        for u in range(3,s.n-2,3): s.box(u,u,y+1,y+6,1,1,EDGE)
        for q in(y,y+7): s.box(0,s.n-1,q,q,0,0,FR); s.box(0,s.n-1,q,q,1,2,WALL)
def racks(f,w=9,D=16,three=True):
    b=B(); h1,h2,h3=4*(f-4),4*f,4*(f-2); a=w-1; x2=a+G; x3=2*(a+G); X=x3+a if three else x2+a
    b.box(-2,-1,-2,X+2,-1,D+4,BASE)
    rack(b,0,a,2,D-3,h1,0,inner=('east',)); rack(b,x2,x2+a,0,D,h2,1,inner=('east','west') if three else ('west',)); three and rack(b,x3,x3+a,3,D-1,h3,2,inner=('west',))
    lounge(b,x2,x2+a,0,D,24,('west','east') if three else ('west',))
    if three: lounge(b,0,a,2,D-3,48,('east',)); lounge(b,x3,x3+a,3,D-1,12-4,('west',))
    # the slots between the racks: a wall of light with pipes in front, seen from front and back
    for x0,h in((a+1,h1),(x2+a+1,h3))[:2 if three else 1]:
        for q in range(4,h): b.box(x0,q,4,x0+G-2,q,D-4,None)
        for S in(Side(b,'south',D-4,x0,x0+G-2),Side(b,'north',4,x0,x0+G-2)):
            S.box(0,3,4,h,0,0,PINK)
            S.box(0,3,4,4,0,1,EDGE); S.p(1,5,1,PIPE)
            for q in range(5,h): S.at(1,q,1) in b.d or S.p(1,q,1,'waxed_lightning_rod[facing=up]')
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
    # ---- the crown: two brackets of light, open like the start and end of a block of code
    M=Side(b,'south',D,x2,x2+a); n=M.n; h=14; y0=h2-6
    for u,d in((0,1),(n-1,-1)):
        for o in(3,4):
            v=PINK if o==4 else WALL
            M.box(u,u,y0,y0+h,o,o,v)
            for y in(y0,y0+h): M.box(min(u,u+d),max(u,u+d),y,y,o,o,v)
    Side(b,'east',X,3 if three else 0,D-1 if three else D).flag(2,(h3 if three else h2)-10,(h3 if three else h2)-2,WALL,LIME)
    # tops: machines standing on every roof, then tanks and masts
    def fan(x,y,z):
        b.box(x,y,z,x+3,y+1,z+3,BOX); b.box(x+1,y+1,z+1,x+2,y+1,z+2,BK); b.box(x+1,y+2,z+1,x+2,y+2,z+2,'iron_trapdoor[facing=north,half=bottom,open=false]')
    def vent(x,y,z): b.box(x,y,z,x+1,y+1,z+1,EDGE); b.box(x,y+2,z,x+1,y+2,z+1,'campfire[lit=true]')
    fan(1,h1+1,9); fan(x2+1,h2+1,8); vent(x2+a-2,h2+1,9)
    if three: fan(x3+2,h3+1,10); vent(x3+a-1,h3+1,5)
    b.box(1,h1+1,4,4,h1+3,8,'waxed_cut_copper'); b.box(1,h1+4,4,4,h1+4,8,sl(EDGE)); b.box(1,h1+3,4,4,h1+3,8,WHITE)
    for x,z,t in((6,D-6,9),(6,4,6)): b.box(x,h1+1,z,x,h1+t,z,'polished_deepslate_wall'); b.p(x,h1+t+1,z,'waxed_lightning_rod[facing=up]')
    c=x3+1
    if three: b.box(c,h3+1,5,c+4,h3+3,9,FR); pane(Side(b,'south',9,c,c+4),1,3,h3+1,h3+2); b.box(c,h3+4,5,c+4,h3+4,9,sl(EDGE))
    x=x2+a//2; b.box(x-1,h2+1,3,x+1,h2+4,5,EDGE); b.box(x,h2+5,4,x,h2+15,4,'polished_deepslate_wall'); b.p(x,h2+16,4,'redstone_block'); b.p(x,h2+17,4,'waxed_lightning_rod[facing=up]')
    return b
if __name__=='__main__': write(racks(12,7,14,False),'tw12'); write(racks(20,7),'tw20')
