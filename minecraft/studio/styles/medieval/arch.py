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


import random
def leaf(k='azalea'): return f'{k}_leaves[persistent=true]'

def rubble(seed,stone=.5,more=.3,second='cobblestone',last='andesite',first=STONE):
    """Rough stone, mixed in clumps two blocks wide: how much is the first kind, how much more the second, then the last."""
    def f(x,y,z):
        r=random.Random(f'{seed}{x//2}{y}{z//2}').random(); return first if r<stone else second if r<stone+more else last
    return f
def bx(b,y,z,x0,x1):
    """A beam from left to right."""
    for x in range(x0,x1+1): b.p(x,y,z,log(LOG,'x'))
def bz(b,y,x,z0,z1):
    """A beam from front to back."""
    for z in range(z0,z1+1): b.p(x,y,z,log(LOG,'z'))
