"""views.py : reads a saved plot."""
import math,os,re,sys
S=os.path.dirname(os.path.dirname(os.path.abspath(__file__)))+'/build/'
THIN=re.compile(r'_door|carpet|torch|lantern|button|pressure|_sign|flower|short_grass|fern|chain|_pane|lever|ladder|candle|banner|vine|rail|dandelion|poppy|daisy|lichen')
def load(k):
    L=open(S+f'plots/{k}.txt').read().splitlines();return list(map(int,L[0].split())),{tuple(map(int,q[:3])):q[3] for q in (l.split(' ',3) for l in L[1:])}
def clear(B,c,t):
    m=80
    for i in range(1,m):
        p=tuple(math.floor(c[j]+(t[j]-c[j])*i/m) for j in range(3))
        if p==tuple(math.floor(v) for v in t): return True
        if p in B and not THIN.search(B[p]): return False
    return True
