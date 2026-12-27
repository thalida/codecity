"""Drafting helpers: they only write block lists to place by hand-made design files."""
import os,sys; sys.path.append(os.path.join(os.path.dirname(os.path.abspath(__file__)),'../shared'))
from kit import *
STONE,STB='stone_bricks','stone_brick'; LOG,BM='dark_oak_log','dark_oak'; WALL='white_wool'
RF,RFP='spruce','spruce_planks'; ED,EDP='cobbled_deepslate','cobbled_deepslate'; FL='oak_planks'; PANE='glass_pane'; SH='spruce'
OUT={'front':'south','back':'north','left':'west','right':'east'}; IN={'front':'north','back':'south','left':'east','right':'west'}

def side(face,x0,x1,z0,z1):
    """(u,y,out) -> x,y,z on one face of a box; out counts blocks out from the box edge."""
    return {'front':lambda u,y,o:(u,y,z1+o),'back':lambda u,y,o:(u,y,z0-o),
            'left':lambda u,y,o:(x0-o,y,u),'right':lambda u,y,o:(x1+o,y,u)}[face]
def along(face): return ('west','east') if face in('front','back') else ('north','south')
def ax(face): return 'x' if face in('front','back') else 'z'

def bay(b,P,face,u0,u1,y,h,kind):
    """Dress one space between two posts. The frame is at out 0 and the wall at out -1."""
    p=lambda u,yy,o,v:b.p(*P(u,yy,o),v); lo,hi=along(face); m=(u0+u1)/2; ms=sorted({int(m),int(m+.5)}); t=y+h
    if kind in 'xXw':
        p(u0,t,0,st(BM,lo,'top')); p(u1,t,0,st(BM,hi,'top'))
    if kind in 'xX':
        p(u0,y+1,0,st(BM,lo)); p(u1,y+1,0,st(BM,hi))
    if kind in 'wX':
        for u in ms:
            for yy in range(y+1,t): p(u,yy,-1,PANE)
            p(u,t,0,sl(BM,'top'))
            if kind=='w': p(u,y,1,td(SH,OUT[face],'top','false'))
    if kind=='W':
        for u in range(u0+1,u1):
            for yy in range(y+1,t+1): p(u,yy,-1,PANE)
        for u in range(u0,u1+1): p(u,y+1,0,sl(BM)); p(u,t,0,sl(BM,'top'))
        p(u0,t,0,st(BM,lo,'top')); p(u1,t,0,st(BM,hi,'top'))
    if kind=='s':
        for u in ms:
            for yy in range(y+1,t): p(u,yy,-1,PANE)
        for u,f in((ms[0]-1,lo),(ms[-1]+1,hi)):
            for yy in range(y+1,t): p(u,yy,0,td(SH,OUT[face]))
        for u in ms: p(u,t,0,sl(BM,'top')); p(u,y,1,td(SH,OUT[face],'top','false'))

def timber(b,x0,x1,z0,z1,y,h,px,pz,kinds,top=True):
    """A framed floor: beam at y, h rows of panels, beam above."""
    b.box(x0+1,y,z0+1,x1-1,y,z1-1,FL); b.box(x0+2,y+1,z0+2,x1-2,y+h,z1-2,None)
    for face in OUT:
        P=side(face,x0,x1,z0,z1); posts=px if face in('front','back') else pz; a,c=posts[0],posts[-1]
        for u in range(a,c+1):
            for yy in ((y,y+h+1) if top else (y,)): b.p(*P(u,yy,0),log(LOG,ax(face)))
        for u in range(a+1,c):
            for yy in range(y+1,y+h+1): b.p(*P(u,yy,-1),WALL)
    for face in OUT:
        P=side(face,x0,x1,z0,z1); posts=px if face in('front','back') else pz
        for u in posts:
            for yy in range(y+1,y+h+1): b.p(*P(u,yy,0),LOG)
        for (u,v),k in zip(zip(posts,posts[1:]),kinds[face]): bay(b,P,face,u+1,v-1,y,h,k)
    if top: b.box(x0+1,y+h+1,z0+1,x1-1,y+h+1,z1-1,FL)

def brackets(b,x0,x1,z0,z1,y,px,pz,faces=('front','back','left','right')):
    """Under a floor that steps out by one: a beam end and a stair under each post."""
    for face in faces:
        P=side(face,x0,x1,z0,z1); axis='z' if ax(face)=='x' else 'x'
        for u in (px if ax(face)=='x' else pz):
            b.p(*P(u,y,1),log(LOG,axis)); b.p(*P(u,y-1,0),st(BM,IN[face],'top'))

