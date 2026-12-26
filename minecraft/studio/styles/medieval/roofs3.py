"""Curved roofs from a list of heights, ridge outward. Where two roofs meet, the higher one wins."""
import math,os
from arch2 import *
OPP={'north':'south','south':'north','east':'west','west':'east'}
def eave(cc,t,h,low,S,f,lip=False):
    """The underside of a gable's edge, following its slope: half slabs where it is shallow, upside-down stairs everywhere else."""
    y=min(cc)
    if h-low<=.5:
        if h%1: cc[t-1]=sl(S,'top')
        return
    cc[y-1]=sl(S,'top') if lip or low%1 else st(S,OPP[f],'top')  # nothing hangs lower than the row next to it
def peak(cc,sides,axis):
    """A gable's peak: a narrow column of trim over the cut end of the ridge beam."""
    if len(sides)==2: cc[min(cc)-1]=log(LOG,axis)
def spike(b,x,z,top):
    """A short post on the tip of the ridge."""
    b.p(x,top+1,z,'cobblestone_wall'); b.p(x,top+2,z,ED+'_fence')
def dormer(b,top,cx,zs,front,peak):
    """A small roof window: wooden cheeks, a lattice over the sill, a pitched roof ending in a thin ridge."""
    for z in range(zs,front+2):
        out=z==front+1
        for dx in(-2,-1,0,1,2):
            y=peak-abs(dx)
            if (top(cx+dx,z) or -9)>=y: continue
            b.p(cx+dx,y,z,sl(ED) if dx==0 else st(ED,'east' if dx<0 else 'west'))
        if (top(cx,z) or -9)<peak: b.p(cx,peak-1,z,sl(ED,'top') if out else EDP)  # the ridge is two slabs thick at the front
        for s,f in((-1,'east'),(1,'west')):  # boards under the steps round off the curve
            for d,y in((1,peak-2),(2,peak-3),(3,peak-3)):
                if d==1 and not out: continue
                if (top(cx+d*s,z) or -9)<y: b.p(cx+d*s,y,z,td(ED,f,'top','false'))
        if out: continue
        if (t:=top(cx,z)) is not None and t<peak-1: b.p(cx,t,z,RFP)  # or light shows through under it, over the step
        for dx in(-1,0,1):
            for y in range((top(cx+dx,z) or peak)+1,peak-1):
                if dx==0 and z<front: continue
                b.p(cx+dx,y,z,PANE if dx==0 else LOG if z==front else BP)
def rear(b,top,cx,cz,front):
    """The same roof window on the slope behind, as high above its foot as the ones in front."""
    T=Side(b,cx,cz,'n'); dormer(T,lambda u,o:top(*T.at(u,o)),0,0,front,top(cx,cz-front)+3)
class Roofs3:
    def __init__(s,b,roofs,lining=BP):
        s.col={}; s.seen={}; s.wet=set(); s.r=roofs; own={}
        for x in range(-12,70):
            for z in range(-12,60):
                c=[(s.h(i,x,z),i) for i in range(len(roofs)) if s.h(i,x,z) is not None]
                if c: own[(x,z)]=max(c,key=lambda t:(t[0],-t[1]))
        s.own=own
        for (x,z),(h,i) in own.items():
            r=roofs[i]; a,d=(z,x-r['c']) if r['axis']=='z' else (x,z-r['c']); e=a in r.get('edge',(r['a0'],r['a1'])); rib=a in r.get('ribs',()); g=(d>0)-(d<0)
            step=lambda q:(x+q,z) if r['axis']=='z' else (x,z+q)
            f=({1:'west',-1:'east',0:'east'} if r['axis']=='z' else {1:'north',-1:'south',0:'south'})[g]
            near=[s.h(i,*step(q)) for q in((g,) if g else(1,-1))]; near=[n for n in near if n is not None]
            low=min(near) if near else h-(.5 if h%1 else 1)  # the lowest course thins out to a lip
            S_,B_=(ED,EDP) if e or rib or d==0 or not near else (RF,RFP); cc={}; t=math.floor(h)
            if h%1: cc[t]=sl(S_)
            elif not near: cc[t-1]=sl(S_,'top')
            elif h-low<=.5 or d==0: cc[t-1]=B_
            else: cc[t-1]=st(S_,f)
            for y in range(math.floor(low),min(cc)): cc[y]=B_
            s.seen[(x,z)]=min(cc); y=min(cc)-1
            if near and not e and (x,y,z) not in b.d: cc[y]=lining
            elif near and e and d: eave(cc,t,h,low,S_,f,s.h(i,*step(2*g)) is None)
            s.col[(x,z)]=(max(cc),cc,e,0)
        for (x,z),(h,i) in own.items():
            r=roofs[i]; d=x-r['c'] if r['axis']=='z' else z-r['c']; cc,e=s.col[(x,z)][1:3]
            if e and d==0:
                q=[(x-1,z),(x+1,z)] if r['axis']=='z' else [(x,z-1),(x,z+1)]
                peak(cc,[s.col[c][1] for c in q if c in s.col],r['axis'])
        for (x,z),(t,cc,e,_) in s.col.items():
            for y,v in cc.items(): b.p(x,y,z,v)
    def h(s,i,x,z):
        r=s.r[i]; a,d=(z,x-r['c']) if r['axis']=='z' else (x,z-r['c']); P=r['neg'] if d<0 else r['pos']
        if not r['a0']<=a<=r['a1'] or abs(d)>=len(P): return None
        v=r['sag'](a); k=d==0; return round((P[abs(d)]+v*k)*2)/2  # only the ridge moves, so the slopes stay clean
    def top(s,x,z): return s.col.get((x,z),(None,))[0]
    def under(s,x,z,ex,ez): return min(s.seen[(x,z)],s.seen.get((ex,ez),99))
