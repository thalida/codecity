from arch import *
import arch as A, random
BP='dark_oak_planks'
def bay2(b,P,face,u0,u1,y,h,kind):
    """Curved braces under the beams, framed small windows, plain color between."""
    p=lambda u,yy,o,v:b.p(*P(u,yy,o),v); m=(u0+u1)/2; ms=sorted({int(m),int(m+.5)}); lo,hi=along(face)
    for k in kind:
        if k=='k': p(u0,y+h,0,st(BM,lo,'top')); p(u1,y+h,0,st(BM,hi,'top'))
        if k=='f': p(u0,y+1,0,st(BM,lo)); p(u1,y+1,0,st(BM,hi))
        if k=='|':
            for u in ms:
                for i in range(h): p(u,y+1+i,0,LOG)
        if k=='-':
            for u in range(u0,u1+1): p(u,y+1,0,sl(BM))
        if k in 'wl':
            for u in ms:
                for yy in range(y+(1 if k=='l' else 2),y+h+1): p(u,yy,-1,PANE)
                p(u,y+h,0,sl(BM,'top'))
                if k=='w': p(u,y+1,0,st(BM,IN[face],'top'))
        if k=='b':
            for u in ms: p(u,y,1,td(SH,OUT[face],'top','false')); p(u,y+1,1,leaf('azalea') if u==ms[0] else leaf('flowering_azalea'))
