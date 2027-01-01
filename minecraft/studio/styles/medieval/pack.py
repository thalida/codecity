"""pack.py : each finished house as blocks and labels for the editor: pk/H.run, pk/H.marks"""
import os,collections,subprocess,sys
sys.path.append(os.path.join(os.path.dirname(os.path.abspath(__file__)),'../shared')); from packing import late
os.makedirs('pk',exist_ok=True)
SMALL=('bothy','loft','gable','turret','inn')  # drawn here, as the list of scripts to run first is not the style's own
HERE=os.path.dirname(os.path.abspath(__file__)); draw=lambda s,*a:subprocess.Popen([sys.executable,f'{HERE}/{s}.py',*a])
assert not any([d.wait() for d in [draw(h) for h in SMALL]]+[draw('skin',*SMALL).wait()])
LOW=4 # rows from the ground that stay damp
def rd(f): return {tuple(map(int,l.split(' ',3)[:3])):l.rstrip('\n').split(' ',3)[3] for l in open(f) if l.strip()}
def wall(L,B): return collections.Counter(B[k] for k,l in L.items() if l=='wall color').most_common(1)[0][0]
def backs(B):
    box=[(min(k[i] for k in B)-1,max(k[i] for k in B)+1) for i in range(3)]; s=tuple(a for a,_ in box); out={s}; q=[s]
    six=((1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1)); airy=lambda v:any(t in v for t in('open=true','leaves','carpet','lantern'))
    while q:
        c=q.pop()
        for d in six:
            n=tuple(c[i]+d[i] for i in range(3))
            if n not in out and all(a<=n[i]<=z for i,(a,z) in enumerate(box)) and not(n in B and airy(B[n]) and 'oak_trapdoor[' not in B[n]) and n not in B: out.add(n); q.append(n)
    return sorted({(x-a,y,z-c) for (x,y,z),v in B.items() if v.startswith('dark_oak_stairs') and 'half=top' in v for a,c in((1,0),(-1,0),(0,1),(0,-1)) if (x+a,y,z+c) in out and (x-a,y,z-c) not in out and (x-a,y,z-c) not in B})
EXTRA={'overgrowth','climbing weeds','fallen stones','moss','cobweb'}  # not there when new
FALLS={'worn roof','wall color','window','shutters','loose shutter','bars'}
def steady(B,L):
    """Whatever falls off a ruin, nothing may be left hanging: keeps just enough roof to hold up the rest, and lets go of small things that hang on a wall."""
    import heapq
    six=((1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1)); near=lambda k:[tuple(k[i]+d[i] for i in range(3)) for d in six]
    keep={'worn roof':'rafters'}; low=min(k[1] for k in B); n=[0,0]
    solid={k for k in B if L.get(k) not in EXTRA and 'leaves' not in B[k]}
    held=set()  # a whole floor rests on walls all round, and they never all go
    while True:
        cost={k:0 for k in solid if k[1]<=low+1 or k in held}; came={}; q=[(0,k) for k in cost]; heapq.heapify(q)
        while q:
            c,k=heapq.heappop(q)
            if c>cost[k]: continue
            for m in near(k):
                if m not in solid or L.get(m) in FALLS-set(keep): continue
                w=c+(L.get(m) in keep)
                if w<cost.get(m,1e9): cost[m]=w; came[m]=k; heapq.heappush(q,(w,m))
        loose=[k for k in solid if L.get(k) not in FALLS and cost.get(k,1)]
        far={k for k in loose if k not in cost}; big=set()
        while far:
            part=[far.pop()]
            for k in part: part+=[far.discard(m) or m for m in near(k) if m in far]
            if len(part)>12: big|=set(part)
        if big: held|=big; continue
        for k in list(loose):
            if k not in cost: L[k]='loose beam' if L.get(k)=='beams' else 'loose trim'; n[1]+=1; solid.discard(k); continue
            while k in came:
                if L.get(k) in keep: L[k]=keep[L[k]]; n[0]+=1
                k=came[k]
        if loose: continue
        alone=[k for k in solid if L.get(k) in keep and not any(m in solid and L.get(m) not in FALLS for m in near(k))]
        if not alone: break
        for k in alone: L[k]=keep[L[k]]; n[0]+=1
    for k,v in B.items():
        if v=='water': L[k]='pond'
        if v.startswith('hay_block') and k not in L and L.get(near(k)[2],'loose hay')=='loose hay' and (near(k)[2] not in B or L.get(near(k)[2])=='loose hay'): L[k]='loose hay'
    leaf=sorted(k for k,v in B.items() if '_door' in v and 'trapdoor' not in v)
    for k in leaf: L[k]='second door' if (k[0]-1,k[1],k[2]) in leaf else 'door'
    hung=[k for k,l in L.items() if l=='shutters']; bare=[k for k in hung if not any(m in solid and L.get(m) not in FALLS for m in near(k))]
    for k in bare: L[k]='loose shutter'  # the wall behind it may fall before it would
    print('shutters',len(hung),'on falling wall only',len(bare))
    print('steady: roof kept',n[0],'of',n[0]+sum(l in keep for l in L.values()),'let go',n[1],collections.Counter(B[k].split('[')[0] for k,l in L.items() if l in('loose trim','loose beam')).most_common(5))
