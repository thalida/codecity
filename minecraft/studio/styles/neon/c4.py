"""c.py : the stack. Shipping containers piled up by the crane on top, which is lowering one more. Two floors make one repeat."""
from nkit import *
from p4 import pane,WIN
Y=WALL; BK='black_concrete'
def crate(b,x0,x1,y,z0,z1,w,frame=FR):
    """One closed box four high: a frame, and walls ribbed by setting every other column one back."""
    b.box(x0,y,z0,x1,y+3,z1,None); b.box(x0,y,z0,x1,y,z1,frame); b.box(x0,y+3,z0,x1,y+3,z1,w)
    S=dict(F=Side(b,'south',z1,x0,x1),K=Side(b,'north',z0,x0,x1),R=Side(b,'east',x1,z0,z1),L=Side(b,'west',x0,z0,z1))
    for s in S.values():
        s.box(0,s.n-1,y+3,y+3,0,0,frame)
        for u in range(1,s.n-1): s.box(u,u,y+1,y+2,-(u%2==0),-(u%2==0),w)
    for x in(x0,x1):
        for z in(z0,z1): b.box(x,y,z,x,y+3,z,frame)
    b.p((x0+x1)//2,y+3,(z0+z1)//2,LIT)
    return S
def clear(s,u0,u1,y0,y1): s.box(u0,u1,y0,y1,-1,0,None)
def shopfront(s,y,glass,light):
    """The street end taken off: one sheet of colored glass over light, bars across it."""
    n=s.n; clear(s,1,n-2,y+1,y+2); pane(s,1,n-2,y+1,y+2) if glass==WIN else (s.box(1,n-2,y+1,y+2,0,0,glass),s.box(1,n-2,y+1,y+2,-1,-1,light))
    s.box(0,n-1,y+3,y+3,1,1,sl('smooth_stone','top'))
def doors(s,y):
    """A closed container end with a loading bar across it, most of the way there."""
    n=s.n; clear(s,1,n-2,y+1,y+2); s.box(1,n-2,y+1,y+2,-1,-1,BK); s.box(1,n-2,y+1,y+2,0,0,BK); s.box(1,(n-2)*2//3,y+1,y+2,0,0,LIME)
def window(s,u0,u1,y,frame='bamboo'):
    clear(s,u0,u1,y,y); s.box(u0,u1,y,y,-1,-1,'yellow_stained_glass'); s.box(u0,u1,y,y,-2,-2,GOLD)
    for u in range(u0,u1+1,2): s.p(u,y,0,td(frame,'left','bottom','true'))
def stack(f):
    b=B(); G=WALL; z0,z1=0,13; T=4*f
    b.box(-3,-1,-1,23,-1,18,BASE)
    for i in range(f):
        y=4*i; k=i//2
        if i%2==0:
            L=crate(b,0,9,y,1,z1-1,G if k%2==0 else WALL); R=crate(b,12,21,y,1,z1+3,WALL if k%2==0 else WALL)
            shopfront(R['F'],y,WIN if k%2==0 else 'magenta_stained_glass',LIT if k%2==0 else PINK)
            if i: doors(L['F'],y); L['L'].cooler(3,y+2)
            R['R'].cooler(3,y+2); window(R['R'],8,12,y+2); window(R['L'],1,3,y+2); R['K'].cooler(3,y+2); window(L['K'],3,6,y+2)
            # the gap between the two piles: a dark wall with one pipe and light up it
            b.box(10,y,3,11,y+3,3,EDGE); b.box(10,y,z1-3,11,y+3,z1-3,EDGE); b.box(10,y,z1-2,10,y+3,z1-2,'waxed_lightning_rod[facing=up]'); b.box(11,y+1,z1-3,11,y+2,z1-3,LIME); b.box(10,y+3,4,11,y+3,z1-4,FR)
        else:
            A=crate(b,0,17,y,7,z1,WALL if k%2==0 else G); C=crate(b,5,22,y,0,6,G if k%2==0 else WALL)
            # light under every edge that hangs over
            A['F'].box(1,16,y,y,0,0,GOLD); C['R'].box(1,5,y,y,0,0,GOLD); C['K'].box(1,16,y,y,0,0,GOLD); A['L'].box(1,5,y,y,0,0,GOLD)
            window(A['F'],3,7,y+2); window(A['F'],11,14,y+2); A['F'].cooler(9,y+2) if i>1 else None; window(C['K'],3,8,y+2); C['K'].cooler(12,y+2); C['R'].cooler(2,y+2); A['R'].cooler(2,y+2)
            window(C['F'],13,15,y+2) if 0 else None
            # what lies open on the boxes below gets a rail and a table
            for x in range(13,22): b.p(x,y,z1+3,'iron_bars[east=true,west=true]')
            for z in range(8,z1+3): b.p(21,y,z,'iron_bars[north=true,south=true]')
            b.p(19,y,z1+1,'barrel[facing=up]'); b.p(19,y,9,'azalea'); b.p(20,y,9,'flowering_azalea') if 0 else None
    # street door in the left pile, framed in light, under its own little roof
    F=Side(b,'south',z1-1,0,9); clear(F,1,8,1,2); F.box(1,8,1,2,0,0,EDGE); F.box(2,2,1,2,0,0,WALL); F.box(7,7,1,2,0,0,WALL); F.box(3,3,1,2,0,0,GOLD); F.box(6,6,1,2,0,0,GOLD); F.box(4,5,1,2,0,0,None); F.box(4,5,0,0,0,0,FR); F.box(3,6,3,3,0,0,GOLD)
    F.p(4,1,-1,'waxed_copper_door[facing=in,half=lower,hinge=left]'); F.p(4,2,-1,'waxed_copper_door[facing=in,half=upper,hinge=left]'); F.p(5,1,-1,'waxed_copper_door[facing=in,half=lower,hinge=right]'); F.p(5,2,-1,'waxed_copper_door[facing=in,half=upper,hinge=right]')
    F.box(4,5,0,0,1,1,st(EDGE,'in')); F.box(2,7,3,3,1,1,FR); F.box(2,7,3,3,2,2,WALL)
    for u in(1,8): F.box(u,u,0,2,1,1,'waxed_exposed_cut_copper')
    # outside stair up the left wall, turning at each floor
    for i in range(f-1):
        y=4*i; up=i%2==0
        for s in range(4):
            z=(9-s) if up else (4+s)
            for x in(-2,-1): b.p(x,y+s,z,st(EDGE,'north' if up else 'south')); s and b.p(x,y+s-1,z,sl(EDGE,'top'))
            b.p(-3,y+s+1,z,'iron_bars'); b.p(-3,y+s,z,sl(EDGE,'top'))
        for z in((3,4,5) if up else (8,9,10)):
            b.box(-2,y+3,z,-1,y+3,z,sl('smooth_stone','top')); b.p(-3,y+3,z,sl('smooth_stone','top')); b.p(-3,y+4,z,'iron_bars[north=true,south=true]')
        # each landing leads to the box on that floor: straight in, or over the roof below to the one set back
        wx,zz=(5,3) if up else (0,9)
        b.box(wx,y+4,zz-1,wx,y+6,zz+1,EDGE); b.box(wx+1,y+4,zz-1,wx+1,y+6,zz+1,None); b.p(wx,y+6,zz,GOLD)
        for y2,h in((y+4,'lower'),(y+5,'upper')): b.p(wx,y2,zz,f'iron_door[facing=east,half={h}]')
        for z in((3,) if up else (10,)): b.box(-2,0,z,-2,y+2,z,'polished_deepslate_wall') if i==0 or not up else None
    # a dark footing all round, so the boxes stand on something
    for x0,x1,za,zb in((0,9,1,z1-1),(12,21,1,z1+3)):
        for x in range(x0-1,x1+2):
            for z in range(za-1,zb+2):
                if x0<=x<=x1 and za<=z<=zb: (x in(x0,x1) or z in(za,zb)) and b.d.get((x,0,z))==FR and b.p(x,0,z,EDGE)
                elif (x,0,z) not in b.d: b.p(x,0,z,sl(EDGE))
    # ---- hung on the boxes: signs, ducts and boxes, each floor its own way
    for i in range(f):
        y=4*i
        if i%2==0:
            r=Side(b,'east',21,1,16); r.panel(12,y+1) if i else r.vents(9,13,y+1) if 0 else None
            k=Side(b,'north',1,0,21); k.duct(2 if i%4 else 19,y,y+3) if 0 else None
            if i: Side(b,'south',12,0,9).box(0,9,y+3,y+3,1,1,sl('waxed_oxidized_cut_copper'))
        else:
            k=Side(b,'north',0,5,22); k.panel(15,y+1)
            Side(b,'south',13,0,17).flag(17,y-1,y+4,WALL,GOLD) if i==1 and 0 else None
    q=Side(b,'south',16,12,21)
    q.flag(0,2 if f>2 else 1,min(T-2,10) if f>2 else 5,WALL,LIME) if 0 else None
    w=Side(b,'south',13,0,17); w.flag(0,*((5,min(T+3,11)) if f%2 else (2,7)),WALL,GOLD)
    e=Side(b,'north',0,5,22); e.duct(0,4,T-2) if 0 else None
    b.box(17,T,3,20,T,6,'smooth_stone') if f%2 else None; f%2 and [b.p(x,T+1,z,'daylight_detector') for x in range(17,21) for z in range(3,7)]
    # ---- roof: tanks, vents, and the crane
    tx=1 if f%2 else 17  # wherever there is a box under it
    b.box(tx,T,2,tx+3,T+2,5,'smooth_stone'); b.box(tx+1,T+3,3,tx+2,T+3,4,td('iron','north','bottom','false'))
    b.box(tx,T+1,6,tx+3,T+1,6,td('iron','south','bottom','true'))
    cx,cz=8,6; H=T+11
    b.box(cx-1,T,cz-1,cx+1,T,cz+1,EDGE)
    for q in range(T+1,H+1):  # a steel core that age never takes, with the color on its faces
        b.p(cx,q,cz,EDGE); b.p(cx,q,cz+1,Y if q%4 else BK); b.p(cx,q,cz-1,Y if q%4 else BK)
    for q in range(T+1,H,1):
        for dx,dz in((1,0),(-1,0)): b.p(cx+dx,q,cz+dz,'iron_bars')
    for x in range(2,21): b.p(x,H+1,cz,EDGE); b.p(x,H+1,cz+1,Y if x%4 else BK); b.p(x,H+1,cz-1,Y if x%4 else BK); b.p(x,H+2,cz,'iron_bars[east=true,west=true]') if 4<x<18 else None
    b.box(cx-1,H,cz,cx-1,H,cz,st(EDGE,'east','top')); b.box(cx+1,H,cz,cx+1,H,cz,st(EDGE,'west','top'))
    b.box(1,H-1,cz-1,3,H+1,cz+1,'smooth_stone'); b.box(cx-1,H-3,cz+1,cx+1,H-1,cz+2,WALL); b.box(cx-1,H-2,cz+2,cx+1,H-2,cz+2,'light_blue_stained_glass'); b.p(cx,H-2,cz+1,LIT)
    b.box(cx,H+2,cz,cx,H+3,cz,Y); b.p(cx,H+4,cz,'redstone_block'); b.p(cx,H+5,cz,'waxed_lightning_rod[facing=up]'); b.p(20,H+2,cz,'redstone_torch')
    hx=16; b.box(hx,H-2,cz,hx,H,cz,'iron_chain[axis=y]')
    lo=H-6; crate(b,hx-3,hx+3,lo,cz-2,cz+2,WALL,BK); b.p(hx,lo+3,cz,BK)
    s=Side(b,'south',cz+2,hx-3,hx+3); s.box(1,5,lo+1,lo+2,-1,0,None); s.box(1,5,lo+1,lo+2,0,0,'pink_stained_glass'); s.box(1,5,lo+1,lo+2,-1,-1,PINK)
    return b
if __name__=='__main__':
    for f in(5,): write(stack(f),f'nc{f}')
