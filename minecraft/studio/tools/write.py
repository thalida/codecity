"""write.py OUT : writes a style's pack files (labels, palettes, buildings) the way the editor saves them, from pk/."""
import gzip,multiprocessing,struct,json,sys,os,shutil
sys.dont_write_bytecode=True; OUT=sys.argv[1]; PACK=os.environ['PACK']; HERE=os.environ['STYLE']+'/'
sys.path.insert(0,HERE); import importlib; look=importlib.import_module(PACK); BUILDINGS,LABELS,PALETTES,AGES=(getattr(look,k) for k in('BUILDINGS','LABELS','PALETTES','AGES'))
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
BULB='minecraft:waxed_copper_bulb[lit=true]'; BRIGHT='minecraft:white_concrete'
# What lights the windows: it dims stage by stage, until the oldest are all out.
DIMS={'window light':{50:[('waxed_exposed_copper_bulb',35),('waxed_weathered_copper_bulb',40),('waxed_oxidized_copper_bulb',25)],100:['tinted_glass']},
 # Pale, so through the glass it is a lighter shade of the file's color and a window stands out from its wall.
 'window back':{0:['white_concrete'],50:[('white_concrete',30),('light_gray_concrete',70)],100:['tinted_glass']}}
def windows(B,M):
    """All glass in the file's color with a pale block behind it, lit from beside where nobody sees it."""
    lo=[min(k[i] for k in B)-1 for i in range(3)]; hi=[max(k[i] for k in B)+1 for i in range(3)]
    add=lambda k,d,n=1:tuple(a+n*b for a,b in zip(k,d)); side=lambda k:[add(k,d) for d in SIDES]
    near=lambda k:all(lo[i]<=k[i]<=hi[i] for i in range(3)); glow=lambda k:any(g in B.get(k,'') for g in GLOWS) and 'campfire' not in B[k]
    air=lambda c:c not in B or B[c].startswith('minecraft:light[')
    out={tuple(lo)}; q=[tuple(lo)]
    for k in q:
        for c in side(k):
            if near(c) and air(c) and c not in out: out.add(c); q.append(c)
    for k,v in B.items():
        if 'glass' in v or M.get(k)=='window': B[k]=f'minecraft:{GLASS}'+('' if v.endswith('glass') else '_pane'); M[k]='window'
    pane=lambda k:M.get(k)=='window'; seen=lambda k:any(c in out for c in side(k))
    # The way in stays open, two blocks deep and as high as the door.
    way={add(k,d,n) for k,v in B.items() if '_door[' in v for n in(1,2) for d in SIDES if not d[1]}
    # The gap right behind each pane, and which way is in.
    gap={}
    for k in list(B):
        if not pane(k): continue
        for d in SIDES:
            c=add(k,d)
            if add(k,d,-1) in out and near(c) and c not in out and c not in way and (air(c) or glow(c)): gap.setdefault(c,d)
    # A lamp with something on every side of it and above is inside, even if an opening lets you look in.
    solid=[k for k in B if not air(k)]; rows=[{},{},{}]
    for k in solid:
        for i in range(3): rows[i].setdefault(k[:i]+k[i+1:],[]).append(k[i])
    def inside(k):
        ends=[rows[i].get(k[:i]+k[i+1:],[]) for i in range(3)]
        return max(ends[1],default=k[1])>k[1] and all(min(e,default=k[i])<k[i]<max(e,default=k[i]) for i,e in enumerate(ends) if i!=1)
    for k in [k for k in B if glow(k) and (k in gap or not seen(k) or inside(k))]:  # one set in a floor becomes more floor
        walls=[c for c in side(k) if c in B and not glow(c) and not pane(c) and '[' not in B[c]]
        B.pop(k); M.pop(k,None)
        if k not in gap and len(walls)>1: w=max(walls,key=lambda c:sum(B[c]==B[o] for o in walls)); B[k]=B[w]; M.update({k:M[w]} if w in M else {})
    hidden=set(); backs={add(k,d) for k,d in gap.items()}  # what a window looks straight at
    for k,d in gap.items():
        for e in SIDES:
            c=add(k,e); front=add(c,d,-1)
            if e in(d,add((0,0,0),d,-1)) or c in gap or c in backs or c in way or c in out or seen(c) or pane(c) or '[' in B.get(c,''): continue
            if front in B and not pane(front): hidden.add(c)
    for c in {c for k in gap for c in side(k) if near(c) and c not in gap and c not in out and c not in way and c not in B}: B[c]=BRIGHT; M[c]='window back'
    for c in hidden: B[c]=BULB; M[c]='window light'
    lit=set(); q=[(k,0) for k in hidden]
    for k,n in q:
        for c in side(k):
            if c in gap and c not in lit and n<8: lit.add(c); q.append((c,n+1))
    for k in set(gap)-lit:  # nowhere beside it to hide one, so the light is the back itself
        c=add(k,gap[k])
        if M.get(c)=='window back': B[c]=BULB; M[c]='window light'
    return [len(gap),'gaps',len(hidden),'lights',len(set(gap)-lit),'unlit']
