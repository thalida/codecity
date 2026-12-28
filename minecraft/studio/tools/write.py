"""write.py OUT : writes a style's pack files (labels, palettes, buildings) the way the editor saves them, from pk/."""
import heapq,gzip,hashlib,multiprocessing,struct,json,sys,os,shutil
sys.dont_write_bytecode=True; OUT=sys.argv[1]; PACK=os.environ['PACK']; HERE=os.environ['STYLE']+'/'
sys.path.insert(0,HERE); import importlib; look=importlib.import_module(PACK); BUILDINGS,LABELS,PALETTES,AGES=(getattr(look,k) for k in('BUILDINGS','LABELS','PALETTES','AGES'))
from backs import plain
ROADS=getattr(look,'ROAD_LABELS',[]); STREETS=getattr(look,'STREETS',{})
# ---- the few tag kinds a building needs
Ints=look.Ints
def tag(v):
    if isinstance(v,bool): return 1,struct.pack('>b',v)
    if isinstance(v,int): return 3,struct.pack('>i',v)
    if isinstance(v,float): return 6,struct.pack('>d',v)
    if isinstance(v,str): b=v.encode(); return 8,struct.pack('>H',len(b))+b
    if isinstance(v,Ints): return 11,struct.pack('>i',len(v))+b''.join(struct.pack('>i',i) for i in v)
    if isinstance(v,list):
        t=[tag(i) for i in v]; return 9,struct.pack('>bi',t[0][0] if t else 0,len(t))+b''.join(b for _,b in t)
    out=b''
    for k,w in v.items(): t,b=tag(w); n=k.encode(); out+=struct.pack('>bH',t,len(n))+n+b
    return 10,out+b'\0'
def state(s):
    n,_,p=s.partition('['); d={'id':n}
    if p: d['properties']=dict(q.split('=') for q in p[:-1].split(','))
    return d
def marker(at,says): return {'pos':[v+.5 for v in at],'blockPos':list(at),'nbt':{'id':'minecraft:marker','data':{'codecity':says}}}
GLOWS=('lantern','froglight','bulb[lit=true','glowstone','end_rod','torch','campfire[','shroomlight','light[')
SIDES=((1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1))
GLASS='cyan_stained_glass'  # drawn in cyan, the way every part in the file's color is
LIGHT='minecraft:light[level=15,waterlogged=false]'; BACK='minecraft:black_concrete'
# Blocks you can see past, so what is behind them stays as drawn.
PARTIAL=('stairs','slab','fence','_wall','pane','bars','door','chain','lantern','button','carpet','rod','candle','leaves','grate','banner','sign','campfire','torch','ladder','anvil','glass','light[')
# Invisible lights between the glass and what is behind it, and both go dark window by window, until the oldest are black.
DIMS={'window light':{'patch':1,0:['light[level=15]'],50:[('light[level=11]',30),('light[level=8]',40),('light[level=5]',30)],100:['air']},'window back':{'patch':0,0:['white_concrete'],50:[('light_gray_concrete',50),('gray_concrete',50)],100:['black_concrete']},
    # What comes with age is listed before air, so what has come stays. Only a little by 50, then faster and faster.
    'cobweb':{'patch':3,0:['air'],50:[('cobweb',8),('air',92)],100:['cobweb']},
    'boards':{'patch':1,0:['air'],50:[('spruce_wall_sign',20),('air',80)],100:[('spruce_wall_sign',60),('dark_oak_wall_sign',25),('air',15)]},
    'creeping bush':{0:['air'],50:[('azalea_leaves',45),('air',55)],100:[('azalea_leaves',80),('spruce_leaves',20)]},
    'bush tips':{0:['air'],50:['air'],100:[('azalea_leaves',70),('spruce_leaves',15),('air',15)]}}
