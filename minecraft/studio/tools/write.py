"""write.py OUT : writes a style's pack files (labels, palettes, buildings) the way the editor saves them, from pk/."""
import heapq,gzip,hashlib,multiprocessing,re,json,sys,os,shutil
sys.dont_write_bytecode=True; OUT=sys.argv[1]; PACK=os.environ['PACK']; HERE=os.environ['STYLE']+'/'
sys.path.insert(0,HERE); import importlib; look=importlib.import_module(PACK); BUILDINGS,LABELS,PALETTES,ERA=(getattr(look,k) for k in('BUILDINGS','LABELS','PALETTES','ERA'))
from backs import plain
from nbt import state,tag
from packing import Ints
from streets import lanterns
ROADS=getattr(look,'ROAD_LABELS',[]); STREETS=getattr(look,'STREETS',{})
def marker(at,says): return {'pos':[v+.5 for v in at],'blockPos':list(at),'nbt':{'id':'minecraft:marker','data':{'codecity':says}}}
GLOWS=('lantern','froglight','bulb[lit=true','glowstone','end_rod','torch','campfire[','shroomlight','light[')
SIDES=((1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1))
GLASS='cyan_stained_glass'  # drawn in cyan, the way every part in the file's color is
LIGHT='minecraft:pearlescent_froglight'; BACK='minecraft:black_concrete'
# Blocks you can see past, so what is behind them stays as drawn.
PARTIAL=('stairs','slab','fence','_wall','pane','bars','door','chain','lantern','button','carpet','rod','candle','leaves','grate','banner','sign','campfire','torch','ladder','anvil','glass','light[')
OWN=('patch','sure')  # what a row says besides its ages
# What glows white right behind the glass is gray and then black with age, one window after another.
DIMS={'window light':{'patch':3,0:['pearlescent_froglight'],32:[('light_gray_concrete',20),('gray_concrete',40),('black_concrete',40)],100:['black_concrete']},
    # What comes with age is listed before air, so what has come stays. Only a little by 50, then faster and faster.
    'cobweb':{'patch':3,'sure':True,0:['air'],50:[('cobweb',40),('air',60)],100:['cobweb']},
    'creeping bush':{0:['air'],50:[('azalea_leaves',45),('air',55)],100:[('azalea_leaves',80),('spruce_leaves',20)]},
    # A lamp nobody said anything else about.
    'old lamp':lanterns(),
    'bush tips':{0:['air'],50:['air'],100:[('azalea_leaves',70),('spruce_leaves',15),('air',15)]}}
# The light that goes best with each color of glass. A pack can say otherwise in its palettes' own 'lights'.
LIT={'ochre':('orange','yellow'),'verdant':('lime','green','cyan'),'pearlescent':('red','light_blue','blue','purple','magenta','pink')}
LIGHTS={c:{**{a:v for a,v in DIMS['window light'].items() if a not in OWN},0:[f'{kind}_froglight']} for kind,colors in LIT.items() for c in colors}
ON_SHOW=('crystal','vine')  # what may stand right behind glass, to be looked at
WAYS={(1,0,0):'east',(-1,0,0):'west',(0,0,1):'south',(0,0,-1):'north',(0,1,0):'up',(0,-1,0):'down'}
def covers(v,way):
    """Whether a step or half slab still covers the whole side of the block it is on this way from."""
    toward=WAYS[tuple(-a for a in way)]; low='=bottom' in v
    if '_slab[' in v or '_stairs[' in v and toward in('up','down'): return toward==('down' if low else 'up')
    return '_stairs[' in v and f'facing={toward}' in v
def windows(B,M):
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
    bare=lambda k:any(shown(c) and not covers(B.get(c,''),tuple(a-b for a,b in zip(c,k))) for c in side(k))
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
    return (len(panes),'panes',len(back)+len(flush),'lights',len(blind),'closed',len(hidden),'black'),out
