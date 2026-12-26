"""s.py : the screen. A dark block whose whole front is one lit editor window: colored lines of code, indented, with line numbers. Two floors repeat."""
from nkit import *
import random
from br4 import shell,lit,room
from p4 import panelbay,glowbay,slotbay,ribs,pane,WIN
def screen(f,wide=3,deep=1):
    b=B(); W=7+6*wide; D=20+6*deep; T=4*f; b.box(-1,-1,-1,W+1,-1,D+4,BASE)
    F,K,R,L=shell(b,0,W,0,D,0,f,FR)
    for s in(F,K,R,L): s.box(0,s.n-1,0,0,0,0,EDGE); s.box(0,s.n-1,T+1,T+1,0,0,EDGE); s.box(-1,s.n,T,T,1,1,GOLD if s is not F else FR); s.box(-1,s.n,T+1,T+1,1,1,sl(EDGE))
    for s in(K,R,L):
        for u in(0,s.n-1): s.box(u,u,1,T,0,1,EDGE)
    # ---- the window: a frame of the file's color standing three out, a title bar with three buttons, then lines
    a,z=1,W-1; y0,y1=8,T+5; F.box(a-1,z+1,y0-1,y1+1,1,3,FR); F.box(a-1,z+1,y0-1,y1+1,3,3,WALL); F.box(a,z,y0,y1,3,3,WALL); F.box(a-1,z+1,y0-1,y1+1,3,3,BK); F.box(a,z,y0,y1,3,3,WALL); F.box(a,z,y0,y1,1,1,None)
    F.box(a,z,y1-1,y1,3,3,BK)
    for i,c in enumerate(('red_concrete','yellow_concrete','lime_concrete')): F.p(a+1+2*i,y1-1 if 0 else y1,3,c); F.p(a+1+2*i,y1-1,3,c)
    F.box(a+8,z-2,y1-1,y1-1,3,3,'white_concrete') if z-a>12 else None
    # each line: how far in it starts, and the lengths of its words; the same eight lines come round again
    code=[(0,(3,5,2)),(1,(4,6)),(2,(2,3,4)),(2,(6,2)),(3,(5,)),(1,(3,2,4)),(0,(2,)),None]
    pal=[('white_concrete',BK,LIT),(BK,'white_concrete',GOLD),('white_concrete',LIT,BK),(BK,GOLD,'white_concrete')]
    n=0
    for q in range(y1-4,y0,-2):
        l=code[n%8]; F.p(a,q,3,BK); F.p(a+1,q,3,'gray_stained_glass') if 0 else None
        if l:
            u=a+2+l[0]*max(2,(z-a)//9)
            for w,c in zip(l[1],pal[(n*3+n//4)%4]):
                w=max(w,round(w*(z-a-6)/13))
                for v in range(u,min(u+w,z-1)): F.p(v,q,4,c) if 0 else F.p(v,q,3,c)
                u+=w+1
        n+=1
    F.box(a+2+0,a+3,y0+1,y0+1,3,3,LIT); F.box(z,z,y0+3,y0+6,3,3,'light_gray_concrete')
    # braces that hold it off the wall, a walkway with a rail under it
    for u in(a+1,z-1): F.box(u,u,y0-1,y0-1,1,2,EDGE)
    F.box(a-1,z+1,y0-2,y0-2,1,3,sl('smooth_stone','top')) if 0 else None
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
            s.vents(u,u+4,1) if (j+(s is L))%2 else pane(s,u,u+4,1,2)
            s.box(u,u+4,3,3,1,2,WALL)
        # above: a raised plate of color, then a bay of balconies in front of lit rooms, by turns to the back
        ribs(s,[1+6*j for j in range(1,N)],4,T-1)
        for j in range(N):
            u=2+6*j
            back=s.at(u,1,0)[2]//6 if s.at(u,1,0)[2]<=s.at(u+4,1,0)[2] else s.at(u+4,1,0)[2]//6
            if back!=2: (slotbay if back in(0,3) else panelbay)(s,u,4,T); continue
            for i in range(1,f): room(s,u,4*i,(3*i)%4)
    # the back is the same page seen from behind: long lines of light and long plates of color
    c0,c1=9,K.n-12; low=f-2; TT=4*low  # the back bay stops two floors short of the roof
    for i in range(1,low):
        y=4*i
        pane(K,c0,c1,y+1,y+2); K.box(c0,c1,y,y,1,1,WALL); K.box(c0,c1,y+3,y+3,1,2,WALL)
    for i in range(low):  # the stair turns halfway up, so each floor's piece is the same
        y=4*i
        for q in(0,1): K.p(3+q,y+q,1,st(EDGE,'right')); K.p(4-q,y+2+q,2,st(EDGE,'left')); K.p(4-q,y+1+q,2,sl(EDGE,'top')); K.p(4-q,y+1+q,3,sl(EDGE,'top')); K.p(4-q,y+2+q,3,'iron_bars')
        K.p(4,y,1,sl(EDGE,'top')); K.box(5,6,y+1,y+1,1,3,sl('smooth_stone','top')); K.box(5,6,y+2,y+2,3,3,'iron_bars'); K.p(6,y+2,2,'iron_bars')
        K.box(1,2,y+3,y+3,1,3,sl('smooth_stone','top')); K.box(1,2,y+4,y+4,3,3,'iron_bars')
        for h,part in enumerate(('lower','upper')): K.p(1,y+4+h,0,f'iron_door[facing=in,half={part}]'); K.p(1,y+4+h,-1,None)
        K.p(2,y+5,0,GOLD); K.p(1,y+6,0,EDGE); K.p(2,y+6,0,EDGE); K.p(2,y+4,0,EDGE)
    works(K,K.n-10,K.n-2,TT)
    b.box(-4,TT+1,-4,W+4,T+3,5,None); b.box(0,TT,0,W,TT,5,FR)
    U=Side(b,'north',6,0,W); U.box(0,W,TT+1,T-1,0,0,FR)
    for u in(0,W): U.box(u,u,TT+1,T,0,1,EDGE)
    for i in(low,low+1): y=4*i; pane(U,3,W-3,y+1,y+2); U.box(3,W-3,y+3,y+3,1,2,WALL)
    U.box(3,W-3,TT+4,TT+4,1,1,WALL)
    U.p(1,TT+1,0,'iron_door[facing=in,half=lower]'); U.p(1,TT+2,0,'iron_door[facing=in,half=upper]'); U.p(1,TT+1,-1,None); U.p(1,TT+2,-1,None); U.p(1,TT+3,0,GOLD)
    U.box(-1,W+1,T,T,1,1,GOLD); U.box(-1,W+1,T+1,T+1,1,1,sl(EDGE)); U.box(0,W,T,T,0,0,FR); U.box(0,W,T+1,T+1,0,0,EDGE)
    # the terrace: a lit edge, a rail with a gap where the stair comes up, a fan, a tank and somewhere to sit
    for s in(K,Side(b,'east',W,0,5),Side(b,'west',0,0,5)):
        s.box(-1 if s is not K else 0,s.n if s is not K else W,TT,TT,1,1,GOLD) if s is not K else [s.p(u,TT,1,GOLD) for u in range(7,W+2)]
        for u in range(s.n): (s is K and u<7) or s.p(u,TT+1,0,EDGE+'_wall' if u%6==0 or u==s.n-1 else 'iron_bars')
    b.box(3,TT+1,1,7,TT+2,4,'smooth_stone'); b.box(4,TT+3,2,6,TT+3,3,td('iron','north','bottom','false'))
    b.p(10,TT+1,2,'barrel[facing=up]'); b.p(11,TT+1,2,'potted_azalea_bush'); b.p(W-9,TT+1,2,EDGE); b.p(W-9,TT+2,2,EDGE+'_wall'); b.p(W-9,TT+3,2,LIT)
    # ---- roof: a round of fans, a tank, a small sign, masts
    for x in range(3,W-4,6): b.box(x,T+1,9,x+3,T+2,12,'smooth_stone'); b.box(x+1,T+3,10,x+2,T+3,11,td('iron','north','bottom','false')); b.box(x,T+3,3,x+3,T+3,3,sl('polished_deepslate')) if 0 else None
    for x,z2,h in((W-3,D-3,9),(W-5,D-3,6),(W-3,D-5,5)): b.p(x,T+1,z2,EDGE); b.box(x,T+2,z2,x,T+h,z2,'polished_deepslate_wall'); b.p(x,T+h+1,z2,'redstone_block' if h==9 else 'waxed_lightning_rod[facing=up]')
    for x in(3,W-4):
        for i in range(4): b.p(x,T+1+i,D-5+i,st(EDGE,'south')); i and b.p(x,T+i,D-5+i,EDGE)
        b.box(x,T+1,D-1 if 0 else D-1,x,T+4,D-1,EDGE)
    # a glass room on the roof, hanging out over the side
    x0,x1,z0,z1=W-7,W+3,D-12,D-7; b.box(x0,T+1,z0,x1,T+6,z1,WALL); b.box(x0+1,T+2,z0+1,x1-1,T+5,z1-1,None); b.box(W+1,T+1,z0+1,x1-1,T+1,z1-1,LIT); b.box(x0+2,T+6,z0+2,x1-2,T+6,z1-2,LIT)
    for s in(Side(b,'north',z0,x0,x1),Side(b,'east',x1,z0,z1),Side(b,'south',z1,x0,x1),Side(b,'west',x0,z0,z1)): pane(s,1,s.n-2,T+3,T+4); [s.box(u,u,T+1,T+6,0,0,EDGE) for u in(0,s.n-1)]
    b.box(x0,T+7,z0,x1,T+7,z1,sl(EDGE)); b.box(x1-3,T+7,z0+1,x1-2,T+7,z0+2,'smooth_stone')
    return b
if __name__=='__main__': write(screen(7,4,1),'ns7'); write(screen(12,5,1),'ns12')