def stone(b,x0,x1,z0,z1,h,windows,piers=()):
    """A stone ground floor with a stepped foot. windows: (face,u)."""
    b.box(x0,0,z0,x1,h,z1,STONE); b.box(x0+1,1,z0+1,x1-1,h,z1-1,None); b.box(x0+1,0,z0+1,x1-1,0,z1-1,FL)
    for face in OUT:
        P=side(face,x0,x1,z0,z1); a,c=(x0,x1) if ax(face)=='x' else (z0,z1)
        for u in range(a,c+1): b.p(*P(u,0,1),st(STB,IN[face]))
    for x in (x0-1,x1+1):
        for z in (z0-1,z1+1):
            b.p(x,0,z,STONE)
            for y in range(1,h+1): b.p(x,y,z,STB+'_wall')
    for face,u in piers:
        P=side(face,x0,x1,z0,z1); b.p(*P(u,0,1),STONE)
        for y in range(1,h): b.p(*P(u,y,1),STB+'_wall')
    for face,u in windows:
        P=side(face,x0,x1,z0,z1); lo,hi=along(face)
        for y in range(2,h): b.p(*P(u,y,0),PANE)
        b.p(*P(u,1,1),sl('polished_andesite','top'))

def door(b,x,z,w=1):
    """A doorway in the front wall at z, framed, with steps."""
    b.p(x,1,z,'spruce_door[facing=north,half=lower]'); b.p(x,2,z,'spruce_door[facing=north,half=upper]')
    for u in (x-1,x+1):
        for y in (1,2): b.p(u,y,z,LOG)
    for u in (x-1,x,x+1): b.p(u,3,z,log(LOG,'x'))
    b.p(x-1,3,z+1,st(BM,'west','top')); b.p(x+1,3,z+1,st(BM,'east','top')); b.p(x,3,z+1,sl(BM,'top'))
    for u in (x-1,x,x+1): b.p(u,0,z+1,sl(STB,'top')); b.p(u,0,z+2,st(STB,'north'))

class Roofs:
    """Several pitched roofs; where they meet, the higher one is kept, with no holes between."""
    def __init__(s,b): s.b=b; s.col={}; s.skip=set()
    def gable(s,axis,a0,a1,l0,l1,y,kick=2,ends=(1,1),step=2,studs=3):
        n=(a1-a0)/2
        def row(d):
            return (y+d,1) if d<=kick else (y+kick+1+(d-kick-1)*step,step)
        for l in range(l0,l1+1):
            edge=(l==l0 and ends[0]) or (l==l1 and ends[1]); S,B=(ED,EDP) if edge else (RF,RFP)
            for a in range(a0,a1+1):
                d=min(a-a0,a1-a); low=a-a0<a1-a; mid=a-a0==a1-a
                f=('south' if low else 'north') if axis=='x' else ('east' if low else 'west')
                g=('north' if low else 'south') if axis=='x' else ('west' if low else 'east')
                y0,k=row(d); c={}
                if mid:
                    c={y0-1:B,y0:B}; 
                    if edge: c[y0+1]=S+'_wall'
                    elif studs!=99: c[y0+1]=sl(ED)
                    top=y0
                else:
                    for i in range(k-1): c[y0+i]=B
                    c[y0+k-1]=st(S,f); top=y0+k-1
                if edge and d: c[min(c)-1]=st(S,g,'top') if not mid else st(S,'south' if axis=='x' else 'east','top')
                key=(l,a) if axis=='x' else (a,l)
                if key not in s.col or s.col[key][0]<top or (s.col[key][0]==top and mid): s.col[key]=(top,c,bool(edge),d)
    def pyramid(s,x0,x1,z0,z1,y,kick=1,step=2):
        def row(d): return (y+d,1) if d<=kick else (y+kick+1+(d-kick-1)*step,step)
        for x in range(x0,x1+1):
            for z in range(z0,z1+1):
                dx,dz=min(x-x0,x1-x),min(z-z0,z1-z); d=min(dx,dz); y0,k=row(d); c={}
                hip=dx==dz; f=('east' if x-x0<x1-x else 'west') if dx<dz else ('south' if z-z0<z1-z else 'north')
                S,B=(ED,EDP) if d==0 else (RF,RFP)
                mid=2*d==min(x1-x0,z1-z0)
                for i in range(k-1): c[y0+i]=B
                if mid: c[y0]=B; c[y0+1]=B; c[y0+2]=ED+'_wall'; c[y0+3]='lightning_rod'
                elif hip: c[y0+k-1]=sl(S)
                else: c[y0+k-1]=st(S,f)
                top=max(c)
                if (x,z) not in s.col or s.col[(x,z)][0]<top: s.col[(x,z)]=(top,c,d==0,d)
    def top(s,x,z): return s.col[(x,z)][0] if (x,z) in s.col else None
    def under(s,x,z):
        t=s.col.get((x,z)); return min(t[1]) if t else None
    def build(s):
        b=s.b
        for (x,z),(top,c,edge,d) in s.col.items():
            for y,v in c.items(): b.p(x,y,z,v)
            if edge or d==0: continue
            ns=[s.top(x+i,z+j) for i,j in((1,0),(-1,0),(0,1),(0,-1))]; ns=[n for n in ns if n is not None]
            for y in range(min(ns+[min(c)]),min(c)): 
                if (x,y,z) not in b.d: b.p(x,y,z,RFP)
    def wall(s,cells,y):
        """Fill a gable from row y up to the roof; returns nothing, keeps what is there."""
        for x,z in cells:
            u=s.under(x,z)
            if u is None: continue
            for yy in range(y,u): 
                if (x,yy,z) not in s.b.d: s.b.p(x,yy,z,WALL)