for h in (*'ghtkuvowl',*SMALL):
    B,M,old,base=rd(h+'new.txt'),rd(h+'.marks'),rd(h+'.old'),rd(h+'.txt'); L={}
    for k,l in M.items():
        if k not in B:
            if l not in('overgrowth','cobweb'): print(h,'lost',k,l); continue
            B[k]='cobweb' if l=='cobweb' else 'azalea_leaves[persistent=true]'
        if B[k].startswith('chiseled'): l='carved stone'
        if l=='flush window': l='window'
        if l in('stone','rubble') and k[1]<LOW: l='damp stone' if l=='stone' else 'damp rubble'
        if l=='window' and 'bars' in B[k]: l='bars'
        if l in('rubble','damp rubble') and ('[' in B[k] or '_wall' in B[k]): l+=' steps'  # a mix may hold blocks without these forms
        if l: L[k]=l
    for k,v in B.items():
        if v.startswith('iron_bars'): L[k]='bars'
    for k,v in old.items():
        if v=='None':
            if k not in B: continue
            if B[k].startswith('campfire'):
                L[k]='chimney fire'; u=(k[0],k[1]-1,k[2])
                if B.get(u)=='hay_block': L[u]='chimney hay'
            elif 'trapdoor' in B[k]: L[k]='loose shutter'
            else: print(h,'an old spot holds something else now',k,B[k])
        elif k in B or 'trapdoor' in v: continue  # no window is boarded over
        else: B[k]=v; L[k]='climbing weeds' if v.startswith('oak_leaves') else 'fallen stones' if v.startswith('cobblestone_slab') else 'moss' if 'moss' in v else 'overgrowth'
    # the trapdoors around a chimney's fire are no shutters, which the plainer sides leave out
    ring=[k for k,v in B.items() if v.startswith('campfire')]
    for x,y,z in ring:
        for k in((x+a,y+b,z+c) for a in(-1,0,1) for b in(-1,0,1) for c in(-1,0,1)):
            if 'trapdoor' in B.get(k,'') and k not in ring: L[k]='chimney collar'; ring.append(k)
    # the open half of a corner piece in an outside wall gets wall behind it, or you look straight in
    for k in backs(B): B[k]=wall(L,B); L[k]='wall color'
    steady(B,L)
    lo=[min(k[i] for k in B) for i in range(3)]; s=lambda k:' '.join(str(k[i]-lo[i]) for i in range(3))
    # whatever leans on something goes last, so nothing pops off
    open(f'pk/{h}.run','w').write(''.join(f'{s(k)} minecraft:{v}\n' for k,v in sorted(B.items(),key=lambda e:(late(e[1]),e[0][1]))))
    open(f'pk/{h}.marks','w').write(''.join(f'{s(k)} {l}\n' for k,l in L.items()))
    if os.path.exists(h+'.grow'):
        G=eval(open(h+'.grow').read()); T={a:[[p-lo[i],q-lo[i]] for p,q in G[a]] for i,a in enumerate('xyz')}; T['floors']=sorted(f-lo[1] for f in G['floors']); T['below']=G['below']-lo[1]; open(f'pk/{h}.grow','w').write(repr(T)+'\n')
    oak=collections.Counter(k[1]-lo[1] for k,v in B.items() if v=='oak_planks')
    print(h,'low',lo,'size',[max(k[i] for k in B)-lo[i]+1 for i in range(3)],'oak rows',sorted(oak.items()),collections.Counter(L.values()).most_common())
