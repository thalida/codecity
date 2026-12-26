"""br.py : the branch. Two wings of small rooms split off one lift tower, whose lit line has a dot at every floor, like commits. One floor repeats, in four versions."""
from nkit import *
from p4 import panelbay,glowbay,slotbay,ribs,pane,WIN
COP='waxed_oxidized_cut_copper'
def shell(b,x0,x1,z0,z1,y0,f,w=WALL):
    T=y0+4*f; b.box(x0,y0,z0,x1,T,z1,w); b.box(x0+1,y0+1,z0+1,x1-1,T-1,z1-1,None)
    for q in range(y0+4,T+1,4):
        b.box(x0+1,q,z0+1,x1-1,q,z1-1,w if q==T else FR)  # the roof is the file's color, for whoever looks down
        for x in range(x0+3,x1-1,5):
            for z in range(z0+3,z1-1,5): b.p(x,q,z,LIT)
    return [Side(b,k,p,a,z) for k,p,a,z in(('south',z1,x0,x1),('north',z0,x0,x1),('east',x1,z0,z1),('west',x0,z0,z1))]
def lit(s,u0,u1,y0,y1,g='yellow_stained_glass',l=GOLD): s.box(u0,u1,y0,y1,0,0,g); s.box(u0,u1,y0,y1,-1,-1,l)
def room(s,u,y,k):
    """One room's six blocks of wall: four kinds, so no two floors in a row match."""
    if k==0: s.balcony(u,u+4,y); s.box(u,u+4,y+3,y+3,1,2,sl(COP))
    elif k==1:
        lit(s,u+1,u+3,y+2,y+2,'light_blue_stained_glass',LIT); s.box(u,u+4,y+1,y+1,1,1,sl('smooth_stone','top')); s.cooler(u+1,y) if y>4 else None
        for q in range(u,u+5): s.p(q,y+3,1,td('warped','out','top','false'))
    elif k==2:
        s.box(u,u+4,y+1,y+3,1,1,WALL); s.box(u+1,u+3,y+2,y+2,1,1,'orange_stained_glass'); s.box(u+1,u+3,y+2,y+2,0,0,GOLD); s.box(u,u+4,y+3,y+3,2,2,sl('smooth_stone')); s.p(u,y+1,2,td('iron','out','bottom','true')); s.p(u+4,y+1,2,td('iron','out','bottom','true'))
    else:
        s.balcony(u,u+4,y,rail='warped_fence')
        for q,c in((u+1,'magenta'),(u+2,'yellow'),(u+3,'light_blue')): s.p(q,y+1,3,c+'_wall_banner[facing=out]')
