"""write.py OUT : writes a style's pack files (labels, palettes, buildings) the way the editor saves them, from pk/."""
import heapq,gzip,hashlib,multiprocessing,re,json,sys,os,shutil
sys.dont_write_bytecode=True; OUT=sys.argv[1]; PACK=os.environ['PACK']; HERE=os.environ['STYLE']+'/'
sys.path.insert(0,HERE); import importlib; look=importlib.import_module(PACK); BUILDINGS,LABELS,PALETTES,ERA=(getattr(look,k) for k in('BUILDINGS','LABELS','PALETTES','ERA'))
from backs import plain
from nbt import state,tag
from packing import Ints
from ruins import BAND,BUSH,CLEAR,CLIMBS,CLUMP,CRUMBLES,DIMS,DOWN,DRY,EARTH,FALLING,FALLS,FAR,GREEN,GREEN_ROAD,HANGS,LEAVES,LIGHTS,MOSSY,NOOK,OVERGROWN,RISING,SHORTEST,THICK,THIN,TIPS,UP,WEBS,WEB_ROOM
NEXT=PALETTES.pop('Next',None)  # what parts turn into on the way to the next style, which no building is made of
ROADS=getattr(look,'ROAD_LABELS',[]); STREETS=getattr(look,'STREETS',{})
def marker(at,says): return {'pos':[v+.5 for v in at],'blockPos':list(at),'nbt':{'id':'minecraft:marker','data':{'codecity':says}}}
GLOWS=('lantern','froglight','bulb[lit=true','glowstone','end_rod','torch','campfire[','shroomlight','light[')
SIDES=((1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1))
GLASS='cyan_stained_glass'  # drawn in cyan, the way every part in the file's color is
LIGHT='minecraft:pearlescent_froglight'; BACK='minecraft:black_concrete'
# Blocks you can see past, so what is behind them stays as drawn.
PARTIAL=('stairs','slab','fence','_wall','pane','bars','door','chain','lantern','button','carpet','rod','candle','leaves','grate','banner','sign','campfire','torch','ladder','anvil','glass','light[')
OWN=('patch','all')  # what a row says besides its blocks: how many change together, and whether all of it is gone from a ruin
STAGES=('new','worn','grown','gone')  # what a block goes through as it wears, and what moss makes of it. The mod says when
ON_SHOW=('crystal','vine')  # what may stand right behind glass, to be looked at
WAYS={(1,0,0):'east',(-1,0,0):'west',(0,0,1):'south',(0,0,-1):'north',(0,1,0):'up',(0,-1,0):'down'}
def covers(v,way):
    """Whether a step or half slab still covers the whole side of the block it is on this way from."""
    toward=WAYS[tuple(-a for a in way)]; low='=bottom' in v
    if '_slab[' in v or '_stairs[' in v and toward in('up','down'): return toward==('down' if low else 'up')
    return '_stairs[' in v and f'facing={toward}' in v
def seams(grow):
    """Which slices may come to stand next to which once a building grows: for each axis, what may follow a slice and what may come before it."""
    out=[]
    for a in 'xyz':
        after={}; runs=[]
        for p,q in sorted(grow.get(a) or ()):  # spans right beside each other are versions of one part, and all of them can be left out
            if runs and runs[-1][-1][1]==p-1: runs[-1].append((p,q))
            else: runs.append([(p,q)])
        for run in runs:
            for k in(run[0][0]-1,*(q for _,q in run)): after.setdefault(k,set()).update((run[-1][1]+1,*(p for p,_ in run)))
        before={}
        for k,all_ in after.items():
            for o in all_: before.setdefault(o,set()).add(k)
        out.append((after,before))
    return out
