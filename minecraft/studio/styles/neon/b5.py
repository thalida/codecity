"""b5.py : the branch. The main line and a branch of it as two slim towers, joined by lit glass bridges like merges, the taller one up on legs so the street runs underneath."""
from p4 import *
from br4 import room
GAP=9
def bridge(b,x0,x1,z,y):
    """A tube of glass between the towers: a floor of light, a frame in the file's color."""
    b.box(x0,y,z+1,x1,y,z+4,LIT); b.box(x0,y+1,z+1,x1,y+2,z+4,None)
    for s in(Side(b,'south',z+5,x0,x1),Side(b,'north',z,x0,x1)):
        s.box(0,s.n-1,y+1,y+2,0,0,WIN); s.box(0,s.n-1,y+3,y+3,0,0,WALL); s.box(0,s.n-1,y,y,0,0,WALL)
        for u in(2,s.n-3): s.box(u,u,y+1,y+2,0,0,EDGE)
    b.box(x0,y+3,z+1,x1,y+3,z+4,FR)
def commits(s,u,y0,f,first=1):
    """The history up the wall: a line of light with a dot at every floor."""
    s.box(u-1,u+1,y0,4*f-1,1,1,BK); s.box(u,u,y0,4*f-1,1,1,LIME)
    for i in range(first,f): s.box(u-1,u+1,4*i+1,4*i+3,2,2,WALL); s.p(u,4*i+2,2,LIT)
def lid(b,x0,x1,z0,z1,T):
    for s in(Side(b,'south',z1,x0,x1),Side(b,'north',z0,x0,x1),Side(b,'east',x1,z0,z1),Side(b,'west',x0,z0,z1)):
        s.box(-1,s.n,T,T,1,1,GOLD); s.box(-1,s.n,T+1,T+1,1,1,sl(EDGE)); s.box(0,s.n-1,T+1,T+1,0,0,EDGE)
