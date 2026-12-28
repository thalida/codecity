"""shapes.py : each neon source with its repeats, counted as drawn."""
import sys,os,io,contextlib
HERE=os.path.dirname(os.path.abspath(__file__))+'/'
with contextlib.redirect_stdout(io.StringIO()):
    import nkit; real=nkit.write; nkit.write=lambda *a,**k:None
    import importlib.util as U
    def load(n):
        q=U.spec_from_file_location('neon_'+n,HERE+n+'.py'); k=U.module_from_spec(q); q.loader.exec_module(k); return k
    m,c,p=map(load,('m4','c4','p4')); sys.modules['p4']=p; b5=load('b5'); s,t=map(load,('s4','t4')); q=load('small')
F4=lambda n:[4*i for i in range(n)]
# source, repeats across / back / up, rows where floors start, most floors; all counted as drawn
SRC={'shop':(m.shop(2,(0,1),2),[(14,17),(18,21)],[(7,10)],[(4,7)],[0,4],2),
 'plant':(p.plant(5,3,4),[(1,6),(7,12)],[(7,12),(13,18)],[(8,11),(12,15)],F4(5),8),
 'plant_tall':(p.plant(9,4,4,3),[(7,12),(13,18)],[(7,12),(13,18)],[(20,23),(24,27)],F4(9),14),
 'crates':(c.stack(7),[],[],[(12,19),(20,27)],F4(7),9),
 'crates_even':(c.stack(6),[],[],[(8,15),(16,23)],F4(6),8),
 'branch':(b5.branch(7),[(14,15)],[],[(12,15),(16,19)],F4(7),14),
 'screen':(s.screen(10,3,0),[(16,17)],[],[(16,19),(20,23),(24,27),(28,31)],F4(10),20),
 'racks':(t.racks(22),[],[],[(32,35),(36,39),(40,43),(44,47),(56,59),(60,63),(64,67),(68,71)],F4(22),None),
 'garden':(q.garden(4,3,3),[(8,11),(12,15)],[(4,7)],[(8,11),(12,15)],F4(4),12),
 'hall':(q.hall(2,4,3),[(10,14),(15,19)],[(1,4),(5,8)],[(4,7)],F4(2),4),
 'pod':(q.pod(2),[],[],[(4,7)],F4(2),3),
 'slope':(q.slope(2,3),[(4,7),(8,11)],[],[(4,7)],F4(2),3),
 'rounded':(q.rounded(5,4,3),[(4,7),(8,11)],[(1,4),(5,8)],[(4,7),(8,11),(12,15)],F4(5),None),
 'blade':(q.blade(5,2,3),[(2,4),(5,7)],[(2,5),(6,9)],[(4,7),(8,11),(12,15)],F4(5),None),
 'racks_slim':(t.racks(16,7,14,False),[],[],[(8,11),(12,15),(16,19),(20,23),(32,35),(36,39),(40,43),(44,47)],F4(16),None)}
def norm(b): 
    lo=[min(k[i] for k in b.d) for i in range(3)]; return lo,{tuple(k[i]-lo[i] for i in range(3)):v for k,v in b.d.items()}