def windows(B,M,grow):
    """All glass without a label of its own in the file's color, a white glow right behind it, and solid black everywhere else inside."""
    lo=[min(k[i] for k in B)-1 for i in range(3)]; hi=[max(k[i] for k in B)+1 for i in range(3)]
    side=lambda k:[tuple(a+b for a,b in zip(k,d)) for d in SIDES]; near=lambda k:all(lo[i]<=k[i]<=hi[i] for i in range(3))
    unseen=lambda c:B.get(c,'').startswith('minecraft:light['); empty=lambda c:c not in B or B[c]=='minecraft:air'; air=lambda c:empty(c) or unseen(c)
    out={tuple(lo)}; q=[tuple(lo)]
    for k in q:  # a drawn light can fill a gap in a wall, so the way out never leads through one into a room
        for c in side(k):
            if near(c) and air(c) and c not in out and (unseen(c) or not unseen(k)): out.add(c); q.append(c)
    for k,v in B.items():
        if 'glass' in v and k not in M or M.get(k)=='window': B[k]=f'minecraft:{GLASS}'+('' if v.endswith('glass') else '_pane'); M[k]='window'
    panes=[k for k in B if M.get(k)=='window']
    glows=[k for k,v in B.items() if any(g in v for g in GLOWS) and 'campfire' not in v]
    back={c for k in panes if any(o in out for o in side(k)) for c in side(k) if near(c) and c not in out and (air(c) or c in glows)}
    # A lamp with something on every side of it and above is inside, even if an opening lets you look in.
    solid=[k for k in B if not air(k)]; rows=[{},{},{}]
    for k in solid:
        for i in range(3): rows[i].setdefault(k[:i]+k[i+1:],[]).append(k[i])
    def inside(k):
        ends=[rows[i].get(k[:i]+k[i+1:],[]) for i in range(3)]
        return max(ends[1],default=k[1])>k[1] and all(min(e,default=k[i])<k[i]<max(e,default=k[i]) for i,e in enumerate(ends) if i!=1)
    for k in glows:  # a lamp nobody sees from outside goes, and one set in a floor becomes more floor
        shines=any('glass' in B.get(c,'') and M.get(c)!='window' and any(o in out for o in side(c)) for c in side(k))  # through a hologram
        if k in back or shines or any(c in out for c in side(k)) and not inside(k): continue
        walls=[c for c in side(k) if c in B and c not in glows and M.get(c)!='window' and '[' not in B[c]]
        B.pop(k); M.pop(k,None)
        if len(walls)>1: w=max(walls,key=lambda c:sum(B[c]==B[o] for o in walls)); B[k]=B[w]; M.update({k:M[w]} if w in M else {})
    for k in back: B[k]=LIGHT; M[k]='window light'
    # Everything nobody can see from outside is black: the rooms, their floors and the backs of the walls.
    full=lambda c:not empty(c) and not any(p in B[c] for p in PARTIAL) and ('[' not in B[c] or '[axis=' in B[c])
    shown=lambda c:not near(c) or c in out or c in B and not full(c) and M.get(c) not in('window','window light')
    edges=seams(grow)
    def beside(k):
        """What may stand around a block, and on which side: parts that repeat also meet others than in the drawing."""
        for d in SIDES:
            i=next(i for i in range(3) if d[i])
            for at in {k[i]+d[i]}|edges[i][d[i]<0].get(k[i],set()): yield k[:i]+(at,)+k[i+1:],d
    bare=lambda k:any(shown(c) and not covers(B.get(c,''),d) for c,d in beside(k))
    rooms={c for x in range(lo[0],hi[0]) for y in range(lo[1],hi[1]) for z in range(lo[2],hi[2]) if (c:=(x,y,z)) not in out and empty(c)}
    hidden_=lambda:{k for k in B if full(k) and not bare(k)}
    # Whatever was drawn right behind the glass makes room for the light too, where that opens no way out.
    behind=lambda k:{tuple(2*a-b for a,b in zip(k,c)) for c in side(k) if shown(c)}
    buried=hidden_(); flush={c for k in panes for c in behind(k)}&(buried|rooms)
    for k in flush: B[k]=LIGHT; M[k]='window light'
    # A pane no light can go behind, as at a corner of the frame, would stay dark: it is more of what is behind it.
    blind={k:c for k in panes if not any(M.get(c)=='window light' for c in side(k)) for c in sorted(behind(k)) if c in B and full(c) and not any(s in M.get(c,'') for s in ON_SHOW)}
    for k,c in blind.items():
        B[k]=B[c]; M.pop(k)
        if c in M: M[k]=M[c]
    hidden=(rooms|hidden_())-flush-back
    for k in hidden: B[k]=BACK; M.pop(k,None)
    # A pane with nothing beside it is only half as wide, so its light would show: there it is a whole block.
    holds=lambda c,d:full(c) or c in B and (any(p in B[c] for p in('stained_glass','_bars','type=double')) or B[c].split('[')[0].endswith('_wall') or covers(B[c],d))
    half={k for k in panes if M.get(k)=='window' and B[k].endswith('_pane') and any(M.get((k[0]+a,k[1],k[2]+c))=='window light' and not all(holds((k[0]+d,k[1],k[2]+b),(d,0,b)) for d,b in((c,a),(-c,-a))) for a,_,c in SIDES if a or c)}
    for k in half: B[k]=f'minecraft:{GLASS}'
    # Filling that ends up in the open, as where a smaller plot leaves out a part, is more of the nearest block of the building.
    later=lambda c:DIMS.get(M.get(c),{}).get('new')==['air']  # a cobweb is not there yet on a new building
    open_={tuple(lo)}; q=[tuple(lo)]
    for k in q:
        for c in side(k):
            if near(c) and (air(c) or later(c)) and c not in open_: open_.add(c); q.append(c)
    # A step or a half slab at the outside lets you look past it. Behind bars it is meant to be dark.
    past=lambda c,d:('_stairs' in B.get(c,'') or '_slab' in B.get(c,'')) and not covers(B[c],d) and any(o in open_ for o in side(c))
    bare={k for k in hidden if any(c[1]>=grow['below'] and (c in open_ or not near(c) or past(c,d)) for c,d in beside(k))}
    solid=lambda c:c in B and full(c) and not later(c) and c not in hidden and M.get(c) not in('window','window light') and not any(g in B[c] for g in GLOWS) and not any(s in M.get(c,'') for s in ON_SHOW)
    def nearest(k):
        for far in range(1,max(h-l for l,h in zip(lo,hi))):
            for d in((0,1,0),*SIDES):
                if solid(c:=tuple(a+b*far for a,b in zip(k,d))): return c
    for k,c in [(k,nearest(k)) for k in bare]:
        if c: B[k]=B[c]; M.update({k:M[c]} if c in M else {})
    return (len(panes),'panes',len(back)+len(flush),'lights',len(blind),'closed',len(half),'widened',len(bare),'covered',len(hidden),'black'),out