def building(src,about,version):
    rows=[l.rstrip('\n').split(' ',3) for l in open(f'pk/{src}.run')]; B={tuple(map(int,r[:3])):r[3] for r in rows}
    M={tuple(map(int,(r:=l.rstrip('\n').split(' ',3))[:3])):r[3] for l in open(f'pk/{src}.marks')}
    assert all(min(k[i] for k in B)>=0 for i in(0,2)),(src,'has blocks left of or behind its corner')
    print('  windows and what is behind them',src,*windows(B,M))
    order=lambda k:(k[1],k[2],k[0]); pal=[]; blocks=[]
    for k in sorted(B,key=order):
        if B[k] not in pal: pal.append(B[k])
        blocks.append({'pos':list(k),'state':pal.index(B[k])})
    states=[state(s) for s in pal]
    missing={l for l in M.values()}-set(LABELS)-set(DIMS)-{'wall color','window'}; assert not missing,(src,missing)
    grow=eval(open(f'pk/{src}.grow').read()); below=grow['below']  # the building's marker stands on the street
    # a drawing may be wider than its blocks: empty room beside them moves the building on its plot
    size=[max(max(k[i] for k in B)+1,n) for i,n in enumerate(grow.get('size',(0,0,0)))]
    return {'size':size,'palette':states,'blocks':blocks,
        'entities':[marker((0,below,0),{'building':about})]+[marker(k,{'label':M[k]}) for k in sorted(M,key=order)],'DataVersion':version}
def choices(l):
    even=[c if isinstance(c,tuple) else (c,None) for c in l]; left=100-sum(p or 0 for _,p in even); n=sum(p is None for _,p in even)
    out=[{'block':b,'percent':p if p is not None else left//n} for b,p in even]; assert sum(c['percent'] for c in out)==100,l; return out
def main(version):
    pack={'name':PACK.capitalize(),**getattr(look,'MORE',{}),'labels':[*LABELS,*DIMS],'ages':dict(zip(('from','to'),AGES)) if AGES else None,'palettes':{}}
    if not AGES: del pack['ages']
    for p in PALETTES.values(): p['blocks'].update(DIMS)
    for name,p in PALETTES.items(): pack['palettes'][name]={'often':p.get('often',1),'patch':p['patch'],**{k:{row:{str(a):choices(c) for a,c in ages.items()} for row,ages in p[k].items()} for k in('blocks','walls','windows') if k in p}}
    if os.path.isdir(f'{OUT}/structure/{PACK}'): shutil.rmtree(f'{OUT}/structure/{PACK}')
    os.makedirs(f'{OUT}/codecity/pack',exist_ok=True); os.makedirs(f'{OUT}/structure/{PACK}')
    open(f'{OUT}/codecity/pack/{PACK}.json','w').write(json.dumps(pack,indent=2)+'\n')
    with multiprocessing.Pool() as all_cores:  # finding where every lamp goes is slow for a big building
        for said in all_cores.starmap(one,[(name,src,about,version) for name,(src,about) in BUILDINGS.items()],1): print(said)
def one(name,src,about,version):
    d=building(src,about,version); open(f'{OUT}/structure/{PACK}/{name}.nbt','wb').write(gzip.compress(b'\x0a\0\0'+tag(d)[1],mtime=0))
    return f"{name} {d['size']} {len(d['blocks'])} blocks {len(d['entities'])-1} labels {about}"
if __name__=='__main__':
    main(int(os.environ['DATA_VERSION']))
