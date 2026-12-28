"""What the small houses share: how their stone and timber is laid."""
import random
import arch2
from roofs3 import *
from grow import *
arch2.light=lambda b:None  # no lamps inside: write.py lights the windows and fills the rooms
C='cobblestone'; HUNG='lantern[hanging=true]'; AZ,FL_AZ=leaf('azalea'),leaf('flowering_azalea')
def rubble(seed,stone=.5):
    def f(x,y,z):
        r=random.Random(f'{seed}{x//2}{y}{z//2}').random(); return STONE if r<stone else C if r<stone+.3 else 'andesite'
    return f
def bx(b,y,z,x0,x1):
    for x in range(x0,x1+1): b.p(x,y,z,log(LOG,'x'))
def bz(b,y,x,z0,z1):
    for z in range(z0,z1+1): b.p(x,y,z,log(LOG,'z'))
def post(b,x,y,z,h=3):
    for q in range(y,y+h): b.p(x,q,z,LOG)
def door(b,x,z):
    b.p(x,1,z,'spruce_door[facing=north,half=lower]'); b.p(x,2,z,'spruce_door[facing=north,half=upper]')
def pane(b,x,z,*ys):
    for y in ys: b.p(x,y,z,PANE)
def shutters(b,xs,z,ys,f='south'):
    for x in xs:
        for y in ys: b.p(x,y,z,td(SH,f))
def flue(b,fire,pot,y):
    """A chimney's top too near the plot's edge for a collar: a fire on hay, a pot beside it. Returns what goes when the fire dies."""
    b.p(fire[0],y,fire[1],'hay_block'); b.p(fire[0],y+1,fire[1],'campfire[lit=true,signal_fire=true,facing=west]')
    b.p(pot[0],y,pot[1],C); b.p(pot[0],y+1,pot[1],C+'_wall'); return {(fire[0],y+1,fire[1]):None}
class Hat:
    """A round pointed roof, ring by ring from its edge up. Each ring is (reach, reach along both ways together, step aside)."""
    def __init__(s,b,cx,cz,y,rings):
        s.col={}; ring=lambda i:{(a+rings[i][2],c) for a in range(-5,6) for c in range(-5,6) if max(abs(a),abs(c))<=rings[i][0] and abs(a)+abs(c)<=rings[i][1]} if i<len(rings) else set()
        for i,(_,_,o) in enumerate(rings):
            for a,c in ring(i):
                f=('west' if a>o else 'east') if abs(a-o)>=abs(c) else ('north' if c>0 else 'south'); k=(cx+a,cz+c)
                v=RFP if (a,c) in ring(i+1) or (a,c)==(o,0) else sl(ED) if i==0 else st(RF,f)
                b.p(k[0],y+i,k[1],v); s.col.setdefault(k,(0,{},i==0 and v!=RFP,1))[1][y+i]=v
        s.col={k:(max(cc),cc,e,d) for k,(_,cc,e,d) in s.col.items()}
    def top(s,x,z): return s.col.get((x,z),(None,))[0]
def ends(b,R,x0,x1,z0,z1,fill=WALL):
    """Closes the two ends of a ridge along x with wall, up to the roof, one block behind the posts."""
    for x in(x0,x1):
        for z in range(z0,z1+1):
            for y in range(min(R.seen.values())-1,R.seen[(x,z)]):
                if (x,y,z) not in b.d: b.p(x,y,z,fill)