def branch(f,wide=2,deep=2):
    b=B(); X1=15+6*wide; Z1=10+6*deep; T=4*f; fl=max(2,f-1); TL=4*fl
    b.box(-1,-1,-1,X1+1,-1,Z1+1,BASE)
    A=shell(b,0,X1,0,8,0,f,FR); C=shell(b,0,8,8,Z1,0,fl,FR); b.box(1,1,8,7,TL-1,8,None)
    for s in A+C: s.box(0,s.n-1,0,0,0,0,EDGE)
    # rooms: along the back wing's street side, the left wing's yard side, its street end, and the outer walls
    F,K,R,W0=A; f2,_,r2,l2=C
    for i in range(1,f):
        y=4*i
        for j in range(wide): 
            room(F,15+6*j,y,(i+2*j)%4)
        if i<fl:
            for j in range(deep): room(r2,1+6*j,y,(i+2*j+1)%4) if 1+6*j+4<=r2.n-7 else None
    # the outer walls: raised plates of color, glowing bays and pipe slots, between steel ribs
    N=(K.n-11)//6; ribs(K,[6*j for j in range(N+1)],4,T-1)
    for j in range(N): (panelbay,glowbay,slotbay)[j%3](K,1+6*j,4,T)
    N=(l2.n-2)//6; ribs(l2,[6*j for j in range(N+1)],4,TL-1)
    for j in range(N): (glowbay,panelbay)[j%2](l2,1+6*j,4,TL)
    # the block's two ends: a stair hall all in glass on the street side of one, plates and pipes round the other
    ribs(R,(0,3,8),4,T-1); panelbay(R,1,4,T,2); glowbay(R,4,4,T,4)
    ribs(W0,(0,8),4,T-1); glowbay(W0,1,4,T,3); panelbay(W0,4,4,T,4)
    for s in(K,W0,l2):
        for u in range(1,s.n-(10 if s is K else 4),6): pane(s,u,u+3,1,2) if all(s.at(v,y,1) not in b.d for v in range(u,u+4) for y in(1,2)) else None
    # street level: a shutter with a lamp row, a lit window with an awning, grates, a vending machine
    def low(s,u0,u1):
        u=u0; k=0
        while u+4<=u1:
            if not all(s.at(v,y,o) not in b.d for v in range(u,u+5) for y in(1,2,3) for o in(1,2)): u+=1; continue
            if k%3==0:
                s.box(u,u+4,1,3,0,0,'light_gray_concrete'); s.box(u,u+4,3,3,0,0,LIME); s.box(u,u+4,4,4,1,2,sl(COP))
                for v in range(u,u+5): s.p(v,1,1,td('iron','out','bottom','true')); s.p(v,2,1,td('iron','out','bottom','true'))
            elif k%3==1: s.vents(u,u+1,1); s.p(u+3,1,1,'waxed_exposed_cut_copper'); s.p(u+4,1,1,'waxed_exposed_cut_copper'); s.p(u+3,2,1,PINK); s.p(u+4,2,1,GOLD); s.box(u+3,u+4,3,3,1,1,sl('waxed_exposed_cut_copper'))
            else: lit(s,u,u+4,2,3,'orange_stained_glass'); s.box(u,u+4,1,1,0,0,EDGE); s.box(u,u+4,4,4,1,2,WALL)
            u+=6; k+=1
    low(F,15,X1-1); low(r2,1,r2.n-6); low(R,1,7); low(l2,10,l2.n-2); low(K,1,K.n-11)
    # street end of the left wing: a shutter shop below, one tall window of light with bars above
    f2.box(1,7,1,3,0,0,'light_gray_concrete'); f2.box(2,6,1,3,0,0,'light_blue_stained_glass'); f2.box(2,6,1,3,-1,-1,LIT)
    for u in(3,5): f2.box(u,u,1,3,-1,-1,'waxed_copper_bulb[lit=true]')
    f2.box(0,8,4,4,1,2,FR); f2.box(0,8,4,4,3,3,WALL)
    if TL>9:
        pane(f2,2,6,6,TL-2)
        for q in range(6,TL-1): 
            if q%4==0: f2.box(1,7,q,q,1,1,sl('polished_deepslate'))
            else: f2.p(2+(q*2)%5,q,1,td('iron','out','bottom','true'))
        for u in(1,7): f2.box(u,u,5,TL-1,1,1,FR)
    # ---- the lift tower in the corner: the lit line and its dots
    H=T+5; b.box(9,0,9,13,H,13,EDGE); b.box(10,1,10,12,H-1,12,None)
    V=Side(b,'south',13,9,13); E=Side(b,'east',13,9,13)
    for s in(V,E):
        s.box(1,3,5,H-1,0,0,BK); s.box(2,2,5,H-1,0,0,LIME)
        for i in range(1,f+1): y=4*i+2; s.box(1,3,y-1,y+1,1,1,WALL); s.box(2,2,y,y,1,1,LIT); [s.p(u,q,1,None) for u in(1,3) for q in(y-1,y+1)]
        s.box(0,4,H,H,0,0,FR); s.box(-1,5,H+1,H+1,-3 if 0 else 1,1,sl('smooth_stone'))
    b.box(8,H+1,8,14,H+1,14,sl('smooth_stone')); b.box(10,H+1,10,12,H+3,12,EDGE); b.box(11,H+4,11,11,H+8,11,'polished_deepslate_wall'); b.p(11,H+9,11,'redstone_block'); b.p(11,H+10,11,'waxed_lightning_rod[facing=up]')
    for z in(10,12): b.box(12,H+4,z,12,H+5+z%4,z,'iron_bars'); b.p(12,H+6+z%4,z,'redstone_torch')
    V.box(0,4,1,4,0,0,EDGE); V.box(1,3,1,3,0,0,LIME); V.box(2,2,1,2,0,0,None); V.p(2,1,-1,'warped_door[facing=in,half=lower]'); V.p(2,2,-1,'warped_door[facing=in,half=upper]'); V.p(2,3,-1,EDGE); V.p(2,0,1,st(EDGE,'in')); V.box(-1,5,4,4,1,1,FR); V.box(-1,5,4,4,2,2,WALL)
    E.vents(1,3,1)
    # every roofline is drawn in light, under a thin dark lid
    for s,h in((F,T),(K,T),(R,T),(W0,T),(f2,TL),(l2,TL),(r2,TL)):
        for u in range(s.n):
            if s.at(u,h,1) not in b.d or 'slab' in b.d[s.at(u,h,1)]: s.p(u,h,1,GOLD)
            if s.at(u,h+1,1) not in b.d: s.p(u,h+1,1,sl(EDGE))
    # ---- roofs: a walk with rails on the wing, tanks and boxes on the block
    for s in(F,K,R): s.box(0,s.n-1,T+1,T+1,0,0,sl('polished_deepslate')); None
    b.box(1,T+1,1,1,T+1,8,None)
    for s in(f2,l2): s.box(0,s.n-1,TL+1,TL+1,0,0,'iron_bars')
    r2.box(0,r2.n-7,TL+1,TL+1,0,0,'iron_bars')
    b.box(2,TL+1,Z1-4,4,TL+1,Z1-3,'barrel[facing=up]'); b.p(6,TL+1,Z1-2,'potted_flowering_azalea_bush'); b.box(5,TL+1,Z1-5,6,TL+1,Z1-5,'azalea_leaves[persistent=true]')
    gx=X1-4; b.box(gx,T+1,2,gx+3,T+3,5,WALL); b.box(gx,T+2,2,gx+3,T+2,5,'white_concrete'); b.box(gx,T+4,2,gx+3,T+4,5,sl('smooth_stone')); b.box(gx-2,T+1,2,gx-1,T+2,4,'smooth_stone'); b.box(gx-2,T+3,2,gx-1,T+3,4,td('iron','north','bottom','false'))
    K.duct(X1-9,1,T) if 0 else None; None; None
    works(K,K.n-9,K.n-2,T)
    # ---- the court: the branch again, painted on the ground from the door to the street, with a dot in every stretch
    b.box(11,-1,14,11,-1,Z1+1,WALL); b.box(12,-1,15,X1-1,-1,15,WALL)
    for j in range(deep-1):
        z=18+6*j; b.box(10,-1,z,12,-1,z,WALL); b.box(11,-1,z-1,11,-1,z+1,WALL); b.p(11,-1,z,LIT)
        for i in range(wide):
            x=16+6*i
            if (i+j)%2: b.box(x,0,z,x+3,0,z+1,EDGE); b.box(x,1,z,x+3,1,z+1,'azalea_leaves[persistent=true]'); b.p(x+1,1,z+1,'flowering_azalea_leaves[persistent=true]'); b.box(x,0,z+2,x+3,0,z+2,sl('smooth_stone'))
            else: b.box(x,0,z,x,0,z+1,st('smooth_stone_brick' if 0 else EDGE,'west')); b.box(x+3,0,z,x+3,0,z+1,st(EDGE,'east')); b.box(x+1,0,z,x+2,0,z+1,'waxed_exposed_cut_copper'); b.p(x+1,1,z,'lantern[hanging=false]')
    # and one picture made of light, on its own round plate, at the open corner
    hx,hz=X1-3,Z1-3; b.box(hx-2,0,hz-1,hx+2,0,hz+1,EDGE); b.box(hx-1,0,hz-2,hx+1,0,hz+2,EDGE); b.p(hx,0,hz,LIT); b.box(hx,1,hz,hx,2,hz,'light_blue_stained_glass'); b.box(hx-1,3,hz-1,hx+1,5,hz+1,'light_blue_stained_glass'); b.p(hx,4,hz,LIT); b.p(hx,6,hz,'light_blue_stained_glass')
    # lamps over the yard between the wing and the tower
    for z in range(16,Z1-1,5):
        for x in range(9,X1-2): b.p(x,TL-3 if 0 else 8,z,None) if 0 else None
    return b
if __name__=='__main__':
    write(branch(4,1,2),'nl4'); write(branch(7,2,3),'nl7')
