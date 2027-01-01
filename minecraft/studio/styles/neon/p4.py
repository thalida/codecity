"""p4.py : the crystal works, from its masses up. A low dark works floor pushed forward, a hall of raised panels and glowing glass bays under the fins of a heat sink, a taller tower with a lit corner, and two stacks standing from the ground."""
from nkit import *
WIN='cyan_stained_glass'; BAY=6; SHINE='light[level=15]'; WHITE='white_concrete'
def pane(s,u0,u1,y0,y1,o=0):
    """Glass in the file's color over a white wall with hidden light between, so the color stays true."""
    s.box(u0,u1,y0,y1,o,o,WIN); s.box(u0,u1,y0,y1,o-1,o-1,SHINE); s.box(u0,u1,y0,y1,o-2,o-2,WHITE)
def shell(b,x0,x1,z0,z1,y0,y1,w):
    b.box(x0,y0,z0,x1,y1,z1,w); b.box(x0+1,y0+1,z0+1,x1-1,y1-1,z1-1,None)
    for q in range(4,y1,4):
        if q>y0: b.box(x0+1,q,z0+1,x1-1,q,z1-1,FR)
    for q in range(max(4,y0),y1+1,4):
        for x in range(x0+3,x1-1,5):
            for z in range(z0+3,z1-1,5): b.p(x,q,z,LIT)
    return [Side(b,'south',z1,x0,x1),Side(b,'north',z0,x0,x1),Side(b,'east',x1,z0,z1),Side(b,'west',x0,z0,z1)]