def windows(B,M):
    """All glass without a label of its own in the file's color, an invisible light behind it, and solid black everywhere else inside."""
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
        if k in back or any(c in out for c in side(k)) and not inside(k): continue
        walls=[c for c in side(k) if c in B and c not in glows and M.get(c)!='window' and '[' not in B[c]]
        B.pop(k); M.pop(k,None)
        if len(walls)>1: w=max(walls,key=lambda c:sum(B[c]==B[o] for o in walls)); B[k]=B[w]; M.update({k:M[w]} if w in M else {})
    for k in back: B[k]=LIGHT; M[k]='window light'
    # Everything nobody can see from outside is black: the rooms, their floors and the backs of the walls.
    full=lambda c:not empty(c) and not any(p in B[c] for p in PARTIAL) and ('[' not in B[c] or '[axis=' in B[c])
    shown=lambda c:not near(c) or c in out or c in B and not full(c) and M.get(c) not in('window','window light')
    rooms={c for x in range(lo[0],hi[0]) for y in range(lo[1],hi[1]) for z in range(lo[2],hi[2]) if (c:=(x,y,z)) not in out and empty(c)}
    hidden_=lambda:{k for k in B if full(k) and not any(shown(c) for c in side(k))}
    # Whatever was drawn right behind the glass makes room for the light too, where that opens no way out.
    behind=lambda k:{tuple(2*a-b for a,b in zip(k,c)) for c in side(k) if shown(c)}
    buried=hidden_(); flush={c for k in panes for c in behind(k)}&(buried|rooms)
    for k in flush: B[k]=LIGHT; M[k]='window light'
    hidden=(rooms|hidden_())-flush
    for k in hidden:
        B[k]=BACK; M.pop(k,None)
        if any(M.get(c)=='window light' for c in side(k)): M[k]='window back'
    return (len(panes),'panes',len(back)+len(flush),'lights',len(hidden),'black'),out