def branch(f,w=10,D=14):
    b=B(); T=4*f; fa=f-2 if f>4 else f-1; TA=4*fa; x2=w+GAP; X=x2+w-1; back=5
    b.box(-1,-1,-1,X+1,-1,D+back+1,BASE)
    # ---- the branch: the shorter tower, forward, standing on the ground
    z0,z1=back,back+D-1
    F,K,R,L=shell(b,0,w-1,z0,z1,0,TA,FR)
    for s in(F,K,L,R): s.box(0,s.n-1,0,0,0,0,EDGE); ribs(s,(0,s.n-1),4,TA-1,1)
    commits(F,2,4,fa); 
    for i in range(1,fa): room(F,4,4*i,(0,2,3,2)[i%4])
    panelbay(L,1,4,TA,5); glowbay(L,7,4,TA,6); ribs(L,(6,),4,TA-1)
    glowbay(K,1,4,TA,3); panelbay(K,5,4,TA,4); ribs(K,(4,),4,TA-1)
    pane(L,1,5,1,3); L.vents(7,11,1); L.box(7,11,3,3,1,1,WALL); L.box(0,L.n-1,4,4,1,2,WALL)
    pane(R,8,12,1,3); K.box(1,4,1,3,0,0,'waxed_exposed_copper_grate'); K.box(1,4,1,3,-1,-1,GOLD); K.panel(6,1)
    # ---- the main line: the taller tower, set back, up on four thick legs over a lit walk
    F2,K2,R2,L2=shell(b,x2,X,0,D-1,8,T,FR)
    for x in(x2,X-2):
        for z in(0,D-3): b.box(x,0,z,x+2,8,z+2,EDGE); b.box(x,3,z,x+2,3,z+2,GOLD)
    b.box(x2,8,0,X,8,D-1,FR); b.box(x2+1,8,1,X-1,8,D-2,LIT)
    b.box(x2+3,0,4,X-3,7,D-5,WHITE); 
    for s in(Side(b,'south',D-5,x2+3,X-3),Side(b,'north',4,x2+3,X-3),Side(b,'east',X-3,4,D-5),Side(b,'west',x2+3,4,D-5)): s.box(0,s.n-1,0,7,0,0,EDGE); s.box(1,s.n-2,1,6,0,0,WIN); s.box(1,s.n-2,1,6,-1,-1,SHINE)
    for s in(F2,K2,R2): s.box(-1,s.n,8,8,1,1,WALL); ribs(s,(0,s.n-1),9,T-1,1)
    L2.box(0,L2.n-1,8,8,1,1,WALL)
    commits(F2,w-3,9,f,3); glowbay(F2,1,12,T,5); pane(F2,1,5,9,10); 
    for i in range(2,f): room(R2,8,4*i,1 if i==2 else (3,2,0,2)[i%4])
    panelbay(R2,1,9,T,6); panelbay(K2,1,9,T,3); slotbay(K2,5,9,T,4); ribs(K2,(4,),9,T-1)
    # the walls that face each other glow too, beside where the bridges land
    slotbay(R,1,4,TA,4); ribs(R,(5,),4,TA-1,1); glowbay(L2,1,12,T,5); pane(L2,1,5,9,10); ribs(L2,(0,6,L2.n-1),9,T-1,1); panelbay(L2,7,TA,T,6)
    # ---- the bridges, one every other floor, stepping back and forth
    for i in range(2,fa,2): bridge(b,w,x2-1,back+2,4*i)
    lid(b,0,w-1,z0,z1,TA); lid(b,x2,X,0,D-1,T)
    # tops: a landing ring on the branch, the last box of the main line pushed out over the street
    c=(w-1)//2; zc=z0+D//2-1
    b.box(1,TA+1,z0+1,w-2,TA+1,z1-1,EDGE)
    for x in range(1,w-1):
        for z in range(zc-4,zc+5):
            e=abs(2*x-w+1)/2+abs(z-zc)*.0; r=((x-(w-1)/2)**2+(z-zc)**2)**.5
            if 3<=r<4.2: b.p(x,TA+1,z,WALL)
            elif r<1.2: b.p(x,TA+1,z,LIT)
    for x,z in((0,z0),(w-1,z0),(0,z1),(w-1,z1)): b.box(x,TA+2,z,x,TA+3,z,'polished_deepslate_wall'); b.p(x,TA+4,z,GOLD)
    shell(b,x2+1,X-1,3,D+3,T+1,T+5,EDGE); P=[Side(b,'south',D+3,x2+1,X-1),Side(b,'east',X-1,3,D+3),Side(b,'west',x2+1,3,D+3),Side(b,'north',3,x2+1,X-1)]
    for s in P: pane(s,1,s.n-2,T+2,T+4); s.box(0,s.n-1,T+5,T+5,0,1,WALL); [s.box(u,u,T+2,T+4,0,0,EDGE) for u in range(4,s.n-2,4)]
    b.box(x2+2,T+1,D+1,X-2,T+1,D+2,LIT); b.box(x2+1,T+6,3,X-1,T+6,D+3,sl(EDGE))
    # the sign over the street: a branch leaving its line and coming back, lit on both faces
    sx,sz=x2+2,D+1; b.box(sx-1,T+7,sz,sx+6,T+7,sz,EDGE)
    for j,r in enumerate(('OOO....','OOO.OOO','.L..OOO','.L...P.','.LPPPP.','.L.....','OOO....','OOO....')):
        for i,c in enumerate(r): c!='.' and b.p(sx+i,T+15-j,sz,{'O':LIT,'L':LIME,'P':PINK}[c])
    # behind it what keeps the tower running: two coolers, a pipe between them, a lit hatch
    for z in(4,9): b.box(x2+2,T+7,z,x2+4,T+8,z+2,BOX); b.box(x2+2,T+9,z,x2+4,T+9,z+2,td('iron','south','bottom','false')); b.box(x2+5,T+7,z+1,x2+5,T+7,z+1,'waxed_cut_copper')
    b.box(x2+5,T+7,5,x2+5,T+7,10,'waxed_cut_copper'); b.box(X-3,T+7,6,X-2,T+7,8,LIT); b.box(X-3,T+8,6,X-2,T+8,8,WIN)
    b.box(x2+2,T+1,0,x2+2,T+12,0,'polished_deepslate_wall'); b.p(x2+2,T+13,0,'redstone_block'); b.p(x2+2,T+14,0,'waxed_lightning_rod[facing=up]')
    b.box(X-3,T+1,0,X-1,T+3,1,'waxed_cut_copper'); b.box(X-3,T+4,0,X-1,T+4,1,sl(EDGE))
    # ---- street: the door in the branch, and its line painted on under the bridges to the main tower
    m=5; wide_in(F,m,0,3,LIT); F.box(0,w-1,4,4,1,3,FR); F.box(0,w-1,4,4,4,4,WALL);
    b.box(w+3,-1,8,w+3,-1,z1+2,WALL); b.box(m+1,-1,z1+2,w+3,-1,z1+2,WALL); b.box(w+3,-1,8,x2+2,-1,8,WALL)
    # and a second door where that line ends, into the lit hall between the legs
    W=Side(b,'west',x2+3,4,D-5); q=next(u for u in range(W.n) if W.at(u,1,0)[2]==8); way_in(W,q,0,3,'works'); W.p(q,0,1,st(EDGE,'in')); W.p(q,0,-1,EDGE)
    for z in(8,14): b.p(w+3,-1,z,LIT)
    return b
if __name__=='__main__': write(branch(5),'nb5'); write(branch(10),'nb10')
