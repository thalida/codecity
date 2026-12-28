"""skin.py NAME... : each finished house in its own colors, new and old, block by block."""
import re,sys,math,random,os
SK={ **{q:('spruce','dark_oak',('deepslate_tile','deepslate_tiles'),('deepslate_brick','deepslate_bricks'),('spruce','spruce_planks'),'yellow') for q in (*'uvowml','bothy','loft','gable','turret','inn')}, 'h':('spruce','dark_oak',('deepslate_tile','deepslate_tiles'),('deepslate_brick','deepslate_bricks'),('spruce','spruce_planks'),'yellow'), 't':('spruce','dark_oak',('deepslate_tile','deepslate_tiles'),('deepslate_brick','deepslate_bricks'),('spruce','spruce_planks'),'yellow'), 'k':('spruce','dark_oak',('deepslate_tile','deepslate_tiles'),('deepslate_brick','deepslate_bricks'),('spruce','spruce_planks'),'yellow'),
 'g':('spruce','dark_oak',('deepslate_tile','deepslate_tiles'),('deepslate_brick','deepslate_bricks'),('spruce','spruce_planks'),'yellow'),
 'f':('spruce','spruce',('deepslate_tile','deepslate_tiles'),('deepslate_brick','deepslate_bricks'),('dark_oak','dark_oak_planks'),'yellow'),
 'e':('stripped_spruce','spruce',('deepslate_tile','deepslate_tiles'),('deepslate_brick','deepslate_bricks'),('spruce','spruce_planks'),'yellow'), # frame log, beam wood, roof, roof's close match, roof edge, chimney, file color
 'a':('dark_oak','dark_oak',('deepslate_tile','deepslate_tiles'),('deepslate_brick','deepslate_bricks'),('spruce','spruce_planks'),'yellow'),
 'b':('dark_oak','dark_oak',('brick','bricks'),('granite','granite'),('dark_oak','dark_oak_planks'),'blue'),
 'c':('dark_oak','dark_oak',('deepslate_brick','deepslate_bricks'),('deepslate_tile','deepslate_tiles'),('dark_oak','dark_oak_planks'),'red'),
 'd':('spruce','spruce',('dark_oak','dark_oak_planks'),('dark_oak','dark_oak_planks'),('cobbled_deepslate','cobbled_deepslate'),'green')}
def noise(seed,size):
    r=random.Random(seed); g={}
    def at(i): 
        if i not in g: g[i]=random.Random(f'{seed}{i}').random()
        return g[i]
    def f(x,y,z):
        c=[x/size,y/size,z/size]; b=[math.floor(v) for v in c]; t=[(v-i)**2*(3-2*(v-i)) for v,i in zip(c,b)]; o=0
        for i in range(8):
            q=[(i>>k)&1 for k in range(3)]; w=1
            for k in range(3): w*=t[k] if q[k] else 1-t[k]
            o+=w*at(tuple(b[k]+q[k] for k in range(3)))
        return o
    return f
def outside(B):
    """Every empty spot that open air reaches."""
    hi=[max(q[i] for q in B)+1 for i in range(3)]; seen={(-1,-1,-1)}; todo=[(-1,-1,-1)]
    while todo:
        q=todo.pop()
        for d in((1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1)):
            c=tuple(a+b for a,b in zip(q,d))
            if c not in seen and c not in B and all(-1<=c[i]<=hi[i] for i in range(3)): seen.add(c); todo.append(c)
    return seen
def lattice(k,B,old,loose):
    """Bars in the stone rooms, a wooden lattice set in the wall above; when old, a loose one is boarded up."""
    if k[1]<4: return 'iron_bars'
    solid=lambda q:q in B and not any(t in B[q] for t in('pane','trapdoor','lantern'))
    n=lambda dx,dz:sum(solid((k[0]+s*dx*i,k[1],k[2]+s*dz*i)) for s in(1,-1) for i in(1,2)); 
    def way(dx,dz): return next((i for i in range(1,30) if (k[0]+dx*i,k[1],k[2]+dz*i) in air),99)  # the shorter way to open air is outside
    f=('south' if way(0,1)<way(0,-1) else 'north') if n(1,0)>=n(0,1) else ('east' if way(1,0)<way(-1,0) else 'west')  # set at the back of the wall, so the window is deep
    return f"{'spruce' if old and loose else 'oak'}_trapdoor[facing={f},half=bottom,open=true]"
def put(v,m): # the same piece in another material
    base,full=m
    if '_trapdoor' in v: return f"{base}_trapdoor[{v.split('[')[1]}"
    if '_stairs' in v or '_slab' in v or '_wall' in v or '_fence' in v:
        n,_,p=v.partition('['); form=n.rsplit('_',1)[1]
        if form in('wall','fence'): form='fence' if base in('spruce','dark_oak','oak') else 'wall'
        return f'{base}_{form}'+('['+p if p else '')
    return full
