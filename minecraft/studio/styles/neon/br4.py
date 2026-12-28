"""br4.py : the case and the small rooms that several neon buildings share."""
from nkit import *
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