def sag(a0,a1,up=.5,down=0):
    """The ridge has settled in the middle, but still stands above both slopes."""
    def f(a):
        t=abs((a-a0)/(a1-a0)*2-1); return up if t>.45 else down
    return f
def sway(a0,a1,up):
    """A deep, even sag: low in the middle, sweeping up to both tips in half steps."""
    return lambda a:round(2*up*abs((a-a0)/(a1-a0)*2-1)**2)/2
def tips(a0,a1,up):
    """A level ridge that lifts in half steps at both tips, so a longer roof is still even."""
    return lambda a:max(0,up-.5*min(abs(a-a0),abs(a1-a)))
def rise(end,up):
    """A level ridge whose tip lifts over its last few blocks."""
    return lambda a:max(0,up-.5*abs(end-a))
def join(b,lo,hi):
    """Runs a lower roof into a higher one: it shows wherever it stands taller, and carries on until the slope covers it."""
    r=lo.r[0]; z=r['axis']=='z'; over=lambda c,h:(hi.h(0,*c) or -9)<h
    for (x,q),(t,cc,_,_) in list(lo.col.items()):
        h=lo.h(0,x,q)
        if over((x,q),h):
            for y,v in cc.items(): b.p(x,y,q,v)
        if (q if z else x)!=r['a0']: continue
        for a in range(r['a0']-1,r['a0']-9,-1):
            c=(x,a) if z else (a,q)
            if not over(c,h): break
            for y,v in cc.items():
                if y>=math.floor(hi.h(0,*c))-1: b.p(c[0],y,c[1],v)
def corner(dx,dz):
    """A hip's corner stair turns with the roof."""
    return '' if abs(dx)!=abs(dz) or not dx else ',shape=outer_right]' if (dx>0)==(dz>0) else ',shape=outer_left]'
class Hip:
    """A four-sided roof, heights from the middle outward."""
    def __init__(s,b,cx,cz,P,wall,lining=BP):
        s.col={}; s.seen={}; s.wet=set(); n=len(P)
        for x in range(cx-n+1,cx+n):
            for z in range(cz-n+1,cz+n):
                dx,dz=x-cx,z-cz; d=max(abs(dx),abs(dz)); h=P[d]; low=P[d+1] if d+1<n else h-.5; e=d==n-1
                f=('west' if dx>0 else 'east') if abs(dx)>=abs(dz) else ('north' if dz>0 else 'south'); S_,B_=(ED,EDP) if e else (RF,RFP); cc={}; t=math.floor(h)
                if h%1: cc[t]=sl(S_)
                elif e: cc[t-1]=sl(S_,'top')
                elif h-low<=.5 or d==0: cc[t-1]=B_
                else: cc[t-1]=st(S_,f)[:-1]+(corner(dx,dz) or ']')
                for y in range(math.floor(low),min(cc)): cc[y]=B_
                s.seen[(x,z)]=min(cc); y=min(cc)-1
                if d<=wall and (x,y,z) not in b.d: cc[y]=lining
                s.col[(x,z)]=(max(cc),cc,e,0)
                for y,v in cc.items(): b.p(x,y,z,v)
    def top(s,x,z): return s.col.get((x,z),(None,))[0]

def shaftback(b,cx,cz,d,y0,y1):
    """The panels of a square shaft go one block behind its timbers. Bays that stand out keep their opening."""
    for y in range(y0,y1+1):
        for i,j in((0,1),(0,-1),(1,0),(-1,0)):
            for u in range(-d+1,d):
                at=lambda o:(cx+(u if j else i*o),y,cz+(u if i else j*o))
                v=b.d.get(at(d))
                if v is None: continue
                if v in(WALL,PANE): b.p(*at(d-1),v if abs(u)<d-1 else WALL); b.p(*at(d),None)
                elif b.d.get(at(d-1)) is None: b.p(*at(d-1),WALL)
class Side:
    """Draws on one side of a tower as if it were the front: x along it, z out from the middle."""
    def __init__(s,b,cx,cz,side):
        s.b,s.cx,s.cz,s.s=b,cx,cz,side
        s.t={'s':{},'n':{'south':'north','north':'south'},'e':{'south':'east','north':'west','east':'south','west':'north'},'w':{'south':'west','north':'east','east':'south','west':'north'}}[side]
    def at(s,u,o): return {'s':(s.cx+u,s.cz+o),'n':(s.cx+u,s.cz-o),'e':(s.cx+o,s.cz+u),'w':(s.cx-o,s.cz+u)}[s.s]
    def p(s,u,y,o,v):
        x,z=s.at(u,o)
        if v: v=__import__('re').sub(r'facing=(\w+)',lambda m:'facing='+s.t.get(m[1],m[1]),v); v=v.replace('axis=x','axis=z') if s.s in 'ew' and 'axis=x' in v else v.replace('axis=z','axis=x') if s.s in 'ew' else v
        s.b.p(x,y,z,v)
