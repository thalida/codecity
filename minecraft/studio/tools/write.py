"""write.py OUT : writes a style's pack files (labels, palettes, buildings) the way the editor saves them, from pk/."""
import gzip,heapq,multiprocessing,struct,json,sys,os,shutil
sys.dont_write_bytecode=True; OUT=sys.argv[1]; PACK=os.environ['PACK']; HERE=os.environ['STYLE']+'/'
sys.path.insert(0,HERE); import importlib; look=importlib.import_module(PACK); BUILDINGS,LABELS,PALETTES,AGES,AROUND=(getattr(look,k) for k in('BUILDINGS','LABELS','PALETTES','AGES','AROUND'))
# ---- the few tag kinds a building needs
Ints=look.Ints
OWN_LIGHT=getattr(look,'OWN_LIGHT',())  # buildings that keep the light they were drawn with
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
OPEN=('pane','bars','leaves','cobweb','trapdoor','lantern','fence','slab','stairs','door','rod','carpet','glass','chain',':light[')
SIDES=((1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1))
BULB='minecraft:waxed_copper_bulb[lit=true,powered=false]'
# Copper bulbs give less light as they weather: 15, 12, 8, 4. A room keeps enough at every age that nothing can spawn.
DIMS={'room lamp':{50:['waxed_exposed_copper_bulb'],100:['waxed_weathered_copper_bulb']},
 'window lamp':{50:['waxed_weathered_copper_bulb'],100:['waxed_oxidized_copper_bulb']}}
REACH=5  # two short of where the dimmest room lamp ends, since a building grows
def lit(B,M,about):
    """Lights every room with copper bulbs: in place of whatever glowed there, and wherever something could stand in the dark."""
    lo=[min(k[i] for k in B)-1 for i in range(3)]; hi=[max(k[i] for k in B)+1 for i in range(3)]
    side=lambda k:[tuple(a+b for a,b in zip(k,d)) for d in SIDES]; near=lambda k:all(lo[i]<=k[i]<=hi[i] for i in range(3))
    unseen=lambda c:B.get(c,'').startswith('minecraft:light['); air=lambda c:c not in B or unseen(c)
    clear=lambda c:c not in B or any(n in B[c] for n in OPEN); up=lambda k,n=1:(k[0],k[1]+n,k[2]); out={tuple(lo)}; q=[tuple(lo)]
    for k in q:
        for c in side(k):
            if near(c) and air(c) and c not in out: out.add(c); q.append(c)
    def bulb(k,l): B[k]=BULB; M[k]=l
    glass=lambda k:any('glass' in B.get(tuple(a+b for a,b in zip(k,d)),'') and air(tuple(a+2*b for a,b in zip(k,d))) for d in SIDES)  # right behind a pane
    for k in [k for k in B if unseen(k) and k not in out]: del B[k]; M.pop(k,None)
    for k in {c for k in B for c in side(k) if c not in B and near(c) and all(n in B for n in side(c))}:  # a hole of one block is no room
        walls=[c for c in side(k) if not clear(c)]
        if walls: w=max(walls,key=lambda c:sum(B[c]==B[o] for o in walls)); B[k]=B[w]; M.update({k:M[w]} if w in M else {})
    thin=lambda c:c in B and clear(c) and 'glass' not in B[c]; shows=lambda k:any(c in out or thin(c) and any(d in out for d in side(c)) for c in side(k))  # part of the outside, even behind a grille
    lamps=[k for k,v in B.items() if any(g in v for g in GLOWS) and 'campfire' not in v]
    glows=[k for k in lamps if not any(c in out for c in side(k)) and (glass(k) or not shows(k))]
    row={k for k in lamps if glass(k)}
    for k in glows:  # a window's end can show from the side too, and has to match the rest of it
        if glass(k): glows.extend(c for c in side(k) if c in row and c not in glows)
    for k in glows:
        if 'lantern[' in B[k] and 'sea_' not in B[k] and not glass(k): del B[k]; M.pop(k,None); glows[glows.index(k)]=None
    for k in filter(None,glows): bulb(k,'window lamp' if glass(k) else 'room lamp') if glass(k) or any(c not in B for c in side(k)) else None
    marked=[[(a,b) for a,b in zip(l[::2],l[1::2])] for l in(about.get(w,[]) for w in('across','up','back'))]
    part=lambda k:[next((p for p in ps if p[0]<=v<=p[1]),None) for v,ps in zip(k,marked)]
    stays=lambda lamp,k:all(p in(None,q) for p,q in zip(part(lamp),part(k)))  # a small building leaves marked parts out, and their lamps with them
    def shine(lamp):
        far={lamp:0}; todo=[(0,lamp)]
        while todo:
            d,k=heapq.heappop(todo)
            for c in side(k):
                n=d+1+(part(c)!=part(lamp))  # a marked part can repeat, and is longer then
                if n<=REACH and near(c) and n<far.get(c,99) and clear(c): far[c]=n; heapq.heappush(todo,(n,c))
        return {k for k in far if stays(lamp,k)}
    bright=set().union(*(shine(k) for k in B if M.get(k)=='room lamp'))
    # sealed gaps too low to stand in count as well: age can take away the block above
    dark={up(k) for k in B if up(k) not in B and up(k) not in out and near(up(k))}-bright
    while dark:
        room=[min(dark)]; seen=set(room); score={}  # one floor of one room
        for k in room:
            for c in side(k):
                if c in dark and c not in seen: seen.add(c); room.append(c)
        while seen:  # the lamp that reaches most of what is left, so few are needed, and none against a window if it can be helped
            def top(k):
                while up(k) not in B and near(k): k=up(k)
                return k
            def reach(k): r=REACH-top(k)[1]+k[1]; return sum((c:=(k[0]+i,k[1],k[2]+j)) in seen and stays(k,c) for i in range(-r,r+1) for j in range(abs(i)-r,r-abs(i)+1))
            for k in room:
                if k not in score: score[k]=reach(k)
            k=max(room,key=lambda k:(k in dark,not glass(top(k)),score[k],k)); t=top(k); at=t
            # nothing to hang from, or it would hang in a part a small building leaves out: set into the floor
            if clear(up(t)) or not stays(t,k) and stays(up(k,-1),k): at=k if clear(up(k,-1)) else up(k,-1)
            bulb(at,'room lamp'); gone=shine(at)|{at,k}; dark-=gone; seen-=gone
            near_gone={(c[0]+i,c[2]+j) for c in gone for i in range(-REACH,REACH+1) for j in range(abs(i)-REACH,REACH-abs(i)+1)}
            for k in room:  # only what is near a new lamp counts differently now
                if (k[0],k[2]) in near_gone: score.pop(k,None)
    return [sum(l==w for l in M.values()) for w in DIMS]