WEBS=5  # cobwebs for every 100 places against the outside, so a bigger building gets more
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
DOWN,UP=.22,.32  # how much of the roof edge and of the ground beside the walls has a bush creeping from it
def bushes(B,M,out,street):
    """Bushes for old age, creeping down from the roof and up from the ground in clumps, clear of windows and doors."""
    leaf='minecraft:azalea_leaves[persistent=true]'; size=[max(k[i] for k in B) for i in range(3)]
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
            new.setdefault((x,y+i*step,z),'creeping bush' if i<=n//3 else 'bush tips')
    for x in range(size[0]+1):
        for z in range(size[2]+1):
            clump=(x//4,z//4); each=scattered((x,z,'long'))
            if scattered((*clump,'up'))<UP: creep(x,street,z,1,1+round(5*each*scattered((*clump,'high'))+each))
            if scattered((*clump,'down'))<DOWN:  # from as high as a wall beside it goes, or right under the eaves
                y=max((min(tops[c],tops.get((x,z),size[1]+1)-1) for c in((x+a,z+b) for a,_,b in SIDES if a or b) if c in tops),default=0)
                while y>street+3 and not (free(x,y,z) and held(x,y,z)): y-=1
                if y>street+3: creep(x,y,z,-1,2+round(7*each*scattered((*clump,'low'))))
    for k,l in new.items(): B[k]=leaf; M[k]=l
    ring=lambda ks:{(k[0]+a,k[1]+b,k[2]+c) for k in ks for a,b,c in SIDES}
    close=ring(new); green=0
    for k in close|{c for c in ring(close) if scattered(c)<.5}:
        if M.get(k)=='wall color' and not any(p in B[k] for p in PARTIAL): M[k]='mossy wall'; green+=1
        elif (l:=M.get(k)) in MOSS and k in B and (l in SHAPED or not any(p in B[k] for p in PARTIAL)): M[k]='mossy '+l; green+=1
    return len(new),'leaves',green,'mossy'
GREEN,BAND=.42,12  # how much of every wall is overgrown in the end, in each stretch so many blocks high
FAR=(3,11)  # how far one growth gets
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
            if spent<=far*.55:
                for c in ring(k):
                    if c in B or c not in out or c in doors or c[1]<street or not all(0<=n<=most for n,most in zip(c,size)) or any(M.get(o)=='window' for o in ring(c)): continue
                    beside=[o for o in ring(c) if o in skin and o!=k and not isgreen(o)]
                    B[c]='minecraft:azalea_leaves[persistent=true]'; M[c]='creeping bush' if spent<far*.25 else 'bush tips'; new+=1
                    for o in beside:
                        for other in of[o]: have[other]+=1
            if not was and isgreen(k):
                for other in of[k]: have[other]+=1
            for a,b,c in near:
                to=(k[0]+a,k[1]+b,k[2]+c); step=(1.3 if b>0 else .9) if low else (.7 if b<0 else 3 if b>0 else 1.2)
                if to in skin and to not in cost and (then:=spent+step*(.6+scattered((to,'dry'))))<=far: heapq.heappush(todo,(then,to))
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
    rows=[r for p in PALETTES.values() for k in('blocks','walls') for r in p.get(k,{}).items()]
    goes={l for l,ages in rows if any('air' in str(c) for a,c in ages.items() if a not in OWN)}|{'window','window light'}|({'wall color'} if any('air' in str(c) for p in PALETTES.values() for r in p.get('walls',{}).values() for a,c in r.items() if a not in OWN) else set())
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
        if (walls or above or below) and scattered(k)<.7: spots.append((scattered((x//4,y//4,z//4,'web'))/(1+2*(walls>1)+2*above+(walls>0 and (below or y==street))),k))
    new=[k for _,k in sorted(spots)[:round(len(spots)/.7*WEBS/100)]]
    # One you see from the street, a little above it, which comes before any other.
    first={}
    for k in B:
        if B[k]!='minecraft:air': first[k[:2]]=max(k[2],first.get(k[:2],-1))
    front=[(n,k) for n,k in spots if k not in new and k[2]>first.get(k[:2],-1) and street+1<k[1]<street+9]
    # Not in a part that small sizes leave out, if there is anywhere else.
    stays=[f for f in front if not any(a<=f[1][i]<=b for i,w in enumerate('xyz') for a,b in grow.get(w,()))]
    if front: new.append(min(stays or front)[1])
    for k in new: B[k]='minecraft:cobweb'; M[k]='cobweb'
    return len(new),'cobwebs'
def building(src,about,version):
    rows=[l.rstrip('\n').split(' ',3) for l in open(f'pk/{src}.run')]; B={tuple(map(int,r[:3])):r[3] for r in rows}
    M={tuple(map(int,(r:=l.rstrip('\n').split(' ',3))[:3])):r[3] for l in open(f'pk/{src}.marks')}
    assert all(min(k[i] for k in B)>=0 for i in(0,2)),(src,'has blocks left of or behind its corner')
    grow=eval(open(f'pk/{src}.grow').read()); below=grow['below']  # the building's marker stands on the street
    said=plain(B,M,look.PLAIN) if hasattr(look,'PLAIN') else ()
    low=(*said,*footing(B)); said,out=windows(B,M); print('  drew',src,*low,*said,*bushes(B,M,out,below),*growth(B,M,out,below),*webs(B,M,out,below,grow))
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
def mossy(new,ages):
    """A label's own ageing with moss over it. What is gone stays gone, or an overgrown wall would never fall apart."""
    out={0:[new]}; now=[new]
    for a,much in((50,35),(100,75)):
        now=ages.get(a) or now; all_=dict(shares(now)); gone=all_.pop('air',0); left=[(b,p*(100-much)//100) for b,p in all_.items()]
        out[a]=[*left,(green(new),100-gone-sum(p for _,p in left)),*([('air',gone)] if gone else [])]
    return out
MOSS={}  # each label that can go mossy, and what it becomes in each palette
for l in LABELS:
    drawn=next((b for b,o in getattr(look,'BY',{}).items() if o==l),None); rows=[p['blocks'].get(l,{}) for p in PALETTES.values()]
    new=[shares(r[0])[0][0] if r.get(0) else drawn for r in rows]
    if all(b and green(b) for b in new): MOSS[l]=[mossy(b,r) for b,r in zip(new,rows)]
STREET_GROWTH={0:.45,50:.7,100:1}  # how much of what each style asks for grows and gathers on its streets at each age
GATHERS=('moss_block','moss_carpet','leaf_litter','fern','azalea','petals','wildflowers','mushroom')
PATHS=re.compile(r'(road|edge|path|lane)\b|(door path|wayside plants|bed plants|flowers|plot ground)$')
def tidy(ages):
    """The same row with less growing in it, and more of what it grows over."""
    out={}
    for a,c in ages.items():
        if a in OWN: out[a]=c; continue
        l=shares(c); less=[(b,round(p*STREET_GROWTH[a]) if b.startswith(GATHERS) else p) for b,p in l]
        # Worn paving where there is some, or an old street would look newer for having less moss on it.
        new=[b for b,_ in shares(ages[0])] if ages.get(0) else []; bare=[b for b,_ in less if not b.startswith(GATHERS)]
        worn=[b for b in bare if b not in (*new,'air','coarse_dirt',look.HOLES)] if a else []
        under=worn or bare[:1]
        if not under: less.append(('air',0)); under=['air']
        free=100-sum(p for _,p in less); all_=sum(p for b,p in less if b in under)
        out[a]=whole([(b,p+(free*(p/all_ if all_ else 1/len(under)) if b in under else 0)) for b,p in less])
    return out
PAVING=re.compile(r'(road|edge|path|lane)\b|door path$')
LOOSE=('packed_mud','mud','gravel','coarse_dirt','rooted_dirt','moss_block','moss_carpet','leaf_litter')
def swept(label,ages):
    """A brand-new street has whole paving and nothing lying on it: mud, gravel and leaves only come with wear."""
    whole=[(b,p) for b,p in shares(ages.get(0) or []) if not b.startswith(LOOSE)] if PAVING.match(label) and ages.get(0) else []
    if not whole: return ages
    kept=sum(p for _,p in whole); even=[(b,p*100//kept) for b,p in whole]
    even[0]=(even[0][0],even[0][1]+100-sum(p for _,p in even)); return {**ages,0:even}
SHAPED={l for l,rows in MOSS.items() if all('mossy_' in [b for b,_ in r[100] if b!='air'][-1] for r in rows)}  # moss itself has no stairs or slabs
NEW={50:45,100:5}  # how much of anything still looks new by then, the same for every material in every style
FALLS=2  # how many times over old age gets to knock out what the style says can fall
# How much of each kind of part is gone from a ruin, the same in every style. What holds a building up stays.
GONE={'roof':28,'wall':16,'window':35,'trim':15,'fitting':45,'garden':85,'support':0}
KINDS={k:re.compile(f'({names})$') for k,names in {
    'roof':'(worn )?roof|dome|roof edge','support':'frame|beams?|post|rafters|roof valley',
    'trim':'trim|panel|ledge|slats|corner stone|copper (trim|joint)|green copper|gold|metal|finial|mast|board frame',
    'fitting':'rail|grille|vent|bars|shutters|crate|barrel|jar|board shelf|chimney pot|shade|hay',
    'garden':'hedge|planting|plants|pot plants|hanging flower'}.items()}
SOON=.25  # how much of that has gone by 50, so it goes ever faster after
# The file's own wall, going mossy beside a bush. Its color always shows through, and it falls apart like the rest of the wall.
OVERGROWN={0:['wall color'],**{a:[('wall color',100-sum(moss.values())-gone),*moss.items(),('air',gone)] for a,moss,gone in(
    (50,{'mossy_stone_bricks':3,'moss_block':13},round(GONE['wall']*SOON)),(100,{'mossy_cobblestone':4,'mossy_stone_bricks':5,'moss_block':25},GONE['wall']))}}
def kind(label): return next((k for k,names in KINDS.items() if names.match(label)),None)
def harsher(ages,part=None):
    """A row's wear made plain to see: by 50 half of it has changed, and by 100 hardly anything looks new."""
    was={a:shares(ages[a]) for a in(0,50,100) if ages.get(a)}
    new={b for b,_ in was[0]} if 0 in was else {next(iter(was.values()))[0][0]}
    if 100 not in was or 'air' in new or any(g in b for l in was.values() for b,_ in l for g in GLOWS): return ages
    old=dict(was[100]); gone=old.get('air',0); more=GONE.get(part,round(100*(1-(1-gone/100)**FALLS)))
    fresh={b:p for b,p in was.get(0,[(next(iter(new)),100)])}
    def at(a,parts,air):
        """So much of it new, so much gone, and the rest worn."""
        worn={b:p for b,p in parts.items() if p and b not in new and b!='air'}; keep=NEW[a] if worn else 100-air
        keep=min(keep,100-air); rest=100-air-keep
        return {b:p*keep/sum(fresh.values()) for b,p in fresh.items()}|{b:p*rest/sum(worn.values()) for b,p in worn.items()}|({'air':air} if air else {})
    mid=dict(was.get(50) or []); half={b:(mid.get(b,0)+old.get(b,0))/2 for b in [*mid,*(b for b in old if b not in mid)]}
    out={50:at(50,half,more*SOON),100:at(100,old,more)}
    order=list(out[50]); order=[b for b in order if b!='air']+(['air'] if 'air' in order else [])
    tail=[b for b in out[100] if b!='air']+(['air'] if more else [])
    return {**ages,50:whole([(b,out[50][b]) for b in order]),100:whole([(b,out[100][b]) for b in tail])}
def whole(parts):
    """Shares as whole numbers that still add up to 100."""
    out=[(b,round(p)) for b,p in parts]; i=max(range(len(out)),key=lambda i:out[i][1])
    out[i]=(out[i][0],out[i][1]+100-sum(p for _,p in out)); return [x for x in out if x[1]>0]
CRUMBLES=re.compile(r'(road|edge|path|lane|tiles|floor|gem middle)\b')
BARE={50:(12,8),100:(30,26)}  # how much of a road is bare earth, and how much a shallow hole with rubble in it
MOSSY={50:22,100:40}  # how much of a road that moss grows on is under it, in every style
def crumbled(ages):
    """Paving with pieces missing. Moss stays last in the list, so it comes up where the moss over it does."""
    new=[b for b,_ in shares(ages[0])] if ages.get(0) else []
    if 'air' in new: return ages
    out={**ages}
    for a,(earth,hole) in BARE.items():
        l=shares(ages.get(a) or ages.get(50) or ages[0]); grown=[x for x in l if x[0].startswith(GATHERS)]; paved=[x for x in l if x not in grown]
        if not paved: continue
        all_=sum(p for _,p in grown); grown=[(b,p*MOSSY[a]/all_) for b,p in grown]
        left=100-sum(p for _,p in grown); keep=(100-earth-hole)/100*left/sum(p for _,p in paved)
        out[a]=whole([*((b,p*keep) for b,p in paved),('coarse_dirt',left*earth/100),(look.HOLES,left*hole/100),*grown])
        same={}
        for b,p in out[a]: same[b]=same.get(b,0)+p
        out[a]=list(same.items())
    return out
CHIPS={50:4,100:15}  # how much of a gate has been knocked out. What still holds something up stays
CURBS={50:15,100:45}  # and how much of a curb is gone
def chipped(ages,chips=CHIPS):
    """A gate or a curb with stones missing, a few together."""
    out={**ages,'patch':min(ages.get('patch',2),2)}
    for a,gone in chips.items():
        if not (l:=ages.get(a)): continue
        if left:=[x for x in shares(l) if x[0]!='air']: out[a]=whole([*((b,p*(100-gone)/sum(p for _,p in left)) for b,p in left),('air',gone)])
    return out
STONE=re.compile(r'gate( (?!glass|lamp|light|window|iron)|$)|carved stone|bracket')
def drawn(roads):
    """The block of each paving label that the style only says is worn into something, as it is drawn."""
    seen={}
    for r in roads:
        for k,l in r.marks.items():
            if k in r.blocks: seen.setdefault(l,set()).add(r.blocks[k].split(':')[-1])
    return {l:next(iter(b)) for l,b in seen.items() if l in ROADS and CRUMBLES.match(l) and len(b)==1}
def aged(label,ages):
    if label in DIMS or label=='mossy wall' or label.endswith((' moss',' leaves')) or not any(ages.get(a) for a in(0,50,100)): return ages
    ages=harsher(ages,kind(label.removeprefix('mossy ')))
    if label in ROADS and CRUMBLES.match(label) and not any(g in str(ages.get(0)) for g in GLOWS): return crumbled(ages)
    if label in ROADS and label=='curb': return chipped(ages,CURBS)
    return chipped(ages) if label in ROADS and STONE.match(label) else ages
def lit(rows):
    """What still shines at the oldest age, which nothing should."""
    return {l:c for l,ages in rows.items() if (c:=[b for b,_ in shares(next((ages[a] for a in(100,50,0) if ages.get(a)),['air'])) if any(g in b for g in GLOWS if g!='light[') and 'lit=false' not in b])}
def main(version):
    pack={'name':PACK.capitalize(),**getattr(look,'MORE',{}),'labels':[*LABELS,*(l for l in DIMS if l not in LABELS),*('mossy '+l for l in MOSS),'mossy wall',*ROADS],'era':ERA,'palettes':{}}
    if ERA is None: del pack['era']
    for i,p in enumerate(PALETTES.values()): p['blocks'].update({**DIMS,**{'mossy '+l:rows[i] for l,rows in MOSS.items()},'mossy wall':OVERGROWN})
    new=drawn([draw() for draw in STREETS.values()])
    for p in PALETTES.values():
        b=p['blocks']; b.update({l:{0:[new[l]],**b[l]} for l in new if b.get(l) and not b[l].get(0)})
        b.update({l:swept(l,b[l]) for l in ROADS if PATHS.match(l) and l in b})  # first, or what only comes with wear would count as new
        p['blocks'].update({l:aged(l,r) for l,r in p['blocks'].items()}); p['walls']={c:harsher(r,'wall') for c,r in p['walls'].items()}
        p['windows']={c:{0:r[0],50:[(r[0][0],round(100-GONE['window']*SOON)),('air',round(GONE['window']*SOON))],100:[(r[0][0],100-GONE['window']),('air',GONE['window'])]} for c,r in p['windows'].items()}
        assert not (shines:={l:b for l,b in lit(p['blocks']).items() if l not in ROADS}),shines  # only street lamps may
    for p in PALETTES.values(): p['blocks'].update({l:tidy(p['blocks'][l]) for l in ROADS if PATHS.match(l) and l in p['blocks']}); p['lights']={**LIGHTS,**p.get('lights',{})}
    if os.path.isdir(f'{OUT}/structure/{PACK}'): shutil.rmtree(f'{OUT}/structure/{PACK}')
    os.makedirs(f'{OUT}/codecity/pack',exist_ok=True); os.makedirs(f'{OUT}/structure/{PACK}'); used={'wall color','window'}
    with multiprocessing.Pool() as all_cores:  # finding where every lamp goes is slow for a big building
        for said,labels in all_cores.starmap(one,[(name,src,about,version) for name,(src,about) in BUILDINGS.items()],1): print(said); used|=labels
    for name,draw in STREETS.items(): d=road(draw,version); save(name,d); used|=labels_in(d); print(name,'street piece')
    pack['labels']=[l for l in dict.fromkeys(pack['labels']) if l in used]
    for name,p in PALETTES.items():
        p['blocks']={l:r for l,r in p['blocks'].items() if l in used}
        pack['palettes'][name]={'often':p.get('often',1),'patch':p['patch'],**({'part':dict(zip(('from','to'),p['part']))} if 'part' in p else {}),**{k:{row:{str(a):c if a in OWN else choices(c) for a,c in ages.items()} for row,ages in p[k].items()} for k in('blocks','walls','windows','lights') if k in p}}
    open(f'{OUT}/codecity/pack/{PACK}.json','w').write(json.dumps(pack,indent=2)+'\n')
def labels_in(d): return {l for e in d['entities'] if (l:=e['nbt']['data']['codecity'].get('label'))}
def save(name,d): open(f'{OUT}/structure/{PACK}/{name}.nbt','wb').write(gzip.compress(b'\x0a\0\0'+tag(d,Ints)[1],mtime=0))
def one(name,src,about,version):
    d=building(src,about,version); save(name,d)
    return f"{name} {d['size']} {len(d['blocks'])} blocks {len(d['entities'])-1} labels {about}",labels_in(d)
if __name__=='__main__':
    main(int(os.environ['DATA_VERSION']))