def gable_frame(b,R,face,x0,x1,z0,z1,y,panes=2):
    """Frame a gable end: a king post, a collar beam and a window each side of the post."""
    P=side(face,x0,x1,z0,z1); a,c=(x0,x1) if ax(face)=='x' else (z0,z1); m=(a+c)//2
    lim=lambda u:R.under(P(u,0,0)[0],P(u,0,0)[2])
    R.wall([(P(u,0,-1)[0],P(u,0,-1)[2]) for u in range(a+1,c)],y)
    for yy in range(y,lim(m)): b.p(*P(m,yy,0),LOG)
    lo,hi=along(face); w=(c-a)//2
    for u in range(a+1,c):
        if u!=m and lim(u)>y+3: b.p(*P(u,y+3,0),log(LOG,ax(face)))
    for d in (1,2):
        for u,f in((m-d,hi),(m+d,lo)):
            if d==1 and lim(u)>y+2:
                for yy in range(y,y+panes): b.p(*P(u,yy,-1),PANE)
                b.p(*P(u,y+panes,0),st(BM,f,'top'))
def chimney(b,x0,x1,z0,z1,y0,y1):
    C='cobblestone'; b.box(x0,y0,z0,x1,y1,z1,C)
    for x in(x0,x1):
        for z in(z0,z1): b.p(x,y1+1,z,C+'_wall')
def lamps(b,xs,z,ys):
    for x in xs:
        for y in ys: b.p(x,y,z,'lantern[hanging=true]')

import random
def leaf(k='azalea'): return f'{k}_leaves[persistent=true]'
def greens(b,spots,seed=1):
    """Leaves in window boxes and trailing below, where there is room."""
    r=random.Random(seed)
    for x,y,z in spots:
        k=r.choice(['azalea','azalea','flowering_azalea'])
        for i in range(r.choice([1,1,2,3])):
            q=b.d.get((x,y-i,z),'')
            if y-i<0: break
            if i==0 or not q: b.p(x,y-i,z,leaf(k))
            else: break
def boxes(b): return sorted(k for k,v in b.d.items() if v.startswith(SH+'_trapdoor') and 'open=false' in v)
def lanterns(b,spots):
    for x,y,z in spots:
        if (x,y,z) not in b.d and (x,y+1,z) in b.d: b.p(x,y,z,'lantern[hanging=true]')
def dress(b,seed,frame=None,roof=None,edge=None,mix=None,stone=None):
    """The same swaps a palette makes in the game, so a draft can be judged in its own colors."""
    r=random.Random(seed)
    for k,v in list(b.d.items()):
        if frame: v=v.replace('dark_oak_log',frame+'_log').replace('dark_oak_',frame+'_') if v.startswith('dark_oak') else v
        if roof and v.startswith(RF) and not any(t in v for t in('trapdoor','door','fence','leaves')):
            m=roof if not mix or r.random()>.14 else mix
            v=v.replace('spruce_planks',m[1]).replace('spruce_',m[0]+'_')
        if edge and v.startswith(ED): v=v.replace(ED+'_',edge[0]+'_') if v!=ED else edge[1]
        if stone and v.startswith('stone_brick'):
            q=r.random()
            if v==STONE: v='cobblestone' if q<.18 else 'andesite' if q<.3 else 'mossy_stone_bricks' if q<.34 else v
            elif q<.15: v=v.replace('stone_brick_','cobblestone_')
        b.d[k]=v
def clear_piers(b,x0,x1,z0,z1,h):
    """Corner stones that lean in, for a floor with nothing above to carry."""
    for x,f in((x0-1,'east'),(x1+1,'west')):
        for z in(z0-1,z1+1):
            for y in range(1,h+1): b.p(x,y,z,None)
