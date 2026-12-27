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
LIGHT='minecraft:light[level=15,waterlogged=false]'; BACK='minecraft:black_concrete'
# Blocks you can see past, so what is behind them stays as drawn.
PARTIAL=('stairs','slab','fence','_wall','pane','bars','door','chain','lantern','button','carpet','rod','candle','leaves','grate','banner','sign','campfire','torch','ladder','anvil','glass','light[')
# Invisible lights between the glass and the black inside. Each fades on its own until the oldest are out.
DIMS={'window light':{'patch':1,0:['light[level=15]'],50:[('light[level=11]',30),('light[level=8]',40),('light[level=5]',30)],100:['air']},'window back':{0:['black_concrete']},
    # Listed first at both ages, so a web that has come stays and more keep joining it.
    'cobweb':{'patch':1,0:['air'],50:[('cobweb',20),('air',80)],100:[('cobweb',45),('air',55)]}}
def windows(B,M):
    """All glass in the file's color, an invisible light behind it, and solid black everywhere else inside."""
    lo=[min(k[i] for k in B)-1 for i in range(3)]; hi=[max(k[i] for k in B)+1 for i in range(3)]
    side=lambda k:[tuple(a+b for a,b in zip(k,d)) for d in SIDES]; near=lambda k:all(lo[i]<=k[i]<=hi[i] for i in range(3))
    unseen=lambda c:B.get(c,'').startswith('minecraft:light['); air=lambda c:c not in B or unseen(c)
    out={tuple(lo)}; q=[tuple(lo)]
    for k in q:  # a drawn light can fill a gap in a wall, so the way out never leads through one into a room
        for c in side(k):
            if near(c) and air(c) and c not in out and (unseen(c) or not unseen(k)): out.add(c); q.append(c)
    for k,v in B.items():
        if 'glass' in v or M.get(k)=='window': B[k]=f'minecraft:{GLASS}'+('' if v.endswith('glass') else '_pane'); M[k]='window'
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
    full=lambda c:c in B and not any(p in B[c] for p in PARTIAL) and ('[' not in B[c] or '[axis=' in B[c])
    shown=lambda c:not near(c) or c in out or c in B and not full(c) and M.get(c) not in('window','window light')
    rooms={c for x in range(lo[0],hi[0]) for y in range(lo[1],hi[1]) for z in range(lo[2],hi[2]) if (c:=(x,y,z)) not in out and c not in B}
    hidden=rooms|{k for k in B if full(k) and not any(shown(c) for c in side(k))}
    for k in hidden:
        B[k]=BACK; M.pop(k,None)
        if any(M.get(c)=='window light' for c in side(k)): M[k]='window back'
    return (len(panes),'panes',len(back),'lights',len(hidden),'black'),out
def webs(B,M,out,street):
    """Cobwebs for old age, in corners and here and there under a roof or a ledge: never on a window, in a doorway or where people walk."""
    rows=[r for p in PALETTES.values() for k in('blocks','walls') for r in p.get(k,{}).items()]
    goes={l for l,ages in rows if any('air' in str(c) for a,c in ages.items() if a!='patch')}
    goes|={'wall color','window'}; holds=lambda c:c in B and not any(p in B[c] for p in PARTIAL if p not in('stairs','slab'))
    size=[max(k[i] for k in B) for i in range(3)]; n=0
    for k in sorted(out):
        x,y,z=k; near=[(x+a,y+b,z+c) for a,b,c in SIDES]
        if k in B or y<street+4 or not(0<=x<=size[0] and 0<=z<=size[2]) or any(M.get(c)=='window' or '_door[' in B.get(c,'') for c in near): continue
        if not holds((x,y+1,z)) or M.get((x,y+1,z)) in goes: continue  # what it hangs from has to outlast it
        walls=[any(holds((x+a*i,y,z+c*i)) for i in(1,-1)) for a,c in((1,0),(0,1))]
        if all(walls) or any(walls) and (x*7+y*5+z*11)%6==0: B[k]='minecraft:cobweb'; M[k]='cobweb'; n+=1
    return n,'cobweb spots'
def building(src,about,version):
    rows=[l.rstrip('\n').split(' ',3) for l in open(f'pk/{src}.run')]; B={tuple(map(int,r[:3])):r[3] for r in rows}
    M={tuple(map(int,(r:=l.rstrip('\n').split(' ',3))[:3])):r[3] for l in open(f'pk/{src}.marks')}
    assert all(min(k[i] for k in B)>=0 for i in(0,2)),(src,'has blocks left of or behind its corner')
    order=lambda k:(k[1],k[2],k[0]); pal=[]; blocks=[]
    for k in sorted(B,key=order):
        if B[k] not in pal: pal.append(B[k])
        blocks.append({'pos':list(k),'state':pal.index(B[k])})
    states=[state(s) for s in pal]
    missing={l for l in M.values()}-set(LABELS)-set(DIMS)-{'wall color','window'}; assert not missing,(src,missing)
    grow=eval(open(f'pk/{src}.grow').read()); below=grow['below']  # the building's marker stands on the street
    said,out=windows(B,M); print('  drew',src,*said,*webs(B,M,out,below))
    # a drawing may be wider than its blocks: empty room beside them moves the building on its plot
    size=[max(max(k[i] for k in B)+1,n) for i,n in enumerate(grow.get('size',(0,0,0)))]
    return {'size':size,'palette':states,'blocks':blocks,
        'entities':[marker((0,below,0),{'building':about})]+[marker(k,{'label':M[k]}) for k in sorted(M,key=order)],'DataVersion':version}
def choices(l):
    even=[c if isinstance(c,tuple) else (c,None) for c in l]; left=100-sum(p or 0 for _,p in even); n=sum(p is None for _,p in even)
    out=[{'block':b,'percent':p if p is not None else left//n} for b,p in even]; assert sum(c['percent'] for c in out)==100,l; return out
def main(version):
    pack={'name':PACK.capitalize(),**getattr(look,'MORE',{}),'labels':[*LABELS,*(l for l in DIMS if l not in LABELS)],'ages':dict(zip(('from','to'),AGES)) if AGES else None,'palettes':{}}
    if not AGES: del pack['ages']
    for p in PALETTES.values(): p['blocks'].update(DIMS)
    for name,p in PALETTES.items(): pack['palettes'][name]={'often':p.get('often',1),'patch':p['patch'],**{k:{row:{str(a):c if a=='patch' else choices(c) for a,c in ages.items()} for row,ages in p[k].items()} for k in('blocks','walls','windows') if k in p}}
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