A.bay=bay2
class Roofs2(Roofs):
    def gable(s,axis,a0,a1,l0,l1,y,kick=2,ends=(1,1),step=2,studs=3,hip=(None,None)):
        super().gable(axis,a0,a1,l0,l1,y,kick,ends,step,studs)
        def row(d): return (y+d,1) if d<=kick else (y+kick+1+(d-kick-1)*step,step)
        for e,(h,le,di) in enumerate(((hip[0],l0,1),(hip[1],l1,-1))):
            if h is None: continue
            for k in range(0,(a1-a0)//2+1):
                l=le+di*k
                for a in range(a0,a1+1):
                    d=min(a-a0,a1-a)
                    if d<=h+k: continue
                    y0,r=row(h+k); f=(('east' if di>0 else 'west') if axis=='x' else ('south' if di>0 else 'north'))
                    S,B_=(ED,EDP) if k==0 else (RF,RFP)
                    c={y0+i:B_ for i in range(r-1)} if k else {}; c[y0+r-1]=st(S,f)
                    s.col[(l,a) if axis=='x' else (a,l)]=(y0+r-1,c,k==0,d)
def frame_gable(b,R,face,x0,x1,z0,z1,y,win=1,collar=3):
    P=side(face,x0,x1,z0,z1); a,c=(x0,x1) if ax(face)=='x' else (z0,z1); m=(a+c)//2; lo,hi=along(face)
    lim=lambda u:R.under(P(u,0,0)[0],P(u,0,0)[2])
    R.wall([(P(u,0,-1)[0],P(u,0,-1)[2]) for u in range(a+1,c)],y)
    free=lambda u,yy:yy<lim(u) and P(u,yy,0) not in b.d
    for u in range(a+1,c):
        if lim(u)>y+collar: b.p(*P(u,y+collar,0),log(LOG,ax(face)))
    for yy in range(y+(collar if win else 0),lim(m)): b.p(*P(m,yy,0),LOG)
    if win:
        for yy in (y,y+1,y+2): b.p(*P(m,yy,-1),PANE)
        for u in(m-1,m+1):
            for yy in range(y,y+collar): b.p(*P(u,yy,0),LOG)
        for u,f in((m-2,hi),(m+2,lo)):
            if free(u,y+collar-1): b.p(*P(u,y+collar-1,0),st(BM,f,'top'))
    for u,f in((m-1,hi),(m+1,lo)):
        if free(u,y+collar+1): b.p(*P(u,y+collar+1,0),st(BM,f))
TR='polished_andesite'
def arch_door(b,x,z):
    """A deep arch of paler stone: the door sits one block back in it, up two steps, with a lamp each side."""
    b.p(x,1,z,'spruce_door[facing=north,half=lower]'); b.p(x,2,z,'spruce_door[facing=north,half=upper]')
    for u in(x-1,x+1):
        for y in(1,2,3): b.p(u,y,z,STONE)
    b.p(x,3,z,STONE)
    for u,f in((x-1,'west'),(x+1,'east')):
        for y in(0,1): b.p(u,y,z+1,TR)
        b.p(u,2,z+1,TR); b.p(u,3,z+1,st(TR,'east' if f=='west' else 'west'))
    b.p(x,3,z+1,TR); b.p(x,2,z+1,None); b.p(x,1,z+1,None); b.p(x,0,z+1,sl(TR,'top'))
    for u in(x-1,x,x+1): b.p(u,0,z+2,st(TR,'north'))
    for u in(x-1,x+1): b.p(u,1,z+2,'lantern') if 0 else None
def arch_window(b,face,x0,x1,z0,z1,u):
    P=side(face,x0,x1,z0,z1); lo,hi=along(face)
    for i in(-1,1):
        b.p(*P(u+i,0,1),STONE); b.p(*P(u+i,1,1),TR); b.p(*P(u+i,2,1),st(TR,hi if i<0 else lo))
    b.p(*P(u,1,0),PANE); b.p(*P(u,2,0),PANE); b.p(*P(u,0,1),STONE); b.p(*P(u,1,1),None); b.p(*P(u,2,1),sl(TR,'top'))
def webs(b,spots):
    for q in spots:
        if q not in b.d and any((q[0]+i,q[1]+j,q[2]+k) in b.d for i,j,k in((1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1))): b.p(*q,'cobweb')
def growth(b,spots):
    for q in spots:
        if q not in b.d: b.p(*q,leaf('spruce'))
def light(b):
    """Hangs a lamp in every inside space that is still dark."""
    from collections import deque
    N=[(1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1)]; add=lambda k,d:(k[0]+d[0],k[1]+d[1],k[2]+d[2])
    see=('pane','leaves','cobweb','trapdoor','lantern','fence','wall','slab','stairs','door'); lo=[min(k[i] for k in b.d)-2 for i in range(3)]; hi=[max(k[i] for k in b.d)+2 for i in range(3)]
    free=lambda k:all(lo[i]<=k[i]<=hi[i] for i in range(3)); out={tuple(lo)}; q=deque(out)
    while q:
        k=q.popleft()
        for d in N:
            n=add(k,d)
            if n not in out and n not in b.d and free(n): out.add(n); q.append(n)
    while 1:
        lit={k:15 for k,v in b.d.items() if v.startswith('lantern')}; q=deque(lit)
        while q:
            k=q.popleft()
            for d in N:
                n=add(k,d)
                if lit[k]>1 and free(n) and lit.get(n,0)<lit[k]-1 and (n not in b.d or any(t in b.d[n] for t in see)): lit[n]=lit[k]-1; q.append(n)
        dark=[(x,y,z) for x in range(lo[0],hi[0]) for y in range(lo[1],hi[1]) for z in range(lo[2],hi[2]) if (x,y,z) not in b.d and (x,y,z) not in out and not lit.get((x,y,z))]
        if not dark: return
        m=[sum(k[i] for k in dark)/len(dark) for i in range(3)]
        up=[k for k in {*dark,*lit} if k not in b.d and k not in out and add(k,(0,1,0)) in b.d and lit.get(k,0)<8] ; b.p(*min(up,key=lambda k:sum((k[i]-m[i])**2 for i in range(3))),'lantern[hanging=true]')
def worn(b,Rs):
    """Slates that can fall away when a house is a ruin, and the boards under them. Every third board along the roof stays, as a rafter, and so does all that carries something else."""
    out={}
    for R in Rs:
        for (x,z),(t,cc,e,d) in R.col.items():
            near=[R.col.get((x+i,z+j)) for i in(-1,0,1) for j in(-1,0,1)]
            if e or any(n is None or n[2] for n in near): continue
            y0=min(cc); roofy=lambda v:v is None or v.startswith((RF,ED)) or v==BP
            if not all(roofy(b.d.get((x+i,y,z+j))) for i in(-1,0,1) for j in(-1,0,1) for y in range(y0-1,t+3)): continue
            if any('lantern' in b.d.get((x,q,z),'') for q in(y0-1,y0-2,y0-3)): continue
            f=next((v for v in cc.values() if 'facing' in v),'')
            way=R.r[0]['axis'] if hasattr(R,'r') and len(R.r)==1 else 'x' if 'north' in f or 'south' in f else 'z' if f else None
            if way is None: continue
            rafter=(x if way=='x' else z)%3==0
            for y in cc:  # the lowest is the boarding
                v=b.d.get((x,y,z),'')
                if v.startswith(RF): out[(x,y,z)]='rafters' if rafter else 'worn roof'
                elif v==BP and not rafter: out[(x,y,z)]='roof boards'
    return out
def ruin(b):
    """What gathers at the foot of a ruin: weeds climbing the wall and stones that fell from it. Nothing within three blocks of a door."""
    import random
    lo=[min(k[i] for k in b.d) for i in range(3)]; hi=[max(k[i] for k in b.d) for i in range(3)]; out={}
    doors=[k for k,v in b.d.items() if '_door' in v]; full=lambda v:v and not any(t in v for t in('stairs','slab','leaves','trapdoor','fence','lantern','bars','barrel','door','carpet','_wall'))
    open_=lambda x,z:not any((x,y,z) in b.d and full(b.d[(x,y,z)]) for y in range(0,3))
    for x in range(lo[0],hi[0]+1):
        for z in range(lo[2],hi[2]+1):
            if (x,0,z) in b.d or not open_(x,z) or any(abs(x-k[0])<4 and abs(z-k[2])<4 and k[1]<4 for k in doors): continue
            by=[(x+i,z+j) for i,j in((1,0),(-1,0),(0,1),(0,-1)) if full(b.d.get((x+i,0,z+j)))]
            if not by: continue
            r=random.Random(f'ruin{x}/{z}').random()
            if r<.4:
                for y in range(0,1+int(r*15)):
                    if (x,y,z) in b.d or not any(full(b.d.get((a,y,c))) for a,c in by): break
                    out[(x,y,z)]='oak_leaves[persistent=true]'
            elif r<.55: out[(x,0,z)]='cobblestone_slab[type=bottom]'
    return out
def finish(b,Rs,name):
    """Writes the blocks and, beside them, which spots get which label by hand."""
    light(b); b.write(name+'.txt'); mn=[min(k[i] for k in b.d) for i in range(3)]; M=[]; val=set()
    for R in Rs:
        val|=getattr(R,'wet',set())
        for (x,z),(t,c,e,d) in R.col.items():
            up=lambda i,j:(R.top(x+i,z+j) or -99)>t
            if not e and d and (up(1,0) or up(-1,0)) and (up(0,1) or up(0,-1)): val|={(x,y,z) for y in c}
    W_=worn(b,Rs); b.old={**ruin(b),**getattr(b,'old',{})}
    for (x,y,z),v in b.d.items():
        n=v.split('[')[0]
        l=('frame' if n==LOG else 'beams' if n in('dark_oak_stairs','dark_oak_slab','dark_oak_planks') else 'wall color' if n==WALL
           else 'flush window' if n==PANE and (x,y,z) in getattr(b,'flush',()) else 'loose window' if n==PANE and (x*7+z*5)%4==0 else 'window' if n==PANE
           else 'stone foot' if n.startswith('stone_brick') and y==0 else 'stone' if n.startswith('stone_brick') or n.startswith('chiseled')
           else 'door stone' if n.startswith(TR) else 'rubble' if n.startswith('cobblestone') or n in('stone','andesite') else 'roof valley' if (x,y,z) in val and n.startswith(RF) else 'roof' if n in('spruce_stairs','spruce_planks','spruce_slab')
           else 'roof edge' if n.startswith(ED) else 'overgrowth' if n=='spruce_leaves' else 'planter' if n=='oak_leaves' else 'plants' if n.endswith('leaves') else 'cobweb' if n=='cobweb' else 'shutters' if n=='spruce_trapdoor' else None)
        if l!='roof valley': l=W_.get((x,y,z),l)
        if l: M.append(f'{x-mn[0]} {y-mn[1]} {z-mn[2]} {l}')
    open(name+'.old','w').write('\n'.join(f'{x-mn[0]} {y-mn[1]} {z-mn[2]} {v}' for (x,y,z),v in getattr(b,'old',{}).items() if all(q>=m for q,m in zip((x,y,z),mn)))+'\n')
    open(name+'.marks','w').write('\n'.join(M)+'\n')

def bend(b,face,at,y,a,c):
    """Curved corners under a beam in a plain panel. `at` is the frame's plane; the wall color goes on behind them."""
    x=face in('west','east'); inn={'west':1,'east':-1,'north':1,'south':-1}[face]; lo,hi=('north','south') if x else ('west','east')
    for u,f in((a,lo),(c,hi)):
        b.p(*((at,y,u) if x else (u,y,at)),st(BM,f,'top')); q=(at+inn,y,u) if x else (u,y,at+inn)
        if q not in b.d: b.p(*q,WALL)
TOP=__import__('os').environ.get('TOP','stone')
def shaft(x,y,z):
    """Chimney stone: mostly cobble, with andesite of the same tone in patches two or three blocks big."""
    import random
    return 'andesite' if random.Random(f'c{(x+y//3)//2}/{y//2}/{(z+y//3)//2}').random()<.32 else 'cobblestone'
def smoke(b,x0,x1,z0,z1,y):
    """The chimney's top: hay with a fire on it, tucked behind a wooden collar, pots standing on the rest. Returns what goes when the fire dies."""
    for x in range(x0-1,x1+2):
        for z in range(z0-1,z1+2):
            dx=(x>x1)-(x<x0); dz=(z>z1)-(z<z0)
            if not(dx or dz): b.p(x,y+1,z,'cobblestone'); b.p(x,y+2,z,'cobblestone_wall'); continue
            f={(1,0):('west','east'),(-1,0):('east','west'),(0,1):('north','south'),(0,-1):('south','north')}.get((dx,dz))
            if TOP=='stone': f and b.p(x,y,z,st('cobblestone',f[0],'top'))
            elif f: b.p(x,y,z,td(SH,f[1]))
            if f: b.p(x,y+1,z,td(SH,f[1]))
    b.p(x1,y,z0,'hay_block'); b.p(x1,y+1,z0,'campfire[lit=true,signal_fire=true,facing=west]'); b.p(x1,y+2,z0,None); return {(x1,y+1,z0):None}
def setback(b,face,at,y0,y1):
    """Moves the plain wall of one side a block in, so its posts and beams stand out from it. A panel with something built against it stays."""
    x=face in('west','east'); d={'west':1,'east':-1,'north':1,'south':-1}[face]; c=lambda u,y,o:(o,y,u) if x else (u,y,o)
    here={((k[2] if x else k[0]),k[1]) for k,v in b.d.items() if (k[0] if x else k[2])==at and y0<=k[1]<=y1 and v in(WALL,PANE)}; n=0
    while here:
        part=[here.pop()]
        for u,y in part:
            for m in((u+1,y),(u-1,y),(u,y+1),(u,y-1)):
                if m in here: here.discard(m); part.append(m)
        out=[b.d.get(c(u,y,at-d),'') for u,y in part]; inn=[b.d.get(c(u,y,at+d)) for u,y in part]
        if any(v and not v.startswith((SH,'cobweb')) and not(v.startswith(BM) and c(u,y+1,at-d) in b.d) for (u,y),v in zip(part,out)) or any(v not in(None,WALL) for v in inn): continue
        for (u,y),v in zip(part,out):
            s=v.startswith((SH,'cobweb')); b.p(*c(u,y,at+d),b.d[c(u,y,at)]); b.p(*c(u,y,at),v if s else None)  # brackets hang from the beam above
            if s: b.p(*c(u,y,at-d),None)
            n+=1
    print('set back',face,at,n)