def scattered(k):
    """A steady number up to 1 for a spot, so a drawing always comes out the same."""
    return (int.from_bytes(hashlib.md5(repr(k).encode()).digest()[:4],'big')+1)/2**32
STANDS=('_wall','_fence','_rod','flower_pot','potted_','lantern','candle')
def footing(B):
    """Fills in the half slab under anything that stands on it, which would leave it floating half a block up."""
    stands=lambda v:any(v.split('[')[0].endswith(t) or t=='potted_' and t in v for t in STANDS) and 'hanging=true' not in v and 'facing=down' not in v
    low=[k for k,v in B.items() if '_slab' in v and 'type=top' not in v and 'type=double' not in v and stands(B.get((k[0],k[1]+1,k[2]),''))]
    for k in low: B[k]=B[k].split('[')[0]+'[type=double]'
    return len(low),'footings'
def bushes(B,M,out,street):
    """Bushes for old age, creeping down from the roof and up from the ground in clumps, clear of windows and doors."""
    size=[max(k[i] for k in B) for i in range(3)]
    wall=lambda c:B.get(c,'minecraft:air')!='minecraft:air' and not any(p in B[c] for p in PARTIAL if p not in('stairs','slab'))
    held=lambda x,y,z:[(x+a,z+c) for a,_,c in SIDES if (a or c) and wall((x+a,y,z+c))]
    doors={(k[0]+a,k[1]+b,k[2]+c) for k,v in B.items() if '_door[' in v for a in range(-2,3) for b in(-1,0,1) for c in range(-2,3)}
    free=lambda x,y,z:(k:=(x,y,z)) in out and k not in B and k not in doors and 0<=x<=size[0] and 0<=z<=size[2] and y>=street and not any(M.get((x+a,y+b,z+c))=='window' for a,b,c in SIDES)
    tops={}
    for x,y,z in B: tops[x,z]=max(y,tops.get((x,z),0))
    new={}
    def creep(x,y,z,step,n):
        for i in range(n):
            if not free(x,y+i*step,z) or not held(x,y+i*step,z): break
            new.setdefault((x,y+i*step,z),'creeping bush' if i<=n//TIPS else 'bush tips')
    for x in range(size[0]+1):
        for z in range(size[2]+1):
            clump=(x//CLUMP,z//CLUMP); each=scattered((x,z,'long'))
            if scattered((*clump,'up'))<UP: creep(x,street,z,1,SHORTEST[0]+round(CLIMBS*each*scattered((*clump,'high'))+each))
            if scattered((*clump,'down'))<DOWN:  # from as high as a wall beside it goes, or right under the eaves
                y=max((min(tops[c],tops.get((x,z),size[1]+1)-1) for c in((x+a,z+b) for a,_,b in SIDES if a or b) if c in tops),default=0)
                while y>street+CLEAR and not (free(x,y,z) and held(x,y,z)): y-=1
                if y>street+CLEAR: creep(x,y,z,-1,SHORTEST[1]+round(HANGS*each*scattered((*clump,'low'))))
    for k,l in new.items(): B[k]=BUSH; M[k]=l
    ring=lambda ks:{(k[0]+a,k[1]+b,k[2]+c) for k in ks for a,b,c in SIDES}
    close=ring(new); green=0
    for k in close|{c for c in ring(close) if scattered(c)<THIN}:
        if M.get(k)=='wall color' and not any(p in B[k] for p in PARTIAL): M[k]='mossy wall'; green+=1
        elif (l:=M.get(k)) in MOSS and k in B and (l in SHAPED or not any(p in B[k] for p in PARTIAL)): M[k]='mossy '+l; green+=1
    return len(new),'leaves',green,'mossy'
def growth(B,M,out,street):
    """Moss and leaves for old age, spreading over the walls from damp places: up from the ground, and down from ledges and the edges of roofs.
    It finds its own way along the wall, slower where that is dry, with leaves where it is oldest and only mossy stone at its tips.
    Every side and height gets as much of it as any other, so a building looks equally old from everywhere, and so do two beside each other."""
    size=[max(k[i] for k in B) for i in range(3)]; full=lambda c:B.get(c,'minecraft:air')!='minecraft:air' and not any(p in B[c] for p in PARTIAL)
    doors={(k[0]+a,k[1]+b,k[2]+c) for k,v in B.items() if '_door[' in v for a in range(-2,3) for b in(-1,0,1,2) for c in range(-3,4)}
    ring=lambda k:[(k[0]+a,k[1]+b,k[2]+c) for a,b,c in SIDES]
    grown=lambda c:M.get(c) in('creeping bush','bush tips'); open_=lambda c:c in out and (c not in B or grown(c))
    skin={k for k in B if k[1]>=street and full(k) and not grown(k) and M.get(k)!='window' and any(map(open_,ring(k)))}
    parts={}; of={}
    for k in skin:
        of[k]=[((a,c),(k[1]-street)//BAND) for a,b,c in SIDES if not b and open_((k[0]+a,k[1],k[2]+c))]
        for part in of[k]: parts.setdefault(part,set()).add(k)
    isgreen=lambda k:str(M.get(k)).startswith('mossy') or any(grown(c) for c in ring(k))
    have={part:sum(map(isgreen,ks)) for part,ks in parts.items()}
    near=[(a,b,c) for a in(-1,0,1) for b in(-1,0,1) for c in(-1,0,1) if 0<abs(a)+abs(b)+abs(c)<3]; new=green=0
    def spread(s,low,far,part):
        """One growth, which stops once its own wall has enough."""
        nonlocal new,green
        cost={}; todo=[(0,s)]
        while todo and have[part]<GREEN*len(parts[part]):
            spent,k=heapq.heappop(todo)
            if k in cost: continue
            cost[k]=spent; was=isgreen(k); l=M.get(k); to='mossy wall' if l=='wall color' else 'mossy '+l if l in MOSS else None
            if to: M[k]=to; green+=1
            if spent<=far*LEAVES:
                for c in ring(k):
                    if c in B or c not in out or c in doors or c[1]<street or not all(0<=n<=most for n,most in zip(c,size)) or any(M.get(o)=='window' for o in ring(c)): continue
                    beside=[o for o in ring(c) if o in skin and o!=k and not isgreen(o)]
                    B[c]=BUSH; M[c]='creeping bush' if spent<far*THICK else 'bush tips'; new+=1
                    for o in beside:
                        for other in of[o]: have[other]+=1
            if not was and isgreen(k):
                for other in of[k]: have[other]+=1
            for a,b,c in near:
                to=(k[0]+a,k[1]+b,k[2]+c); step=(RISING if low else FALLING)[(b>0)-(b<0)]
                if to in skin and to not in cost and (then:=spent+step*(DRY+scattered((to,'dry'))))<=far: heapq.heappush(todo,(then,to))
    for part,ks in sorted(parts.items()):
        ground=lambda k:k[1]<=street+1
        damp=[k for k in ks if ground(k) or (above:=(k[0],k[1]+1,k[2])) in out and above not in B]
        # Where a stretch has nothing damp of its own, it comes down from the one over it.
        starts=sorted(damp or [k for k in ks if k[1]==max(o[1] for o in ks)],key=lambda k:scattered((k,'start')))
        for s in starts:
            if have[part]>=GREEN*len(ks): break
            if not isgreen(s): spread(s,ground(s),FAR[0]+(FAR[1]-FAR[0])*scattered((s,'far')),part)
    return new,'leaves',green,'mossy, of',len(skin)
def webs(B,M,out,street,grow):
    """Cobwebs for old age: on the outside, clear of doorways, and most of all in corners and under ledges."""
    goes={l for p in PALETTES.values() for l,r in p['blocks'].items() if staged(l,r).get('gone')}|{'window','window light','wall color'}
    # A web hangs on something whole that never falls away, or it would end up in the air.
    solid=lambda c:B.get(c,'minecraft:air')!='minecraft:air' and M.get(c) not in goes and not any(p in B[c] for p in PARTIAL)
    holds=lambda c:B.get(c,'minecraft:air')!='minecraft:air' and (M.get(c)=='window' or not any(p in B[c] for p in PARTIAL if p not in('stairs','slab')))
    size=[max(k[i] for k in B) for i in range(3)]; spots=[]
    for k in out:
        x,y,z=k; near=[(x+a,y+b,z+c) for a,b,c in SIDES]
        if k in B or y<street or not(0<=x<=size[0] and 0<=z<=size[2]) or any('_door[' in B.get(c,'') for c in near) or not any(map(solid,near)): continue
        walls=sum(any(holds((x+a*i,y,z+c*i)) for i in(1,-1)) for a,c in((1,0),(0,1)))
        above=holds((x,y+1,z)) and M.get((x,y+1,z)) not in goes; below=holds((x,y-1,z))
        # Whole bunches come first, a few spots short of full, so there is clear wall between them.
        if (walls or above or below) and scattered(k)<WEB_ROOM: spots.append((scattered((x//CLUMP,y//CLUMP,z//CLUMP,'web'))/(1+NOOK*(walls>1)+NOOK*above+(walls>0 and (below or y==street))),k))
    new=[k for _,k in sorted(spots)[:round(len(spots)/WEB_ROOM*WEBS/100)]]
    for k in new: B[k]='minecraft:cobweb'; M[k]='cobweb'
    return len(new),'cobwebs'
def building(src,about,version):
    rows=[l.rstrip('\n').split(' ',3) for l in open(f'pk/{src}.run')]; B={tuple(map(int,r[:3])):r[3] for r in rows}
    M={tuple(map(int,(r:=l.rstrip('\n').split(' ',3))[:3])):r[3] for l in open(f'pk/{src}.marks')}
    assert all(min(k[i] for k in B)>=0 for i in(0,2)),(src,'has blocks left of or behind its corner')
    grow=eval(open(f'pk/{src}.grow').read()); below=grow['below']  # the building's marker stands on the street
    said=plain(B,M,look.PLAIN) if hasattr(look,'PLAIN') else ()
    low=(*said,*footing(B)); said,out=windows(B,M,grow); print('  drew',src,*low,*said,*bushes(B,M,out,below),*growth(B,M,out,below),*webs(B,M,out,below,grow))
    for k,v in B.items():
        if k not in M and 'lantern' in v: M[k]='old lamp'
    assert set(M)<=set(B),(src,'has labels on spots without a block')
    missing={l for l in M.values()}-set(LABELS)-set(DIMS)-{'mossy '+l for l in MOSS}-{'wall color','window','mossy wall'}; assert not missing,(src,missing)
    # a drawing may be wider than its blocks: empty room beside them moves the building on its plot
    size=[max(max(k[i] for k in B)+1,n) for i,n in enumerate(grow.get('size',(0,0,0)))]
    return saved(B,M,size,below,about,version)
def saved(B,M,size,below,about,version):
    past=[k for k in (*B,*M) if any(not 0<=c<n for c,n in zip(k,size))]; assert not past,('blocks past the edge',past[:5])
    order=lambda k:(k[1],k[2],k[0]); pal=[]; blocks=[]
    for k in sorted(B,key=order):
        if B[k] not in pal: pal.append(B[k])
        blocks.append({'pos':list(k),'state':pal.index(B[k])})
    return {'size':size,'palette':[state(s) for s in pal],'blocks':blocks,
        'entities':[marker((0,below,0),{'building':about})]+[marker(k,{'label':M[k]}) for k in sorted(M,key=order)],'DataVersion':version}
def road(draw,version):
    """A piece of street. It is saved as it's drawn: it has no inside, and says itself what comes with age."""
    r=draw(); assert not (gone:={l for l in r.marks.values()}-set(ROADS)-set(LABELS)-{'wall color','window'}),gone
    size=[max(max(k[i] for k in r.blocks)+1,n) for i,n in enumerate((r.wide,1,r.deep))]
    return saved(r.blocks,r.marks,size,r.below,r.about(Ints),version)
def shares(l):
    even=[c if isinstance(c,tuple) else (c,None) for c in l]; left=100-sum(p or 0 for _,p in even); n=sum(p is None for _,p in even)
    out=[(b,p if p is not None else left//n) for b,p in even]; assert sum(p for _,p in out)==100,l; return out
def choices(l): return [{'block':b,'percent':p} for b,p in shares(l)]
def green(block):
    """What a block turns into when it gets mossy, or None for what moss doesn't grow on."""
    if 'stone_brick' in block and 'black' not in block and 'end_' not in block: return 'mossy_stone_bricks'
    if any(t in block for t in('cobble','andesite','tuff','smooth_stone')) or block=='stone': return 'mossy_cobblestone'
    return 'moss_block' if any(t in block for t in('calcite','quartz','sandstone','brick','planks','log','deepslate','blackstone','mud','concrete')) else None
MOSS={}  # each label that can go mossy, and what it becomes in each palette
for l in LABELS:
    rows=[p['blocks'].get(l,{}) for p in PALETTES.values()]; drawn=next((b for b,o in getattr(look,'BY',{}).items() if o==l),None)
    if all((b:=shares(r['new'])[0][0] if r.get('new') else drawn) and green(b) for r in rows): MOSS[l]=[shares(r['new'])[0][0] if r.get('new') else drawn for r in rows]
GATHERS=('moss_block','moss_carpet','leaf_litter','fern','azalea','petals','wildflowers','mushroom')
PATHS=re.compile(r'(road|edge|path|lane)\b|(door path|wayside plants|bed plants|flowers|plot ground)$')
PAVING=re.compile(r'(road|edge|path|lane)\b|door path$')
LOOSE=('packed_mud','mud','gravel','coarse_dirt','rooted_dirt','moss_block','moss_carpet','leaf_litter')
def swept(label,ages):
    """A brand-new street has whole paving and nothing lying on it: mud, gravel and leaves only come with wear."""
    whole=[(b,p) for b,p in shares(ages.get('new') or []) if not b.startswith(LOOSE)] if PAVING.match(label) and ages.get('new') else []
    if not whole: return ages
    kept=sum(p for _,p in whole); even=[(b,p*100//kept) for b,p in whole]
    even[0]=(even[0][0],even[0][1]+100-sum(p for _,p in even)); return {**ages,'new':even}
SHAPED={l for l,rows in MOSS.items() if all('mossy_' in green(b) for b in rows)}  # moss itself has no stairs or slabs
def whole(parts):
    """Shares as whole numbers that still add up to 100."""
    all_=sum(p for _,p in parts); out=[(b,round(p*100/all_)) for b,p in parts]; i=max(range(len(out)),key=lambda i:out[i][1])
    out[i]=(out[i][0],out[i][1]+100-sum(p for _,p in out)); return [x for x in out if x[1]>0]
def staged(label,ages,made=()):
    """A style's row as new, worn and gone. What falls needs no saying, only what is left of it if that isn't nothing."""
    if 'gone' in ages or 'grown' in ages: return ages
    keep={k:v for k,v in ages.items() if k in OWN}; new,old=(shares(ages[k]) if ages.get(k) else [] for k in('new','worn'))
    names={b for b,_ in new}|(set() if new else set(made)); out={**keep,**({'new':new} if new else {})}
    if names=={'air'}: return {**out,'grown':old}  # moss and such
    if 'air' in names: return {**out,'worn':old} if old else out  # it comes with wear
    worn=[x for x in old if x[0]!='air' and x[0] not in names]
    if label in ROADS and CRUMBLES.match(label) and old and not any(g in str(ages) for g in GLOWS):
        paved=[x for x in worn if not x[0].startswith(GATHERS)] or [x for x in old if not x[0].startswith(GATHERS) and x[0]!='air'] or new
        grown=[x for x in worn if x[0].startswith(GATHERS)]; left=100-EARTH-(GREEN_ROAD if grown else 0)
        part=lambda l,much:[(b,p*much/sum(q for _,q in l)) for b,p in l]; mix={}
        for b,p in [*part(paved,left),('coarse_dirt',EARTH),*(part(grown,GREEN_ROAD) if grown else [])]: mix[b]=mix.get(b,0)+p
        return {**out,'worn':whole(list(mix.items())),'gone':[look.HOLES]}
    if worn: out['worn']=whole(worn)
    if old and not worn and {b for b,_ in old}=={'air'}: return {**out,'gone':['air'],'all':True}
    return {**out,'gone':['air']} if FALLS.match(label) or any(b=='air' for b,_ in old) else out
def mossy(label,new,row):
    """The same label with moss over it. Moss itself has no stairs or slabs, so what comes in those gets the mossy stone it is usually of."""
    moss=green(MOSS[label][0]) if label in SHAPED and 'mossy_' not in green(new) else green(new)
    return {**row,'new':[new],'grown':whole([*((b,p*(100-MOSSY)/100) for b,p in shares(row.get('worn') or [new])),(moss,MOSSY)])}
def drawn(roads):
    """The blocks each label is drawn in, which are what it is made of when new."""
    seen={}
    for b,l in getattr(look,'BY',{}).items(): seen.setdefault(l,set()).add(b.split(':')[-1].split('[')[0])
    for r in roads:
        for k,l in r.marks.items():
            if k in r.blocks: seen.setdefault(l,set()).add(r.blocks[k].split(':')[-1].split('[')[0])
    return seen
def dims(row):
    """Whether all it can be shines. The mod then goes by how bright each block is."""
    made=[b for a in ('new','worn') for b,_ in shares(row.get(a) or ['air'])]
    return not row.get('all') and all(any(g in b for g in (*GLOWS,'candle[')) for b in made)
def lit(rows):
    """What still shines on a ruin, which only a lamp that dims should."""
    shines=lambda l:[b for b,_ in shares(l) if any(g in b for g in GLOWS if g!='light[') and 'lit=false' not in b]
    return {l:c for l,r in rows.items() if not dims(r) and (c:=shines(r['gone']) if r.get('all') else shines(r.get('worn') or r.get('new') or ['air']))}
def main(version):
    pack={'name':PACK.capitalize(),**getattr(look,'MORE',{}),'labels':[*LABELS,*(l for l in DIMS if l not in LABELS),*('mossy '+l for l in MOSS),'mossy wall',*ROADS],'era':ERA,'palettes':{}}
    if ERA is None: del pack['era']
    made=drawn([draw() for draw in STREETS.values()]); new={l:next(iter(b)) for l,b in made.items() if l in ROADS and CRUMBLES.match(l) and len(b)==1}
    for i,p in enumerate(PALETTES.values()):
        b=p['blocks']; b.update({l:{'new':[new[l]],**b[l]} for l in new if b.get(l) and not b[l].get('new')})
        b.update({l:swept(l,b[l]) for l in ROADS if PATHS.match(l) and l in b})  # first, or what only comes with wear would count as new
        b=p['blocks']={l:staged(l,r,made.get(l,())) for l,r in {**b,**DIMS}.items()}; b.update({'mossy '+l:mossy(l,rows[i],b.get(l,{})) for l,rows in MOSS.items()}); b['mossy wall']=OVERGROWN
        p['lights']={**LIGHTS,**{c:staged('',r) for c,r in p.get('lights',{}).items()}}
        assert not (shines:={l:b_ for l,b_ in lit(b).items() }),shines
    if os.path.isdir(f'{OUT}/structure/{PACK}'): shutil.rmtree(f'{OUT}/structure/{PACK}')
    os.makedirs(f'{OUT}/codecity/pack',exist_ok=True); os.makedirs(f'{OUT}/structure/{PACK}'); used={'wall color','window'}
    with multiprocessing.Pool() as all_cores:  # finding where every lamp goes is slow for a big building
        for said,labels in all_cores.starmap(one,[(name,src,about,version) for name,(src,about) in BUILDINGS.items()],1): print(said); used|=labels
    for name,draw in STREETS.items(): d=road(draw,version); save(name,d); used|=labels_in(d); print(name,'street piece')
    pack['labels']=[l for l in dict.fromkeys(pack['labels']) if l in used]
    for name,p in PALETTES.items():
        p['blocks']={l:r for l,r in p['blocks'].items() if l in used}
        pack['palettes'][name]={'often':p.get('often',1),'patch':p['patch'],**({'part':dict(zip(('from','to'),p['part']))} if 'part' in p else {}),**{k:{row:{a:r[a] if a in OWN else choices(r[a]) for a in (*OWN,*STAGES) if a in r} for row,r in p[k].items()} for k in('blocks','walls','windows','lights') if k in p}}
    if NEXT: pack['palettes']['Next']=onward(used,pack['palettes'])
    open(f'{OUT}/codecity/pack/{PACK}.json','w').write(json.dumps(pack,indent=2)+'\n')
def onward(used,palettes):
    """The rows for the next style as the pack has them, each with its mossy twin. What a style doesn't have can't turn."""
    rows={}
    for l,r in NEXT['blocks'].items():
        assert l in used and l in next(iter(palettes.values()))['blocks'],f'nothing is called {l}'
        new=shares(r['new']); rows[l]=staged(l,r)
        if 'mossy '+l not in used: continue
        rows['mossy '+l]=mossy(l,new[0][0],rows[l])
    return {'next':True,'blocks':{l:{a:r[a] if a in OWN else choices(r[a]) for a in (*OWN,*STAGES) if a in r} for l,r in rows.items()}}
def labels_in(d): return {l for e in d['entities'] if (l:=e['nbt']['data']['codecity'].get('label'))}
def save(name,d): open(f'{OUT}/structure/{PACK}/{name}.nbt','wb').write(gzip.compress(b'\x0a\0\0'+tag(d,Ints)[1],mtime=0))
def one(name,src,about,version):
    d=building(src,about,version); save(name,d)
    return f"{name} {d['size']} {len(d['blocks'])} blocks {len(d['entities'])-1} labels {about}",labels_in(d)
if __name__=='__main__':
    main(int(os.environ['DATA_VERSION']))
