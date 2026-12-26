"""write.py OUT : writes a style's pack files (labels, palettes, buildings) the way the editor saves them, from pk/."""
import gzip,struct,json,sys,os,shutil
sys.dont_write_bytecode=True; OUT=sys.argv[1]; PACK=os.environ['PACK']; HERE=os.environ['STYLE']+'/'
sys.path.insert(0,HERE); import importlib; look=importlib.import_module(PACK); BUILDINGS,LABELS,PALETTES,AGES,AROUND=(getattr(look,k) for k in('BUILDINGS','LABELS','PALETTES','AGES','AROUND'))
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
def building(src,about,version):
    rows=[l.rstrip('\n').split(' ',3) for l in open(f'pk/{src}.run')]; B={tuple(map(int,r[:3])):r[3] for r in rows}
    M={tuple(map(int,(r:=l.rstrip('\n').split(' ',3))[:3])):r[3] for l in open(f'pk/{src}.marks')}
    assert all(min(k[i] for k in B)==0 for i in range(3)),(src,'does not start at its lowest corner')
    order=lambda k:(k[1],k[2],k[0]); pal=[]; blocks=[]
    for k in sorted(B,key=order):
        if B[k] not in pal: pal.append(B[k])
        blocks.append({'pos':list(k),'state':pal.index(B[k])})
    states=[state(s) for s in pal]
    missing={l for l in M.values()}-set(LABELS)-{'wall color','window'}; assert not missing,(src,missing)
    below=eval(open(f'pk/{src}.grow').read())['below']  # the building's marker stands on the street
    return {'size':[max(k[i] for k in B)+1 for i in range(3)],'palette':states,'blocks':blocks,
        'entities':[marker((0,below,0),{'building':about})]+[marker(k,{'label':M[k]}) for k in sorted(M,key=order)],'DataVersion':version}
def choices(l):
    even=[c if isinstance(c,tuple) else (c,None) for c in l]; left=100-sum(p or 0 for _,p in even); n=sum(p is None for _,p in even)
    out=[{'block':b,'percent':p if p is not None else left//n} for b,p in even]; assert sum(c['percent'] for c in out)==100,l; return out
def main(version):
    pack={'name':PACK.capitalize(),**getattr(look,'MORE',{}),'labels':LABELS,'around':AROUND,'ages':dict(zip(('from','to'),AGES)) if AGES else None,'palettes':{}}
    if not AGES: del pack['ages']
    for name,p in PALETTES.items(): pack['palettes'][name]={'often':p.get('often',1),'patch':p['patch'],**{k:{row:{str(a):choices(c) for a,c in ages.items()} for row,ages in p[k].items()} for k in('blocks','walls','windows') if k in p}}
    if os.path.isdir(f'{OUT}/structure/{PACK}'): shutil.rmtree(f'{OUT}/structure/{PACK}')
    os.makedirs(f'{OUT}/codecity/pack',exist_ok=True); os.makedirs(f'{OUT}/structure/{PACK}')
    open(f'{OUT}/codecity/pack/{PACK}.json','w').write(json.dumps(pack,indent=2)+'\n')
    for name,(src,about) in BUILDINGS.items():
        d=building(src,about,version); open(f'{OUT}/structure/{PACK}/{name}.nbt','wb').write(gzip.compress(b'\x0a\0\0'+tag(d)[1],mtime=0)); print(name,d['size'],len(d['blocks']),'blocks',len(d['entities'])-1,'labels',about)
if __name__=='__main__':
    main(int(os.environ['DATA_VERSION']))