STONES={'s':('stone_brick','stone_bricks'),'c':('cobblestone','cobblestone'),'mc':('mossy_cobblestone','mossy_cobblestone'),'ms':('mossy_stone_brick','mossy_stone_bricks')}
for h in sys.argv[1:]:
    fr,bm,rf,rf2,ed,col=SK[h]
    fr=os.environ.get('FRAME',fr); bm=os.environ.get('BEAMS',bm); ed=tuple(os.environ['EDGE'].split(',')) if 'EDGE' in os.environ else ed
    if 'ROOF' in os.environ: rf,rf2=(tuple(q.split(',')) for q in os.environ['ROOF'].split(';'))
    B={tuple(map(int,l.split(' ',3)[:3])):l.rstrip('\n').split(' ',3)[3] for l in open(h+'.txt')}
    M={tuple(map(int,l.split(' ',3)[:3])):l.rstrip('\n').split(' ',3)[3] for l in open(h+'.marks')}
    air=outside(B)
    for age in(0,.5,1):
        big,small=noise(h+'p',4.5),noise(h+'q',2.2); O={}
        for k,v in B.items():
            x,y,z=k; l=M.get(k); a=big(*k); s=small(*k)
            r=random.Random(f'{h}{(x,z) if l=="plants" else k}').random(); old=age if r<age or age in(0,1) else 0
            if l=='frame': v=v.replace('dark_oak',fr)
            elif l in('beams','roof boards'): v=v.replace('dark_oak',bm)
            elif l=='wall color': v=f'{col}_terracotta' if col=='yellow' and h>'e' else f'{col}_wool' if not old or a<.5 else f'{col}_concrete'
            elif l in('roof','roof valley','worn roof','rafters'):
                v=put(v,STONES['mc'] if old and l=='roof valley' and s>.3 else rf2 if a>(.5 if old else .6) else rf)
            elif l=='roof edge': v=put(v,STONES['ms'] if old and ed==STONES['s'] and s>.6 else ed)
            elif l in('stone','stone foot'):
                if v.startswith('chiseled'): pass
                elif l=='stone foot': v=put(v,STONES['mc'] if old and s>.5 else STONES['ms'] if old and s>.35 else STONES['s'])
                elif old and s>.3+y*.07: v=put(v,STONES['ms'])
                elif old and s<.34 and v=='stone_bricks': v='cracked_stone_bricks'
            elif l in('chimney','rubble') and old and s>.3+y*.07: v=put(v,STONES['mc'])  # damp climbs from the ground and thins out, whatever the stone
            elif l=='shutters' and h=='d': v=v.replace('spruce','dark_oak')
            elif l=='planter': v='coarse_dirt' if old else 'flowering_azalea_leaves[persistent=true]'
            elif l=='plants' and old: continue
            elif l in('overgrowth','cobweb') and not old: continue
            elif l=='overgrowth': v='azalea_leaves[persistent=true]'
            elif l in('window','loose window'): v=lattice(k,B,old,l=='loose window')
            elif l=='flush window':  # the lattice turned round, level with the posts beside it
                v=lattice(k,B,0,0); n=re.search('facing=(\\w+)',v)[1]; v=v.replace(n,{'north':'south','south':'north','east':'west','west':'east'}[n])
            O[k]=v
        moss={k for k,v in O.items() if M.get(k)=='roof valley' and v.startswith('mossy')}
        near=lambda k:sum((k[0]+i,k[1]+j,k[2]+m) in moss for i in(-1,0,1) for j in(-1,0,1) for m in(-1,0,1))-1
        while lone:=[k for k in moss if near(k)<2]:
            for k in lone: O[k]=put(B[k],rf); moss.discard(k)
        if age and os.path.exists(h+'.old'):
            for l in open(h+'.old').read().split('\n'):
                if not l: continue
                x,y,z,v=l.split(' ',3); c=(int(x),int(y),int(z))
                if age<1 and random.Random(f'{h}{c[0]}{c[2]}').random()>.4: continue
                if v=='None':
                    gone=O.pop(c,'')
                    if gone.startswith('campfire') and O.get((c[0],c[1]-1,c[2]))=='hay_block': O[(c[0],c[1]-1,c[2])]='cobblestone'  # the smoke's hay goes with its fire
                elif c not in O and not v.startswith(('oak_leaves','cobblestone_slab')): O[c]=v
        for k in [k for k,v in O.items() if v=='cobweb' and not any((k[0]+i,k[1]+j,k[2]+m) in O for i,j,m in((1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1)))]: del O[k]
        open(f'{h}{ {0:"new",.5:"mid",1:"old"}[age]}.txt','w').write('\n'.join(f'{x} {y} {z} {v}' for (x,y,z),v in O.items())+'\n')