def glowbay(s,u,y0,y1,w=5):
    """Lit glass in the file's color, floor by floor, with a room dark here and there."""
    for q in range(y0,y1,4):
        s.box(u,u+w-1,q,q,0,1,EDGE)
        for i in range(w):
            off=(q//4*3+i//2*2+u)%7==0
            for y in(1,2,3): s.p(u+i,q+y,0,DARK if off else WIN); s.p(u+i,q+y,-1,BK if off else SHINE); s.p(u+i,q+y,-2,BK if off else WHITE)
        s.box(u,u+w-1,q+3,q+3,1,1,td('iron','out','top','false'))
def panelbay(s,u,y0,y1,w=5):
    """One calm raised plate of the file's color, lit from behind along its foot."""
    s.box(u,u+w-1,y0,y1-1,1,1,FR); s.box(u,u+w-1,y0+1,y1-1,2,2,WALL); s.box(u,u+w-1,y0,y0,1,1,GOLD)
    if w>=5 and y1-y0>8:  # a tall one is two plates, status lights in the seam between them
        m=u+w//2; s.box(m,m,y0+1,y1-1,2,2,None)
        for y in range(y0+1,y1): s.p(m,y,1,LIT if y%4==2 else BK)
    elif y1-y0>8:  # a slim one gets a grille on every floor
        for y in range(y0+2,y1,4): s.box(u+1,u+w-2,y,y,3,3,td('iron','out','bottom','true'))
    elif w>=5 and y1-y0>4: s.box(u+1,u+w-2,y0+2,y0+2,3,3,td('iron','out','bottom','true'))
def slotbay(s,u,y0,y1,w=5):
    """A dark slot with pipes climbing it past lit grates."""
    s.box(u,u+w-1,y0,y1-1,0,0,BK)
    for i,v in((0,'waxed_exposed_cut_copper'),(1,'waxed_exposed_cut_copper'),(w-1,'waxed_lightning_rod[facing=up]')): s.box(u+i,u+i,y0,y1-1,1,1,v)
    for q in range(y0,y1,4):
        s.p(u+w-1,q+1,1,PIPE); s.box(u,u+1,q+2,q+2,2,2,td('iron','out','bottom','true'))
        s.box(u+2,u+w-2,q+1,q+2,0,0,'waxed_exposed_copper_grate'); s.box(u+2,u+w-2,q+1,q+2,-1,-1,GOLD)
def ribs(s,us,y0,y1,o=2):
    for u in us: s.box(u,u,y0,y1,1,o,EDGE)
def stack(b,x,z,top,w=3):
    """Three wide, from the ground up past the roof, banded, with a lit collar and smoke."""
    b.box(x-1,0,z-1,x+w,0,z+w,EDGE); b.box(x-1,1,z-1,x+w,1,z+w,sl(EDGE))
    for i in(0,w-1):
        for a,c in((x+i,z-1),(x+i,z+w),(x-1,z+i),(x+w,z+i)): b.box(a,1,c,a,3,c,EDGE)
    b.box(x+1,1,z+w,x+1,2,z+w,'orange_stained_glass'); b.box(x+w,1,z+1,x+w,2,z+1,'orange_stained_glass')
    b.box(x,1,z,x+w-1,3,z+w-1,GOLD)
    for y in range(4,top): b.box(x,y,z,x+w-1,y,z+w-1,'waxed_cut_copper' if y%8<5 else 'white_concrete')
    b.box(x-1,top-4,z-1,x+w,top-4,z+w,sl('smooth_stone','top')); b.box(x,top-4,z,x+w-1,top-4,z+w-1,'waxed_cut_copper'); b.box(x,top-3,z,x+w-1,top-3,z+w-1,GOLD)
    b.box(x,top,z,x+w-1,top,z+w-1,sl(EDGE)); b.p(x+1,top,z+1,None)
    if w<3: b.box(x-1,top-1,z-1,x+w,top-1,z+w,EDGE); b.box(x,top-1,z,x+w-1,top-1,z+w-1,'waxed_cut_copper')  # too slim to hide the fire by itself
    b.p(x+1,top-1,z+1,'campfire[lit=true]')
def annex(b,D,deep,top):
    F,K,R,L=shell(b,0,BAY,0,D,4,top,FR)
    for s in(F,K,L):
        ribs(s,range(0,s.n,BAY),4,top); s.box(-1 if s is L else 0,s.n if s is L else s.n-1,top,top,1,2,EDGE); s.box(0,s.n-1,top,top,3,3,sl(EDGE))
    glowbay(F,1,4,top); panelbay(K,1,4,top)
    for i in range(deep): (glowbay if i%2 else panelbay)(L,BAY*i+1,4,top)
    # its deck: a rail, a big round fan lying flat between two tanks, and pipes into the hall
    for s in(F,K,L):
        for u in range(0,s.n): s.p(u,top+1,2,'iron_bars')
        for u in range(0,s.n,BAY): s.p(u,top+1,2,EDGE+'_wall'); s.p(u,top+2,2,GOLD)
    for i in range(deep):
        z=BAY*i+1
        if i%2: b.box(1,top+1,z,4,top+4,z+3,'waxed_cut_copper'); b.box(1,top+5,z,4,top+5,z+3,sl(EDGE)); b.box(1,top+3,z,4,top+3,z+3,'white_concrete'); b.box(5,top+2,z+1,6,top+2,z+1,PIPE)
        else: b.box(0,top+1,z,4,top+2,z+4,BOX); b.box(1,top+2,z+1,3,top+2,z+3,BK); b.box(1,top+3,z+1,3,top+3,z+3,'iron_trapdoor[facing=north,half=bottom,open=false]'); b.p(2,top+3,z+2,'lodestone')
def plant(f,bays=2,deep=2,step=0):
    """step: the hall's outer bay stops at this floor and carries a machine deck, so a tall plant steps up to its tower."""
    b=B(); HX=BAY*bays; TX=HX+6; D=BAY*deep; HT=4*(f-1); T=4*f; y0=4
    b.box(-1,-1,-1,TX+4,-1,D+3,BASE)
    # ---- the works floor, wider and deeper than all above, under a lit deck
    F,K,R,L=shell(b,0,TX,0,D+2,0,4,EDGE)
    b.box(-1,4,-1,TX+1,4,D+3,FR); b.box(-1,5,-1,TX+1,5,D+3,None)
    for s in(Side(b,'south',D+3,-1,TX+1),Side(b,'north',-1,-1,TX+1),Side(b,'east',TX+1,-1,D+3),Side(b,'west',-1,-1,D+3)):
        s.box(0,s.n-1,4,4,0,0,WALL); s.box(1,s.n-2,4,4,-1,-1,GOLD)
    # ---- the hall
    S0=BAY if step else 0
    if step: annex(b,D,deep,4*step)
    F,K,R,L=shell(b,S0,HX,0,D,y0,HT,FR)
    for s in(F,K,L):
        ribs(s,range(0,s.n,BAY),y0,HT)
        s.box(-1 if s is not F else 0,s.n-1,HT,HT,1,2,EDGE); s.box(0,s.n-1,HT,HT,3,3,sl(EDGE))
    for i in range(bays-(step>0)): (glowbay if i%2 else panelbay)(F,BAY*i+1,y0,HT); (slotbay if i%2 else glowbay)(K,BAY*i+1,y0,HT)
    lo=4*step+1 if step else y0
    for i in range(deep): (panelbay if i%2 else slotbay)(L,BAY*i+1,lo+(3 if step else 0),HT)
    # a heat sink for a roof: tall fins in the file's color with light lying between them
    b.box(S0,HT+1,0,HX,HT+1,D,GOLD)
    for x in range(S0,HX+1,3): b.box(x,HT+1,-1,x,HT+6,D+1,WALL); b.box(x,HT+1,-1,x,HT+1,D+1,EDGE); b.box(x,HT+1,-1,x,HT+6,-1,EDGE); b.box(x,HT+1,D+1,x,HT+6,D+1,EDGE)
    for z in range(2,D-1,BAY): b.box(S0-1,HT+3,z,S0-1,HT+4,z+1,td('iron','west','bottom','true'))  # the last fin is a wall to the street, so it breathes
    for z in(2,D-2): b.box(S0+1,HT+4,z,HX-1,HT+4,z,PIPE)
    # ---- the tower: dark, with its street corner all glass
    F,K,R,_=shell(b,HX+1,TX,0,D,y0,T,FR); n=F.n
    ribs(F,(0,),y0,T); ribs(K,(0,n-1),y0,T); ribs(R,range(BAY,R.n,BAY),y0,T)
    for q in range(y0,T,4):
        for s,u0,u1 in((F,n-4,n-1),(R,0,3)):
            s.box(u0,u1,q,q,0,1,EDGE); s.box(u0,u1,q+1,q+3,0,0,WIN)
        F.box(n-1,n-1,q+1,q+3,0,0,EDGE); F.box(n-4,n-2,q+1,q+3,-3,-1,SHINE); F.box(n-4,n-2,q+1,q+3,-4,-4,WHITE); F.box(n-5,n-5,q+1,q+3,-3,-1,WHITE)
    F.box(1,1,y0+1,T-1,0,1,WALL)
    for i in range(1,deep): (panelbay if i%2 else slotbay)(R,BAY*i+1,y0,T)
    panelbay(K,1,y0,T,n-2)
    b.box(HX,T,-1,TX+1,T,D+1,FR); b.box(HX,T+1,-1,TX+1,T+1,D+1,sl('smooth_stone'))
    for s in(Side(b,'south',D+1,HX,TX+1),Side(b,'north',-1,HX,TX+1),Side(b,'east',TX+1,-1,D+1),Side(b,'west',HX,-1,D+1)): s.box(0,s.n-1,T,T,0,0,GOLD)
    # the sign: a seam of crystal behind hologram glass, a floor at a time
    P=Side(b,'south',D,HX-1,HX+2)
    P.box(0,3,7,T-1,3,4,EDGE)
    for q in range(8,T,4):
        P.box(1,2,q,q,4,4,PINK); P.box(1,2,q+1,min(q+3,T-2),4,4,HOLO); P.box(1,2,q+1,min(q+3,T-2),3,3,CRYSTAL)
        P.box(1,2,q,q,2,3,EDGE)
    P.box(0,3,T,T,3,4,WALL); P.box(0,3,6,6,3,4,WALL)
    # its roof: a glass control room, tanks, masts
    x0,x1,z0,z1=HX+1,TX,D-5,D-1; b.box(x0,T+1,z0,x1,T+4,z1,WIN); b.box(x0+1,T+1,z0+1,x1-1,T+4,z1-1,None); b.box(x0+1,T+1,z0+1,x1-1,T+1,z1-1,LIT); b.box(x0,T+1,z0,x1,T+1,z1,EDGE)
    for x in(x0,x1):
        for z in(z0,z1): b.box(x,T+1,z,x,T+4,z,EDGE)
    b.box(x0-1,T+5,z0,x1+1,T+5,z1+1,sl('smooth_stone')); b.box(x0,T+5,z0,x1,T+5,z1,WALL)
    b.box(x0,T+1,1,x0+2,T+3,3,'waxed_cut_copper'); b.box(x0,T+4,1,x0+2,T+4,3,sl(EDGE))
    b.box(x1,T+1,2,x1,T+9,2,'polished_deepslate_wall'); b.p(x1,T+10,2,'redstone_block'); b.p(x1,T+11,2,'waxed_lightning_rod[facing=up]')
    # ---- stacks standing from the ground at the side, tied to the tower
    for z,h in((1,T+9),(4,T+5)):
        stack(b,TX+2,z,h,2)
        for q in range(8,T,8): b.p(TX+1,q,z,EDGE)
    # ---- the pod on the hall's outer wall
    # ---- street: one wide bay you can see into, a belt running out of it, and the door in the tower's foot
    S=Side(b,'south',D+2,0,TX); w=HX-1
    S.box(1,w-1,1,3,0,0,None); S.box(0,0,1,3,0,0,WALL); S.box(w,w,1,3,0,0,WALL)
    b.box(1,1,D-2,HX-2,3,D+1,None); b.box(HX-1,1,D-3,HX-1,3,D+1,EDGE); pane(Side(b,'south',D-3,1,HX-2),0,HX-3,1,3)
    for z in range(D-2,D+2,2): b.box(1,4,z,HX-2,4,z,GOLD)
    b.box(1,0,D,HX-2,0,D,BK)
    for x in range(1,HX-1):  # a bed of crystals growing, with a pipe over every third one
        if x%2: b.p(x,1,D,TIP)
        if x%3==2: b.p(x,3,D,PIPE); b.p(x,2,D,'waxed_lightning_rod[facing=down]'); b.p(x,3,D-1,'smooth_stone')
    m=w+4; wide_in(S,m,0,3,LIT)
    # the other three sides of the works floor: shutters, a lit strip, machines
    for s in(Side(b,'north',0,0,TX),Side(b,'east',TX,0,D+2),Side(b,'west',0,0,D+2)):
        for u in range(1,s.n-4 if s.way!='east' else 8,BAY):
            k=(u//BAY+(s.way=='north'))%3
            if k==0: s.box(u,u+3,1,3,0,0,'orange_stained_glass'); s.box(u,u+3,1,3,-1,-1,GOLD)
            elif k==1: s.vents(u,u+3,1); s.box(u,u+3,3,3,0,0,WALL)
            else: s.panel(u,1); s.cooler(u+2,2)
    # the deck's edge runs whole round the building; a rail only along the part one can stand on
    for x in range(-2,TX+3):
        for z in range(-2,D+3):
            if (x in(-2,TX+2) or z==-2) and (x,3,z) not in b.d: b.p(x,4,z,None)
    for s in(Side(b,'south',D+3,-1,TX+1),Side(b,'north',-1,-1,TX+1),Side(b,'east',TX+1,-1,D+3),Side(b,'west',-1,-1,D+3)): s.box(0,s.n-1,4,4,0,0,WALL)
    for x in range(-1,TX+2): b.p(x,5,D+3,'iron_bars' if (x+1)%BAY and x!=TX+1 else EDGE+'_wall')
    for x in(-1,TX+1): b.p(x,5,D+2,'iron_bars')
    # along the lane at the side: a tank a bay, piped into the works
    for i in range(1,deep):
        z=BAY*i+2; b.box(TX+3,0,z,TX+4,2,z+1,'waxed_cut_copper'); b.box(TX+3,3,z,TX+4,3,z+1,sl(EDGE)); b.box(TX+3,1,z+1,TX+4,1,z+1,WHITE); b.box(TX+1,2,z,TX+2,2,z,PIPE)
    return b
if __name__=='__main__': write(plant(4,2,2),'pl4'); write(plant(7,4,3,3),'pl7')
