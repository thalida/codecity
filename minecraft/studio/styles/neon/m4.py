"""m.py : machine room. A low hall of servers behind glass, under a sign for the file's icon. x 14-17 and 18-21, z 7-10 and rows 4-7 repeat; whatever is there once stands outside them."""
from nkit import *
from p4 import pane,panelbay,glowbay,slotbay,ribs,WIN
def shop(floors=2,xs=(0,1),deep=1):
    b=B(); mid=4*len(xs); X0,X1=1,18+mid; Z0,Z1=1,12+4*deep; T=4*floors  # the frame's planes and the roof's row
    b.box(X0-1,0,Z0-1,X1+1,0,Z1+1,EDGE); b.box(X0,0,Z0,X1,0,Z1,'smooth_stone')
    F=Side(b,'south',Z1,X0,X1); K=Side(b,'north',Z0,X0,X1); R=Side(b,'east',X1,Z0,Z1); L=Side(b,'west',X0,Z0,Z1)
    for S in(F,K,R,L):
        n=S.n
        for f in range(floors):
            y=4*f; S.box(1,n-2,y+1,y+3,-1,-1,FR)
            for u in(0,n-1): S.box(u,u,y+1,y+3,0,0,EDGE)
            S.box(0,n-1,y+4,y+4,0,0,FR)
            if f==floors-1: S.box(-1,n,y+4,y+4,1,1,sl('smooth_stone','top'))
            S.box(1,n-2,y+3,y+3,0,0,td('iron','out','top','false'))
            S.box(1,n-2,y+1,y+1,-1,-1,FR)
    for x in(X0-1,X1+1):
        for z in(Z0-1,Z1+1):
            b.p(x,T,z,sl('smooth_stone','top'))
    for f in range(floors): b.box(X0+1,4*f+4,Z0+1,X1-1,4*f+4,Z1-1,WALL if f==floors-1 else FR)
    # roof edge: a lit tube along the front, a low wall round the rest
    F.box(0,F.n-1,T+1,T+1,0,0,PINK); F.box(0,F.n-1,T+2,T+2,0,0,sl('polished_deepslate'))
    for S in(K,R,L): S.box(0,S.n-1,T+1,T+1,0,0,PINK); S.box(0,S.n-1,T+2,T+2,0,0,sl('polished_deepslate'))
    # ---- the street window: rows of servers behind glass, under a flat roof with a lit edge
    c0,c1=1,11
    F.box(c0,c1,1,3,-1,0,None); F.box(c0,c1,1,3,-1,-1,PANE); F.box(c0,c1,1,3,-3,-3,SIGN); F.box(c0,c1,4,4,-2,-2,LIT)
    for u in range(c0,c1+1):
        if u%3==0: F.box(u,u,1,3,-3,-3,EDGE); continue
        for y in(1,2,3): F.p(u,y,-3,['waxed_copper_bulb[lit=true]','blast_furnace[facing=out,lit=true]','lodestone'][(y+u//3)%3] if u%3==1 else [LIME,PINK,GOLD][u//3%3])
    F.box(c0-1,c0-1,1,3,0,0,EDGE); F.box(c1+1,c1+1,1,3,0,0,EDGE); F.box(c0,c1,0,0,1,1,EDGE)
    F.box(c0,c1,1,1,0,0,sl(EDGE)); F.box(c0-1,c1+1,4,4,1,2,FR); F.box(c0-1,c1+1,4,4,3,3,WALL); F.box(c0-1,c1+1,3,3,3,3,td('iron','in','top','false')) if 0 else None
    for u in(c0-1,c1+1): F.p(u,3,1,st(EDGE,'in','top'))
    for u in range(c0+1,c1,3): F.p(u,5,1,'lodestone'); F.p(u+1,5,1,td('iron','out','bottom','true'))
    F.box(c0-1,c1+1,5,5,2,2,'iron_bars[east=true,west=true]'); F.box(c0,c1,3,3,1,1,td('iron','out','top','false'))
    # ---- the plain wall between, one window and one shutter in turn
    for i,k in enumerate(xs):
        u=13+4*i
        F.box(u-1,u-1,1,3,0,0,EDGE) if i==0 else None
        F.box(u+3,u+3,1,3,0,0,EDGE)
        if k==0: F.glass(u,u+2,2,2,DARK,False); F.box(u,u+2,1,1,0,0,sl(EDGE))
        else: F.box(u,u+2,1,1,0,0,'barrel[facing=up]') if 0 else F.box(u,u+2,3,3,0,0,td('iron','out','top','false')); F.box(u,u+2,2,2,0,0,PINK) if 0 else F.cooler(u,2)
    # ---- the door in a frame of light
    d=F.n-5; F.box(d-1,d+3,1,3,0,0,EDGE); F.box(d,d+2,1,3,0,0,LIME); F.box(d+1,d+1,1,2,0,0,None); F.box(d+1,d+1,1,2,-1,-1,None)
    F.p(d+1,1,-1,'warped_door[facing=in,half=lower,hinge=left]'); F.p(d+1,2,-1,'warped_door[facing=in,half=upper,hinge=left]'); F.p(d+1,3,-1,EDGE)
    F.box(d,d+2,0,0,2,2,st(EDGE,'in')); F.box(d,d+2,4,4,1,2,EDGE); F.p(d,4,2,EDGE); F.p(d+1,3,1,'lantern[hanging=true]')
    way_in(F,d+1,0,3,'copper')
    # ---- upper floor: a wide warm window over the counter, a slim one over the door
    for f in range(1,floors):
        y=4*f; F.box(1,11,y+1,y+3,0,0,WALL); F.box(2,10,y+1,y+2,0,0,None); pane(F,2,10,y+1,y+2,-1)
        for u in range(4,10,2): F.box(u,u,y+1,y+2,0,0,EDGE)
        for u in(2,5,7,10): F.box(u,u,y+1,y+2,0,0,'iron_bars[east=true,west=true]') if 0 else None
        F.glass(d,d+2,y+2,y+2); 
        e=12+4*len(xs); F.box(13,e,y,y+3,1,2,WALL); F.box(13,e,y+3,y+3,1,3,sl('smooth_stone')); F.box(13,e,y+3,y+3,1,2,WALL)
        F.box(14,e-1,y+1,y+1,2,2,'magenta_stained_glass'); F.box(14,e-1,y+1,y+1,1,1,PINK)
        for i in range(len(xs)): F.p(14+4*i,y+1,3,td('iron','out','bottom','true')); F.p(15+4*i,y+2,3,td('iron','out','bottom','true'))
        F.box(13,e,y-1,y-1,1,1,td('iron','out','top','false'))
    # ---- sides and back
    for S in(L,R):
        for u in():
            S.box(u,u+1,1,3,0,0,None); pane(S,u,u+1,1,3,-1)
            for f in range(1,floors): S.box(u,u+1,4*f+1,4*f+3,0,0,None); pane(S,u,u+1,4*f+1,4*f+3,-1)
        S.pipe(S.n-2 if S is R else 1,1,T+1); 
    # sides and back: plates of color standing off a dark wall, lit glass and pipes between them, steel ribs
    def plate(S,u,w): S.box(u,u+w-1,1,T-1,0,0,FR); S.box(u,u+w-1,2,T-1,1,1,WALL); S.box(u,u+w-1,1,1,0,0,GOLD); S.box(u+1,u+w-2,T-3,T-2,2,2,td('iron','out','bottom','true'))
    def glow(S,u,w):
        for f in range(floors): y=4*f; S.box(u,u+w-1,y+1,y+3,0,0,None); pane(S,u,u+w-1,y+1,y+3,-1); S.box(u,u+w-1,y+4,y+4,1,1,sl('smooth_stone','top')) if f<floors-1 else None
    def rib(S,u): S.box(u,u,0,T,1,1,EDGE); S.box(u,u,1,T-1,0,0,EDGE)
    at=lambda S,q:(q-Z0 if S is L else Z1-q if S is R else X1-q)
    def cell(S,q,k):  # three wide and a rib, counted from the block at q
        us=[at(S,q+i) for i in range(4)]; (glow if k else plate)(S,min(us[:3]),3); rib(S,us[3])
    for i in range(deep): cell(L,7+4*i,i%2); cell(R,7+4*i,i%2)
    glow(L,at(L,3),3); rib(L,at(L,6)); plate(L,at(L,Z1-4),4); rib(L,at(L,Z1-5)) if Z1-5>7+4*deep-1 else None
    glow(R,at(R,5),3); rib(R,at(R,6))
    for i,k in enumerate(xs): cell(K,14+4*i,i%2)
    plate(K,at(K,7),5); rib(K,at(K,2)); rib(K,at(K,8)); rib(K,at(K,13)); glow(K,1,3); [ (K.box(at(K,12),at(K,9),4*f+1,4*f+3,0,0,None),pane(K,at(K,12),at(K,9),4*f+1,4*f+3,-1)) for f in range(1,floors)]
    top=T+3
    for u in range(2,8):
        for y in range(3,top): R.p(u,y,3,['magenta','purple','light_blue','lime','yellow'][(u//2*2+y//2)%5]+'_stained_glass')
    for y in range(2,top+1):
        for u in(1,8): R.p(u,y,3,'end_rod[facing=up]')
    for u in range(2,8): R.p(u,top,3,'end_rod[facing=right]'); R.p(u,2,3,'end_rod[facing=right]')
    for u in(1,8):
        for y in range(4,T+1,4): R.box(u,u,y,y,1,2,'polished_deepslate')  # from a floor, where the wall is solid whatever is beside it
    q=K.n-12; K.box(q,q+3,1,3,-1,-1,'waxed_exposed_cut_copper'); K.box(q-1,q-1,1,3,0,0,EDGE); K.box(q+4,q+4,1,3,0,0,EDGE); K.box(q,q+3,1,1,0,0,None)
    None
    for f in range(1,floors): None
    # ---- the cooling unit on the roof: two round fans facing the street, lit from behind, in a body of the file's color
    z=Z1-2; b.box(X0,T+1,z-3,X0+12,T+7,z,WALL); S=Side(b,'south',z,X0,X0+12)
    for u in(0,12): b.box(X0+u,T+1,z-3,X0+u,T+7,z,FR)
    b.box(X0,T+1,z-3,X0+12,T+1,z,EDGE); b.box(X0,T+8,z-3,X0+12,T+8,z,sl('polished_deepslate')); S.box(0,12,T+7,T+7,1,1,sl('smooth_stone','top'))
    for u in(1,7): S.fan(u,T+2); S.box(u+1,u+3,T+3,T+5,0,0,PINK)
    for x,way in((X0,'west'),(X0+12,'east')): b.box(x,T+3,z-2,x,T+5,z-1,td('iron',way,'bottom','true'))
    N=Side(b,'north',z-3,X0,X0+12)
    for u in(1,5,9): N.box(u,u+2,T+3,T+5,1,1,td('iron','out','bottom','true'))
    # ---- roof things
    hx,hz=X1-3,Z1-7; H=T+5
    for S in(Side(b,'south',Z1,hx,X1),Side(b,'north',hz,hx,X1),Side(b,'east',X1,hz,Z1),Side(b,'west',hx,hz,Z1)):
        n=S.n; S.box(0,n-1,T+1,H,0,0,None); S.box(1,n-2,T+1,H-1,-1,-1,WALL)
        for u in(0,n-1): S.box(u,u,T+1,H,0,0,WALL)
        S.box(0,n-1,H,H,0,0,FR); S.box(-1,n,H,H,1,1,sl('smooth_stone','top')); S.box(0,n-1,H+1,H+1,0,0,PINK if S.way=='south' else sl(EDGE))
        if S.way=='south': S.glass(1,n-2,T+2,T+3)
        if S.way=='west': S.p(3,T+1,-1,'iron_door[facing=in,half=lower]'); S.p(3,T+2,-1,'iron_door[facing=in,half=upper]')
        if S.way in('east','north'): S.glass(3,4,T+2,T+2)
    b.box(hx+1,H,hz+1,X1-1,H,Z1-1,FR); b.p(hx+1,H,hz+3,LIT)
    for q in range(5,H): # the hanging sign: arrow and dots in light, seen from along the street
        for z in(Z1+2,Z1+3,Z1+4): b.p(X1-1,q,z,FR if z!=Z1+3 or q in(5,H-1) else (GOLD if q%3 else WALL))
    for q in(6,H-2): b.p(X1-1,q,Z1+1,EDGE)
    g=X1-4; b.box(g,T+1,3,g+3,T+2,min(6,hz-3),BOX); hz<9 and [b.p(x,q,z,None) for x in range(g,g+4) for q in(T+1,T+2) for z in range(3,7) if z>hz-3]
    if 0: b.box(g,T+1,3,g+3,T+2,6,BOX); 
    for x in range(g,g+4):
        for z in range(3,min(6,hz-3)+1): b.p(x,T+3,z,td('iron','north','bottom','false'))
    b.box(2,T+1,2,6,T+6,6,None)
    for y in range(T+1,T+7):
        w=0 if y in(T+3,T+4) else 1
        for x in range(2,7):
            for z in range(2,7):
                e=max(abs(x-4),abs(z-4)); c=abs(x-4)==abs(z-4)==2
                if e==2 and not c and w or e==1 or y==T+1 and e<2: b.p(x,y,z,CU if w else PIPE)
    b.p(4,T+4,4,'campfire[lit=true]'); b.p(4,T+3,4,PIPE)
    for x,z,h in((hx+1,hz+2,6),(hx+2,hz+4,3),(hx+1,hz+5,2)):
        b.p(x,H+1,z,EDGE); b.box(x,H+2,z,x,H+h,z,'polished_deepslate_wall'); b.p(x,H+h+1,z,'waxed_lightning_rod[facing=up]')
    b.p(hx+1,H+7,hz+2,'redstone_block'); b.p(hx+1,H+8,hz+2,'waxed_lightning_rod[facing=up]')
    # ---- the bare walls: machines, ducts, a loading bay with its lamp, a balcony
    n=L.n
    if floors>1: L.fan(n//2-2,4) if 0 else None
    L.duct(3,5,T+1) if floors>1 else None
    K.flag(K.n-2,3,T+2,WALL,LIME)
    None; K.p(6,3,1,'lantern[hanging=true]') if 0 else None
    if floors>1: None
    for x in range(X0+14,hx-1,4): b.box(x,T+1,3,x+1,T+1,5,BOX); b.p(x,T+2,4,'daylight_detector'); b.p(x+1,T+2,4,'daylight_detector')
    # each stretch of roof carries a cooling unit or a skylight, so a big one is as busy as a small one
    for i,k in enumerate(xs):
        for q in range(deep-1):
            x,z=X0+14+4*i,8+4*q
            if k==0: b.box(x,T+1,z,x+1,T+2,z+1,BOX); [b.p(u,T+3,v,td('iron','north','bottom','false')) for u in(x,x+1) for v in(z,z+1)]
            else: b.box(x,T+1,z,x+1,T+1,z+1,'light_blue_stained_glass'); b.box(x,T,z,x+1,T,z+1,LIT)
    cable(b,X0+13,hx-1,H-1,Z1-2) if hx-1>X0+14 else None
    # insides: lamps in the ceiling
    for f in range(floors):
        for x in range(X0+4,X1-2,5):
            for z in range(Z0+3,Z1-3,5):
                if b.d.get((x,4*f+4,z)) in(FR,WALL): b.p(x,4*f+4,z,LIT)
    return b
if __name__=='__main__': write(shop(1,(0,)),'nm1'); write(shop(2,(0,1)),'nm2')
