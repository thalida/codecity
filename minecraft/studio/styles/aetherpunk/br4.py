"""br4.py : the case and the small rooms that several Aetherpunk buildings share."""
from nkit import *
def shell(b,x0,x1,z0,z1,y0,f,w=WALL):
    T=y0+4*f; b.box(x0,y0,z0,x1,T,z1,w); b.box(x0+1,y0+1,z0+1,x1-1,T-1,z1-1,None)
    for q in range(y0+4,T+1,4):
        b.box(x0+1,q,z0+1,x1-1,q,z1-1,w if q==T else FR)  # the roof is the file's color, for whoever looks down
        for x in range(x0+3,x1-1,5):
            for z in range(z0+3,z1-1,5): b.p(x,q,z,LIT)
    return [Side(b,k,p,a,z) for k,p,a,z in(('south',z1,x0,x1),('north',z0,x0,x1),('east',x1,z0,z1),('west',x0,z0,z1))]
def lit(s,u0,u1,y0,y1,g='yellow_stained_glass',l=GOLD): s.box(u0,u1,y0,y1,0,0,g); s.box(u0,u1,y0,y1,-1,-1,l)
def room(s,u,y,k):
    """One floor of a room's wall, five wide. The floor comes out of the wall at y and the door stands on it, in the same place on
    every floor: k 0 a balcony with a wall around it, 1 a ledge with crystals, 2 and 3 a balcony with a fence, and a banner."""
    s.box(u,u+4,y,y,0,1,EDGE); glass(s,u+1,u+3,y+1,y+2)
    if k==1: s.p(u+1,y+1,1,TIP); s.p(u+3,y+1,1,TIP); return
    rail=EDGE+'_wall' if k==0 else 'warped_fence'
    s.box(u,u+4,y,y,2,2,EDGE); s.box(u,u+4,y+1,y+1,2,2,rail); s.p(u,y+1,1,rail); s.p(u+4,y+1,1,rail)
    for h,half in enumerate(('lower','upper')): s.p(u+2,y+1+h,0,f'warped_door[facing=in,half={half}]'); s.p(u+2,y+1+h,-1,None)
    s.p(u+1,y+1,1,'potted_azalea_bush' if k==0 else TIP)
    if k>1: s.p(u+3,y,3,'magenta_wall_banner[facing=out]')