def whole(src,pieces,about):
    """A thing that reaches out of the part that repeats would be torn when the yard grows."""
    for n in set(pieces.values()):
        at=[k for k,v in pieces.items() if v==n]
        for i,way in((0,'across'),(2,'back')):
            a,b=min(k[i] for k in at),max(k[i] for k in at); l=about.get(way,[])
            for f,t in zip(l[::2],l[1::2]): assert f<=a and b<=t or b<f or a>t,(src,'piece',n,way,(a,b),'reaches out of',(f,t))
def building(src,about,version,light=True):
    rows=[l.rstrip('\n').split(' ',3) for l in open(f'pk/{src}.run')]; B={tuple(map(int,r[:3])):r[3] for r in rows}
    M={tuple(map(int,(r:=l.rstrip('\n').split(' ',3))[:3])):r[3] for l in open(f'pk/{src}.marks')}
    assert all(min(k[i] for k in B)>=0 for i in(0,2)),(src,'has blocks left of or behind its corner')
    pieces={tuple(map(int,l.split()[:3])):int(l.split()[3]) for l in open(f'pk/{src}.pieces')} if about.get('yard') else {}; whole(src,pieces,about)
    ways={tuple(map(int,l.split())) for l in open(f'pk/{src}.ways')} if os.path.exists(f'pk/{src}.ways') else set()
    if light and not about.get('yard'): print('  lamps in rooms and windows',src,*lit(B,M,about))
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
        'entities':[marker((0,below,0),{'building':about})]+[marker(k,{**({'label':M[k]} if k in M else {}),**({'piece':pieces[k]} if k in pieces else {}),**({'way in':True} if k in ways else {})}) for k in sorted({*M,*pieces,*ways},key=order)],'DataVersion':version}
def choices(l):
    even=[c if isinstance(c,tuple) else (c,None) for c in l]; left=100-sum(p or 0 for _,p in even); n=sum(p is None for _,p in even)
    out=[{'block':b,'percent':p if p is not None else left//n} for b,p in even]; assert sum(c['percent'] for c in out)==100,l; return out
def main(version):
    pack={'name':PACK.capitalize(),**getattr(look,'MORE',{}),'labels':[*LABELS,*DIMS],'around':AROUND,'ages':dict(zip(('from','to'),AGES)) if AGES else None,'palettes':{}}
    if not AGES: del pack['ages']
    for p in PALETTES.values(): p['blocks'].update(DIMS)
    for name,p in PALETTES.items(): pack['palettes'][name]={'often':p.get('often',1),'patch':p['patch'],**{k:{row:{str(a):choices(c) for a,c in ages.items()} for row,ages in p[k].items()} for k in('blocks','walls','windows') if k in p}}
    if os.path.isdir(f'{OUT}/structure/{PACK}'): shutil.rmtree(f'{OUT}/structure/{PACK}')
    os.makedirs(f'{OUT}/codecity/pack',exist_ok=True); os.makedirs(f'{OUT}/structure/{PACK}')
    open(f'{OUT}/codecity/pack/{PACK}.json','w').write(json.dumps(pack,indent=2)+'\n')
    with multiprocessing.Pool() as all_cores:  # finding where every lamp goes is slow for a big building
        for said in all_cores.starmap(one,[(name,src,about,version) for name,(src,about) in BUILDINGS.items()],1): print(said)
def one(name,src,about,version):
    d=building(src,about,version,name not in OWN_LIGHT); open(f'{OUT}/structure/{PACK}/{name}.nbt','wb').write(gzip.compress(b'\x0a\0\0'+tag(d)[1],mtime=0))
    return f"{name} {d['size']} {len(d['blocks'])} blocks {len(d['entities'])-1} labels {about}"
if __name__=='__main__':
    main(int(os.environ['DATA_VERSION']))
