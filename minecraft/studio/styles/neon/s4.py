"""s.py : the vine wall. A dark block whose front is a crown of ribs rising to the middle, a crystal on each, and tall windows between them."""
from nkit import *
from br4 import shell,lit,room
from p4 import panelbay,ribs,pane
def crystalbay(s,u,y0,y1):
    """A dark slot with light behind a hologram, and one long crystal climbing it."""
    s.box(u,u+4,y0,y1-1,0,0,BK); s.box(u+1,u+3,y0,y1-1,0,0,HOLO); s.box(u+1,u+3,y0,y1-1,-1,-1,PINK)
    for y in range(y0,y1): s.p(u+2,y,1,CRYSTAL if y%4 or s.way=='north' else PINK)
def screen(f):
    b=B(); W=24; D=20; T=4*f; b.box(-1,-1,-1,W+1,-1,D+4,BASE)
    F,K,R,L=shell(b,0,W,0,D,0,f,FR)
    for s in(F,K,R,L): s.box(0,s.n-1,0,0,0,0,EDGE); s.box(0,s.n-1,T+1,T+1,0,0,EDGE); s.box(-1,s.n,T,T,1,1,GOLD if s is not F else FR); s.box(-1,s.n,T+1,T+1,1,1,sl(EDGE))
    for s in(K,R,L):
        for u in(0,s.n-1): s.box(u,u,1,T,0,1,EDGE)
    # ---- the front: mirrored left and right. Ribs rise to the middle, a crystal on each, with glass all the way up between
    # them, and the big jewel sits over the widest window. Crystal is set into the two ribs beside it
    y0=8; F.box(1,W-1,y0-1,y0-1,1,3,EDGE)
    ribs_at=((1,-5),(5,-1),(7,2),(9,7),(15,7),(17,2),(19,-1),(23,-5))  # where, and how far over the roof
    for (l,a),(r,c) in zip(ribs_at,ribs_at[1:]):
        over=T+min(a,c)-1; top=over//4*4 if r-l<6 else T-4
        F.box(l,r,y0,over,0,2,FR); F.box(l+1,r-1,top,over,3,3,WALL); F.tall(l+1,r-1,y0,top,(20,),3); F.box(l+1,r-1,over+1,over+1,0,3,sl(EDGE))
    for u,over in ribs_at:
        big=over==7; F.box(u,u,y0-1,T+over,0,4,WALL); F.p(u,y0-2,4,st(EDGE,'in','top')); F.box(u,u,T+over+1,T+over+1,1,4,EDGE)
        for y in range(y0,T+over) if big else (): F.p(u,y,4,CRYSTAL if y%4 else PINK)
        tall=5 if big else 2; F.box(u,u,T+over+2,T+over+1+tall,3,3,CRYSTAL); F.p(u,T+over+2+tall,3,TIP); F.p(u,T+over+2,2,TIP); F.p(u,T+over+2,4,TIP)
    F.jewel(12,T+2,5)
    # ---- street: a wide lit way in between two glass shop fronts
    m=W//2; F.box(1,W-1,1,3,0,0,EDGE)
    for u0,u1,g,l in((2,m-4,'light_blue_stained_glass',LIT),(m+4,W-2,'orange_stained_glass',GOLD)):
        F.box(u0,u1,1,3,0,0,g); F.box(u0,u1,1,3,-1,-1,l)
        for u in range(u0+1,u1,3): F.box(u,u,1,2,-1,-1,'waxed_copper_bulb[lit=true]' if u%2 else 'lodestone')
        F.box(u0,u1,4,4,1,1,WALL); F.box(u0,u1,4,4,2,2,sl('smooth_stone'))
    F.box(m-2,m+2,1,4,0,1,EDGE); F.box(m-1,m+1,1,3,0,1,LIME); F.box(m,m,1,2,0,1,None); F.p(m,1,-1,'warped_door[facing=in,half=lower]'); F.p(m,2,-1,'warped_door[facing=in,half=upper]'); F.p(m,3,-1,EDGE); F.p(m,0,1,EDGE); F.box(m-1,m+1,0,0,2,2,st(EDGE,'in')); F.box(m-3,m+3,5,5,0,3,FR); way_in(F,m,1,3,'glass',-1)
    # ---- sides and back: rooms, ducts, fans, and a zigzag stair down the back
    
    # street level: shutters and lit shop windows by turns, each under its own awning
    for s in(R,L):
        N=(s.n-3)//6
        for j in range(N):
            u=2+6*j
            pane(s,u,u+4,1,2)
            s.box(u,u+4,3,3,1,2,WALL)
        # above: a raised plate of color, then a bay of balconies in front of lit rooms, by turns to the back
        ribs(s,[1+6*j for j in range(1,N)],4,T-1)
        for j in range(N):
            u=2+6*j
            back=s.at(u,1,0)[2]//6 if s.at(u,1,0)[2]<=s.at(u+4,1,0)[2] else s.at(u+4,1,0)[2]//6
            if back!=2:
                crystals=back in(0,3); (crystalbay if crystals else panelbay)(s,u,4,T)
                for y in range(4,T,4):  # the same floor line as in the windows, all around the house
                    for l,r in(((u,u+1),(u+3,u+4)) if crystals else ((u,u+4),)): s.box(l,r,y,y,1,1 if crystals else 2,EDGE)
                continue
            for i in range(1,f): room(s,u,4*i,(3,0,1)[i%3])
    # the back: the same ribs, a slot of light with a crystal in the middle, and only a few slits in line
    low=f-2; TT=4*low  # it steps back two floors under the roof, onto a terrace
    U=Side(b,'north',6,0,W); b.box(-4,TT+1,-4,W+4,T+3,5,None); b.box(0,TT,0,W,TT,5,FR); U.box(0,W,TT+1,T-1,0,0,FR)
    for s,y0,y1 in((K,4,TT),(U,TT,T)):
        for (l,_),(r,_) in zip(ribs_at,ribs_at[1:]): s.tall(l+1,r-1,y0,y1)
        for u,_ in ribs_at: s.box(u,u,y0,y1-1,0,2 if s is K else 1,WALL); s.p(u,y1,1,EDGE)
    for u in(0,W): U.box(u,u,TT+1,T,0,1,EDGE)
    crystalbay(K,10,4,TT)
    U.box(-1,W+1,T,T,1,1,GOLD); U.box(-1,W+1,T+1,T+1,1,1,sl(EDGE)); U.box(0,W,T,T,0,0,FR); U.box(0,W,T+1,T+1,0,0,EDGE)
    # the terrace: an edge that is lit at the sides, a rail, and a garden of crystal
    for s in(K,Side(b,'east',W,0,5),Side(b,'west',0,0,5)):
        s.box(0 if s is K else -1,W if s is K else s.n,TT,TT,1,1,EDGE if s is K else GOLD)
        for u in range(s.n): s.p(u,TT+1,0,EDGE+'_wall' if u%6==0 or u==s.n-1 else 'iron_bars')
    for x in(4,W-4): spikes(b,x,TT+1,3,4,2,3,2,1)
    # ---- roof: the crown runs back as a ridge with crystals along it
    for z in range(7,D): b.box(9,T+1,z,15,T+3,z,WALL if z%4 else EDGE); b.box(10,T+4,z,14,T+4,z,EDGE)
    b.box(9,T+4,7,9,T+4,D-1,st(EDGE,'east')); b.box(15,T+4,7,15,T+4,D-1,st(EDGE,'west'))
    for z in range(8,D-1,4): b.box(12,T+5,z,12,T+6,z,CRYSTAL); b.p(12,T+7,z,TIP)
    for x in(4,20): spikes(b,x,T+2,12,4,2,3,1,2); b.box(x-1,T+1,11,x+1,T+1,13,EDGE)
    return b