WEBS=2  # cobwebs for every 100 places against the outside, so a bigger building gets more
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
DOWN,UP=.14,.2  # how much of the roof edge and of the ground beside the walls has a bush creeping from it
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
GROWS,FAR=(.34,.15),(2.5,9)  # how many stretches of the ground and of ledges something grows from, and how far it gets
def growth(B,M,out,street):
    """Moss and leaves for old age, spreading over the walls from damp places: up from the ground, and down from ledges and the edges of roofs.
    It finds its own way along the wall, slower where that is dry, with leaves where it is oldest and only mossy stone at its tips."""
    size=[max(k[i] for k in B) for i in range(3)]; full=lambda c:B.get(c,'minecraft:air')!='minecraft:air' and not any(p in B[c] for p in PARTIAL)
    doors={(k[0]+a,k[1]+b,k[2]+c) for k,v in B.items() if '_door[' in v for a in range(-2,3) for b in(-1,0,1,2) for c in range(-3,4)}
    ring=lambda k:[(k[0]+a,k[1]+b,k[2]+c) for a,b,c in SIDES]
    skin={k for k in B if k[1]>=street and full(k) and M.get(k)!='window' and any(c in out and c not in B for c in ring(k))}
    near=[(a,b,c) for a in(-1,0,1) for b in(-1,0,1) for c in(-1,0,1) if 0<abs(a)+abs(b)+abs(c)<3]; starts={}
    for k in skin:
        low=k[1]<=street+1; above=(k[0],k[1]+1,k[2])
        if low or above in out and above not in B:
            cell=(low,*(v//6 for v in k)); starts[cell]=min(starts.get(cell,k),k,key=lambda c:scattered((c,'start')))
    new=0; green=0
    for cell,s in sorted(starts.items()):
        low=cell[0]
        if scattered((cell,'grows'))>GROWS[not low]: continue
        far=FAR[0]+(FAR[1]-FAR[0])*scattered((s,'far'))**2; cost={}; todo=[(0,s)]
        while todo:
            spent,k=heapq.heappop(todo)
            if k in cost: continue
            cost[k]=spent
            for a,b,c in near:
                to=(k[0]+a,k[1]+b,k[2]+c); step=(1.3 if b>0 else .9) if low else (.7 if b<0 else 3 if b>0 else 1.2)
                if to in skin and to not in cost and (then:=spent+step*(.6+scattered((to,'dry'))))<=far: heapq.heappush(todo,(then,to))
        for k,spent in cost.items():
            l=M.get(k); to='mossy wall' if l=='wall color' else 'mossy '+l if l in MOSS else None
            if to: M[k]=to; green+=1
            if spent>far*.55: continue
            for c in ring(k):
                if c in B or c not in out or c in doors or c[1]<street or not all(0<=c[i]<=size[i] for i in(0,2)) or any(M.get(o)=='window' for o in ring(c)): continue
                B[c]='minecraft:azalea_leaves[persistent=true]'; M[c]='creeping bush' if spent<far*.25 else 'bush tips'; new+=1
    return new,'leaves',green,'mossy, of',len(skin)
BOARDED=.3  # how many of the windows get boarded over in the end
def boards(B,M,out,street):
    """Rows of signs across some windows for old age, nailed to the wall on either side, so they still hold once the glass is gone."""
    size=[max(k[i] for k in B) for i in range(3)]
    empty=lambda c:B.get(c,'minecraft:air')=='minecraft:air' and c in out and 0<=c[0]<=size[0] and 0<=c[2]<=size[2]
    solid=lambda c:B.get(c,'minecraft:air')!='minecraft:air' and not any(p in B[c] for p in PARTIAL)
    doors={(k[0]+a,k[1]+b,k[2]+c) for k,v in B.items() if '_door[' in v for a in range(-2,3) for b in(-1,0,1) for c in range(-2,3)}
    new={}
    for facing,(dx,dz) in dict(east=(1,0),west=(-1,0),south=(0,1),north=(0,-1)).items():
        along=lambda c,i:(c[0]+(i if dz else 0),c[1],c[2]+(i if dx else 0)); behind=lambda c:(c[0]-dx,c[1],c[2]-dz)
        left={(x+dx,y,z+dz) for (x,y,z),l in M.items() if l=='window' and y>=street and empty((x+dx,y,z+dz))}-doors
        while left:
            first=min(left); pane=[first]; left.discard(first)
            for c in pane:
                for o in(along(c,1),along(c,-1),(c[0],c[1]+1,c[2]),(c[0],c[1]-1,c[2])):
                    if o in left: left.discard(o); pane.append(o)
            for c in pane:  # a wall of glass is boarded over in places
                spot=first if len(pane)<=20 else (c[0]//4,c[1]//4,c[2]//4)
                if scattered((spot,facing,'boards'))>=BOARDED: continue
                new[c]=facing
                for i in(1,-1):
                    if empty(e:=along(c,i)) and e not in doors and solid(behind(e)): new.setdefault(e,facing)
    for k,facing in new.items(): B[k]=f'minecraft:spruce_wall_sign[facing={facing}]'; M[k]='boards'
    return len(new),'boards'
def webs(B,M,out,street):
    """Cobwebs for old age: on the outside, clear of doorways, and most of all in corners and under ledges."""
    rows=[r for p in PALETTES.values() for k in('blocks','walls') for r in p.get(k,{}).items()]
    goes={l for l,ages in rows if any('air' in str(c) for a,c in ages.items() if a!='patch')}|{'window','window light'}|({'wall color'} if any('air' in str(c) for p in PALETTES.values() for r in p.get('walls',{}).values() for a,c in r.items() if a!='patch') else set())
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
    for k in new: B[k]='minecraft:cobweb'; M[k]='cobweb'
    return len(new),'cobwebs'
def building(src,about,version):
    rows=[l.rstrip('\n').split(' ',3) for l in open(f'pk/{src}.run')]; B={tuple(map(int,r[:3])):r[3] for r in rows}
    M={tuple(map(int,(r:=l.rstrip('\n').split(' ',3))[:3])):r[3] for l in open(f'pk/{src}.marks')}
    assert all(min(k[i] for k in B)>=0 for i in(0,2)),(src,'has blocks left of or behind its corner')
    grow=eval(open(f'pk/{src}.grow').read()); below=grow['below']  # the building's marker stands on the street
    said=plain(B,M,look.PLAIN) if hasattr(look,'PLAIN') else ()
    low=(*said,*footing(B)); said,out=windows(B,M); print('  drew',src,*low,*said,*boards(B,M,out,below),*bushes(B,M,out,below),*growth(B,M,out,below),*webs(B,M,out,below))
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
    """A label's own ageing with moss over it: listed last, so a spot that has gone green stays green."""
    out={0:[new]}; now=[new]
    for a,much in((50,15),(100,55)):
        now=ages.get(a) or now; left=[(b,p*(100-much)//100) for b,p in shares(now)]; out[a]=[*left,(green(new),100-sum(p for _,p in left))]
    return out
MOSS={}  # each label that can go mossy, and what it becomes in each palette
for l in LABELS:
    drawn=next((b for b,o in getattr(look,'BY',{}).items() if o==l),None); rows=[p['blocks'].get(l,{}) for p in PALETTES.values()]
    new=[shares(r[0])[0][0] if r.get(0) else drawn for r in rows]
    if all(b and green(b) for b in new): MOSS[l]=[mossy(b,r) for b,r in zip(new,rows)]
SHAPED={l for l,rows in MOSS.items() if all('mossy_' in r[100][-1][0] for r in rows)}  # moss itself has no stairs or slabs
# The file's own wall, going mossy beside a bush.
OVERGROWN={0:['wall color'],50:[('wall color',85),('mossy_stone_bricks',15)],100:[('wall color',45),('moss_block',20),('mossy_cobblestone',20),('mossy_stone_bricks',15)]}
def main(version):
    pack={'name':PACK.capitalize(),**getattr(look,'MORE',{}),'labels':[*LABELS,*(l for l in DIMS if l not in LABELS),*('mossy '+l for l in MOSS),'mossy wall',*ROADS],'ages':dict(zip(('from','to'),AGES)) if AGES else None,'palettes':{}}
    if not AGES: del pack['ages']
    for i,p in enumerate(PALETTES.values()): p['blocks'].update({**DIMS,**{'mossy '+l:rows[i] for l,rows in MOSS.items()},'mossy wall':OVERGROWN})
    for name,p in PALETTES.items(): pack['palettes'][name]={'often':p.get('often',1),'patch':p['patch'],**({'part':dict(zip(('from','to'),p['part']))} if 'part' in p else {}),**{k:{row:{str(a):c if a=='patch' else choices(c) for a,c in ages.items()} for row,ages in p[k].items()} for k in('blocks','walls','windows') if k in p}}
    if os.path.isdir(f'{OUT}/structure/{PACK}'): shutil.rmtree(f'{OUT}/structure/{PACK}')
    os.makedirs(f'{OUT}/codecity/pack',exist_ok=True); os.makedirs(f'{OUT}/structure/{PACK}')
    open(f'{OUT}/codecity/pack/{PACK}.json','w').write(json.dumps(pack,indent=2)+'\n')
    with multiprocessing.Pool() as all_cores:  # finding where every lamp goes is slow for a big building
        for said in all_cores.starmap(one,[(name,src,about,version) for name,(src,about) in BUILDINGS.items()],1): print(said)
    for name,draw in STREETS.items(): save(name,road(draw,version)); print(name,'street piece')
def save(name,d): open(f'{OUT}/structure/{PACK}/{name}.nbt','wb').write(gzip.compress(b'\x0a\0\0'+tag(d)[1],mtime=0))
def one(name,src,about,version):
    d=building(src,about,version); save(name,d)
    return f"{name} {d['size']} {len(d['blocks'])} blocks {len(d['entities'])-1} labels {about}"
if __name__=='__main__':
    main(int(os.environ['DATA_VERSION']))
