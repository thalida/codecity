"""pack.py : every grown source as blocks, labels and repeats for the pack writer."""
import os,sys
import shapes as G, neon
from nkit import glow
os.makedirs('pk',exist_ok=True); late=lambda v:any(t in v for t in('trapdoor','door','lantern[','_rod','banner','chain','_wall[','bars','torch','lever','potted','campfire'))
for n,(b,x,z,y,fl,most) in G.SRC.items():
    glow(b,room=0); lo,B=G.norm(b); L=neon.marks(B)
    open(f'pk/{n}.run','w').write(''.join('%d %d %d minecraft:%s\n'%(*k,v) for k,v in sorted(B.items(),key=lambda e:(late(e[1]),e[0][1]))))
    open(f'pk/{n}.marks','w').write(''.join('%d %d %d %s\n'%(*k,l) for k,l in L.items()))
    s=lambda l,i:[(p-lo[i],q-lo[i]) for p,q in l]
    open(f'pk/{n}.grow','w').write(repr({'x':s(x,0),'z':s(z,2),'y':s(y,1),'floors':[f-lo[1] for f in fl],'below':-lo[1]})+'\n'); print(n,len(B))
