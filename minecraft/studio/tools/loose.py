"""loose.py NAME... : groups of blocks touching nothing that stands on the ground"""
import sys
from common import PLOTS
N=[(1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1)]
for n in sys.argv[1:]:
    B={tuple(map(int,l.split(' ',3)[:3])):l.split(' ',3)[3].strip()[10:] for l in open(PLOTS/f'{n}.txt').readlines()[1:] if 'minecraft:light[' not in l}
    left=set(B); G=[]
    while left:
        q=[left.pop()]
        for k in q:
            for d in N:
                c=tuple(a+b for a,b in zip(k,d))
                if c in left: left.discard(c); q.append(c)
        if min(k[1] for k in q)>0: G.append((len(q),q[0],B[q[0]]))
    print(n,'loose groups',len(G),G[:8])
