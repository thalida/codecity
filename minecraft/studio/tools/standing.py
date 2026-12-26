"""standing.py NEW OLD ... : how tall each building still is when ruined, and the biggest things that are gone."""
import sys
from common import PLOTS
L=lambda n:{tuple(map(int,l.split(' ',3)[:3])) for l in open(PLOTS/f'{n}.txt').readlines()[1:] if 'minecraft:light[' not in l}
N=[(1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1)]
for a,b in zip(sys.argv[1::2],sys.argv[2::2]):
    A,B=L(a),L(b); gone=A-B; G=[]
    left=set(gone)
    while left:
        q=[left.pop()]
        for k in q:
            for d in N:
                c=tuple(x+y for x,y in zip(k,d))
                if c in left: left.discard(c); q.append(c)
        G.append((len(q),min(k[1] for k in q),max(k[1] for k in q),q[0]))
    print(a,b,'height',max(k[1] for k in A),'->',max(k[1] for k in B),'gone',round(100*len(gone)/len(A)),'% biggest (blocks, from, to):',sorted(G)[-3:][::-1])
